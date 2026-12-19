package app.linkpoint.quest.xr

import app.linkpoint.core.model.InventoryItem
import java.util.UUID

/**
 * M6 parity, step 181 — play a sound from the inventory
 * view (docs/M6-SOUND-PREVIEW.md).
 *
 * Pure Kotlin, no Android imports: the model behind the
 * sound preview. A tap on a sound row in the inventory
 * view plays the sound instead of answering "NOT
 * WEARABLE" — the one inventory kind the wear branches
 * never claimed after the texture (step 180), and the
 * step-180 doc's named gap: the shell carried no audio
 * playback surface yet. The stock viewer plays a sound
 * on double-click in inventory, flat, at UI volume —
 * not positioned in the world — so the preview plays
 * the sound once, non-spatially, left and right at full
 * volume, through the flat viewer's own pieces: the
 * trunk's [app.linkpoint.core.audio.SoundFetcher]
 * (the ViewerAsset `?sound_id=` fetch, Ogg Vorbis
 * checked by [app.linkpoint.core.audio.OggInfo],
 * size-limited LRU cache) and the flat viewer's
 * SoundPool backend, ported as
 * [app.linkpoint.quest.audio.AndroidSoundBackend].
 * The fetch is the texture preview's tick — request
 * once (the fetcher dedups), peek each frame, so the
 * sound starts the frame its bytes decode — and a
 * failed fetch marks the preview failed, so the status
 * reads COULD NOT LOAD instead of retrying every
 * frame. A failed fetch retries on re-tap, the
 * profile's retry-on-reopen rule, gated by the
 * fetcher's own 30 s retry-after.
 *
 * A tap on the sound already playing stops it — the
 * toggle, so a long sound has a way to end before its
 * bytes run out — and a tap on a different sound
 * stops the old one first and starts the new one: the
 * preview rides one SoundPool channel, so two sounds
 * never play over each other. The preview stops with
 * the chat panel and on a fresh login, the notecard
 * reader's rule, and the activity releases the backend
 * in onDestroy.
 *
 * The world sounds are NOT here: the trunk's
 * [app.linkpoint.core.audio.SoundScene] (the 3D mixer
 * over the simulator's SoundTrigger / AttachedSound /
 * Preload events) is vendored with this step — the
 * backend implements its `SoundBackend` interface —
 * but nothing drives it yet, so the region stays
 * silent until the world-sounds chunk wires the
 * session's sound events to it. A SoundWAV item
 * (asset type 16) is not a preview either: the
 * fetcher is Ogg-only by the flat viewer's own design,
 * so a WAV fails the Ogg check and reads COULD NOT
 * LOAD — the WAV path is a flat-viewer gap, not a
 * Quest one.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Whether [item] is a sound — the tap that plays it instead of the wear dispatch. */
const val SOUND_ASSET_TYPE: Int = 1

fun isSoundItem(item: InventoryItem): Boolean =
    item.assetType == SOUND_ASSET_TYPE

/**
 * The SoundPool channel the preview plays on. The
 * trunk's [app.linkpoint.core.audio.SoundScene] numbers
 * its channels from 1 up, so channel 0 never collides
 * with a world sound when the scene is wired later.
 */
const val SOUND_PREVIEW_CHANNEL: Int = 0

/** The preview's phase — one sound at a time, never two. */
enum class SoundPreviewPhase {
    /** Nothing previewing. */
    IDLE,
    /** The fetch is in flight. */
    LOADING,
    /** The bytes decoded and the backend is playing them. */
    PLAYING,
    /** The fetch failed (or the open was refused). */
    FAILED,
}

/**
 * The preview's state, one volatile swap in the
 * activity: the item previewing (or failing), its
 * name for the status line, and its phase. The item
 * id is null unless a preview stands or failed — a
 * LOADING or PLAYING state always carries one. The
 * transitions are members, so the activity and the
 * harness call them without importing a generic
 * top-level name.
 */
data class SoundPreviewState(
    val itemId: UUID? = null,
    val name: String = "",
    val phase: SoundPreviewPhase = SoundPreviewPhase.IDLE,
) {
    /** True while the backend is playing this preview. */
    val isPlaying: Boolean get() = phase == SoundPreviewPhase.PLAYING

    /** True while the fetch is in flight. */
    val isLoading: Boolean get() = phase == SoundPreviewPhase.LOADING

    /** True while a preview stands or is loading — the panel-close / fresh-login stop sites read this. */
    val isActive: Boolean get() = phase == SoundPreviewPhase.LOADING || phase == SoundPreviewPhase.PLAYING

    /**
     * The tap's decision for [item] against this state: a
     * non-sound is ignored, a tap on the sound already
     * playing stops it, and anything else starts the
     * tapped sound — a different sound while one plays or
     * loads re-targets, and a re-tap after a failure
     * retries the fetch.
     */
    fun tap(item: InventoryItem): SoundPreviewTap = when {
        !isSoundItem(item) -> SoundPreviewTap.Ignore
        phase == SoundPreviewPhase.PLAYING && itemId == item.id -> SoundPreviewTap.Stop
        else -> SoundPreviewTap.Start(item)
    }

    /** The state that starts loading [item] — the fetch's request goes out with it. */
    fun withLoading(item: InventoryItem): SoundPreviewState =
        copy(itemId = item.id, name = item.name, phase = SoundPreviewPhase.LOADING)

    /** The state after the fetch landed — the backend plays it with this state. */
    fun withReady(): SoundPreviewState =
        if (phase == SoundPreviewPhase.LOADING) copy(phase = SoundPreviewPhase.PLAYING) else this

    /** The state after the fetch failed — the status line reads COULD NOT LOAD. */
    fun withFailed(): SoundPreviewState =
        if (phase == SoundPreviewPhase.LOADING) copy(phase = SoundPreviewPhase.FAILED) else this

    /** The state after the backend reports the one-shot finished — the preview is over. */
    fun withFinished(): SoundPreviewState =
        if (phase == SoundPreviewPhase.PLAYING) copy(itemId = null, name = "", phase = SoundPreviewPhase.IDLE) else this

    /** The state after the wearer stops the preview — the tap's toggle, the panel close, the fresh login. */
    fun withStopped(): SoundPreviewState =
        copy(itemId = null, name = "", phase = SoundPreviewPhase.IDLE)

    /**
     * The inventory view's status line for this state: the
     * playing line names the sound, the loading line reads
     * while the fetch is in flight, the failed line reads
     * when the fetch failed. The at-once refusals (NO
     * ASSET ID / NOT CONNECTED / NO VIEWERASSET
     * CAPABILITY) are the activity's — they never pass
     * through LOADING, so they never stand in this state.
     */
    fun statusLine(): String = when (phase) {
        SoundPreviewPhase.IDLE -> ""
        SoundPreviewPhase.LOADING -> "LOADING..."
        SoundPreviewPhase.PLAYING -> "PLAYING ${name.ifBlank { "Sound" }}"
        SoundPreviewPhase.FAILED -> "COULD NOT LOAD"
    }

    // The previewing sound's name never
    // rides a toString (M6 step 527);
    // the id and phase stay.
    override fun toString(): String =
        "SoundPreviewState(itemId=$itemId, " +
            "name=<redacted>, phase=$phase)"

    companion object {
        val IDLE = SoundPreviewState()
    }
}

/** What a tap on a sound row does to the preview. */
sealed class SoundPreviewTap {
    /** Start loading [item] — stopping any preview already playing first, the channel is one. */
    data class Start(val item: InventoryItem) : SoundPreviewTap() {
        // The item (its name and
        // description whole) never rides
        // a toString (M6 step 527); its
        // id stays.
        override fun toString(): String =
            "Start(itemId=${item.id}, " +
                "item=<redacted>)"
    }

    /** Stop the preview that is playing this item — the tap toggles it off. */
    object Stop : SoundPreviewTap()

    /** The tap does nothing: the item is not a sound. */
    object Ignore : SoundPreviewTap()
}
