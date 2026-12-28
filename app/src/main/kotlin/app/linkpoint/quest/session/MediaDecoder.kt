package app.linkpoint.quest.session

import app.linkpoint.core.scene.ObjectMediaPlayback.MediaImplState
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlaybackState
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlugin
import app.linkpoint.quest.render.MediaFaceKey

/**
 * M6 step 409 — the media decoder session
 * seam (docs/M6-MEDIA-DECODER.md).
 *
 * Steps 404-408 resolved object media whole:
 * fetch, impl registry, HEAD probe,
 * navigation, controls/first-click/volume,
 * group perms, and the frame seam
 * (`ViewerSession.submitMediaFrame`). What
 * still stood missing was everything between
 * "an impl is LOADING on a known plugin" and
 * a live decoder: nothing decided which
 * impls get a decoder, when one starts or
 * stops, what a wearer control does to the
 * live source, or what a decoder failure
 * costs. Survey found no decoder to consume
 * in either trunk either (no
 * `submitMediaFrame` caller, no WebView in
 * android/base) — the frame source is
 * quest-first, like the rest of the media
 * caller side.
 *
 * This file is that decision layer, pure:
 * [MediaDecoderManager] reconciles the impl
 * registry against the decoder sessions it
 * has ordered and answers the
 * [MediaDecoderCommand]s the platform frame
 * source ([MediaDecoderSource] — WebView for
 * WEB, MediaPlayer for VIDEO, the next
 * step's Android half) must apply. The
 * session owns the manager, asks it on every
 * snapshot, and hands the commands to its
 * hook; frames come back through
 * `submitMediaFrame`, failures through
 * `reportMediaDecoderFailure`.
 *
 * Honesty rules, recorded not faked:
 * - A decoder is ordered only for an impl
 *   that is LOADING / PLAYING / PAUSED on a
 *   resolved plugin with a URL standing.
 *   UNKNOWN (HEAD probe still out, or a type
 *   with no plugin) never starts anything —
 *   the plugin is never guessed (step 405).
 * - Starting a decoder never makes an impl
 *   PLAYING and never switches a face: only
 *   a decoded frame does (step 404). The
 *   session marks `hasSource` when a Start
 *   is ordered so the vendored pause/start
 *   memory semantics are real, nothing more.
 * - Concurrency is capped
 *   ([MediaDecoderManager.MAX_CONCURRENT]):
 *   each live decoder is a WebView or a
 *   MediaPlayer with its own buffers on a
 *   headset, so an unbounded registry must
 *   not open unbounded decoders. The cap is
 *   this shell's choice, not a pinned viewer
 *   value; focused faces win, then PLAYING,
 *   then PAUSED, then LOADING, ties broken
 *   deterministically. Impls over the cap
 *   stay LOADING with their diffuse texture
 *   — pending, counted, never faked.
 * - A decoder failure is bounded: the same
 *   URL retries after
 *   [MediaDecoderManager.RETRY_MS] at most
 *   [MediaDecoderManager.MAX_FAILURES]
 *   times, then the session retires the impl
 *   (vendored `onPluginExited` + failed) and
 *   nothing restarts it until the entry
 *   moves or the wearer presses PLAY. A
 *   frame arriving clears the failure count
 *   — a decoder that produced frames and
 *   later dies starts its budget over.
 * - Media URLs are user content: commands
 *   carry them to the platform source only;
 *   nothing here logs (diagnostics keep step
 *   404's `redactedMediaUrl`).
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** Why a decoder session was ordered stopped. */
enum class MediaDecoderStopReason {
    /** The impl left, unloaded, or stopped wanting a decoder. */
    UNLOADED,

    /** The impl moved (URL / plugin / texture size): stop, then start anew. */
    REPLACED,

    /** A higher-priority face took the last decoder slot. */
    OVER_CAP,

    /** The wearer pressed STOP (step 407's control). */
    USER_STOP,

    /** The world cleared or the session disconnected. */
    SESSION_END,
}

/**
 * One ordered decoder action for the
 * platform frame source. Commands for one
 * face arrive in order; a Stop for a face
 * with no live decoder is a no-op the
 * platform must tolerate (a world clear can
 * queue stops the source never started).
 */
sealed interface MediaDecoderCommand {
    val key: MediaFaceKey

    /**
     * Start a decoder for [key] on [url]
     * (user content — never logged) through
     * [plugin], rendering into the impl's
     * texture size. [seekSeconds] /
     * [startPaused] carry the vendored
     * no-source-yet memory (`previousTime` /
     * `previousState`) so a seek or pause
     * saved before the source existed resumes
     * on load, the viewer's `loadURI` rule.
     * [volume] is the face's viewer-local
     * volume (step 407).
     */
    data class Start(
        override val key: MediaFaceKey,
        val url: String,
        val plugin: MediaPlugin,
        val textureWidth: Int,
        val textureHeight: Int,
        val autoLoop: Boolean,
        val volume: Float,
        val seekSeconds: Float,
        val startPaused: Boolean,
    ) : MediaDecoderCommand {
        // The start address never rides a toString
        // (M6 step 514).
        override fun toString(): String =
            "Start(key=$key, url=<redacted>, " +
                "plugin=$plugin, " +
                "textureWidth=$textureWidth, " +
                "textureHeight=$textureHeight, " +
                "autoLoop=$autoLoop, volume=$volume, " +
                "seekSeconds=$seekSeconds, " +
                "startPaused=$startPaused)"
    }

    /** Stop and release [key]'s decoder. */
    data class Stop(
        override val key: MediaFaceKey,
        val reason: MediaDecoderStopReason,
    ) : MediaDecoderCommand

    /** Pause [key]'s live decoder (the source stands). */
    data class Pause(
        override val key: MediaFaceKey,
    ) : MediaDecoderCommand

    /** Resume [key]'s paused decoder. */
    data class Resume(
        override val key: MediaFaceKey,
    ) : MediaDecoderCommand

    /** Seek [key]'s live decoder to [seconds]. */
    data class Seek(
        override val key: MediaFaceKey,
        val seconds: Float,
    ) : MediaDecoderCommand

    /** Set [key]'s live decoder volume, 0..1. */
    data class SetVolume(
        override val key: MediaFaceKey,
        val volume: Float,
    ) : MediaDecoderCommand
}

/**
 * The platform frame source's contract (the
 * Android half is the next step: WebView
 * draw-to-bitmap for WEB, MediaPlayer into
 * an ImageReader for VIDEO, frames packed
 * by `MediaFramePack.kt`). [apply] receives
 * each snapshot's commands in order and must
 * marshal them onto whatever thread its
 * decoders require (WebView and MediaPlayer
 * are main-thread) — the session asks from
 * the snapshot thread. Decoded frames report
 * through `ViewerSession.submitMediaFrame`,
 * decoder deaths through
 * `ViewerSession.reportMediaDecoderFailure`
 * with the URL the decoder was on, so a
 * stale death cannot retire newer media.
 * [release] drops every decoder; the
 * activity owns the source's lifetime like
 * the parcel music player's.
 */
interface MediaDecoderSource {
    fun apply(commands: List<MediaDecoderCommand>)

    /**
     * Dispatch one wearer touch phase
     * (M6 steps 411/414) into the face's
     * live page at its page point: DOWN
     * on the delivered press, MOVE while
     * the held pointer drags, UP on the
     * release, CANCEL when the hold is
     * taken away. A source with no live
     * WEB decoder for the face on the
     * delivery's URL — stopped, replaced,
     * still loading, paused, or a VIDEO
     * face (no page to touch) — drops it
     * whole. The default drops everything:
     * a source that cannot take input must
     * not pretend it did.
     */
    fun deliverTouch(delivery: MediaClickDelivery) {}

    /**
     * Dispatch one keyboard action (M6
     * step 415) into the face's live page
     * field: a character, backspace, or
     * caret move as real KeyEvents. The
     * touch phases' guards stand — no
     * live WEB decoder for the face on
     * the delivery's URL, a page still
     * loading, or a paused page drops it
     * whole. The default drops
     * everything: a source that cannot
     * take keys must not pretend it did.
     */
    fun deliverKey(delivery: MediaKeyDelivery) {}

    /**
     * Move the face's live page one
     * history step (M6 step 422) — only
     * ever ordered for a move the pure
     * gate already classified
     * GO_IN_PLACE (the standing document,
     * or parcel http/https); a different
     * object document reports to the
     * session instead and never reaches
     * here. The source re-reads its
     * back-forward list and re-gates
     * before calling `goBack` /
     * `goForward`, so a list that moved
     * under the order refuses whole
     * rather than moving ungated. The
     * default drops everything: a source
     * with no page must not pretend it
     * went anywhere.
     */
    fun moveHistory(
        key: MediaFaceKey,
        url: String,
        direction: MediaHistoryDirection,
    ) {}

    /**
     * The activity moved to [foreground]
     * (M6 step 916 —
     * docs/M6-MEDIA-DECODER-LIFECYCLE.md):
     * backgrounding pauses every playing
     * decoder behind the lifecycle gate,
     * foregrounding resumes only what the
     * gate paused (the pure decision is
     * `mediaDecoderLifecycle`). Decoders
     * ordered while backgrounded stand
     * gate-paused until the return. The
     * default drops it: a source with no
     * platform decoder has nothing to
     * gate and must not pretend it did.
     */
    fun setForeground(foreground: Boolean) {}

    /**
     * The parcel streams' audio-focus
     * gate moved (M6 step 919 —
     * docs/M6-AUDIO-FOCUS-SURFACES.md):
     * a focus pause silences decoders
     * behind the same combined gate as
     * [setForeground] (both must clear
     * before a claimed decoder resumes),
     * a duck scales VIDEO volume (WEB
     * has no volume verb; dropped, not
     * faked). The commanded pause and
     * volume words are never rewritten.
     * The default drops it, like
     * [setForeground].
     */
    fun setAudioFocus(ducked: Boolean, paused: Boolean) {}

    fun release()
}

/**
 * One reconcile's answer: the commands to
 * apply, the faces whose failure budget ran
 * out (the session retires those impls),
 * and the pending counts diagnostics read.
 */
data class MediaDecoderReconcile(
    val commands: List<MediaDecoderCommand>,
    val exhausted: List<MediaFaceKey>,
    /** Desired impls with no decoder slot this snapshot. */
    val pendingOverCap: Int,
    /** Desired impls waiting out a failure retry. */
    val pendingRetry: Int,
) {
    // The ordered commands (their start addresses
    // inside) never ride a toString (M6 step 514);
    // both lists stand as counts.
    override fun toString(): String =
        "MediaDecoderReconcile(" +
            "commands=<redacted:${commands.size}>, " +
            "exhausted=<redacted:${exhausted.size}>, " +
            "pendingOverCap=$pendingOverCap, " +
            "pendingRetry=$pendingRetry)"
}

/** One decoder failure's bookkeeping answer. */
data class MediaDecoderFailure(
    /** Consecutive failures on this URL, this one included. */
    val count: Int,
    /** The budget ran out: retire the impl, restart nothing. */
    val exhausted: Boolean,
)

/**
 * The decoder sessions ordered so far, and
 * the reconcile that keeps them honest
 * against the impl registry. Pure state, no
 * I/O: the session asks on every snapshot
 * (cheap — the registry is small and a
 * settled registry answers no commands),
 * forwards wearer controls through
 * [applyControl], and reports frames /
 * failures back. Per-region: the session
 * stops everything on world clear and
 * disconnect.
 */
class MediaDecoderManager {
    /** One ordered decoder session. */
    private data class Live(
        val url: String,
        val plugin: MediaPlugin,
        val textureWidth: Int,
        val textureHeight: Int,
        var paused: Boolean,
        var volume: Float,
        val autoLoop: Boolean,
        var lastFrameMs: Long? = null,
    ) {
        // The live address never rides a toString
        // (M6 step 514).
        override fun toString(): String =
            "Live(url=<redacted>, plugin=$plugin, " +
                "textureWidth=$textureWidth, " +
                "textureHeight=$textureHeight, " +
                "paused=$paused, volume=$volume, " +
                "autoLoop=$autoLoop, " +
                "lastFrameMs=$lastFrameMs)"
    }

    /** Consecutive failures on one URL. */
    private data class Failures(
        val url: String,
        val count: Int,
        val retryAfterMs: Long,
    ) {
        // The failing address never rides a toString
        // (M6 step 514).
        override fun toString(): String =
            "Failures(url=<redacted>, count=$count, " +
                "retryAfterMs=$retryAfterMs)"
    }

    private val live = LinkedHashMap<MediaFaceKey, Live>()
    private val failures = HashMap<MediaFaceKey, Failures>()

    /** Decoder sessions currently ordered live. */
    val liveCount: Int get() = live.size

    /** Faces carrying a failure budget. */
    val failureCount: Int get() = failures.size

    /** Whether a decoder stands ordered for [key]. */
    fun isLive(key: MediaFaceKey): Boolean = key in live

    private fun desired(impl: MediaImplState): Boolean =
        !impl.failed &&
            impl.plugin != MediaPlugin.UNKNOWN &&
            impl.currentUrl.isNotEmpty() &&
            (impl.state == MediaPlaybackState.LOADING ||
                impl.state == MediaPlaybackState.PLAYING ||
                impl.state == MediaPlaybackState.PAUSED)

    private fun wantsPaused(impl: MediaImplState): Boolean =
        impl.state == MediaPlaybackState.PAUSED ||
            impl.previousState == MediaPlaybackState.PAUSED

    /**
     * Reconcile the ordered sessions against
     * [impls] at [nowMs]. Stops come first
     * (a replaced or evicted decoder releases
     * before its successor starts), then
     * starts, then pause/resume/volume sync
     * for sessions that stand. [volumeFor]
     * reads the face's viewer-local volume.
     */
    fun reconcile(
        impls: Map<MediaFaceKey, MediaImplState>,
        nowMs: Long,
        volumeFor: (MediaFaceKey) -> Float,
    ): MediaDecoderReconcile {
        // Failure budgets belong to a URL: a
        // face that left, failed outright, or
        // moved to another URL starts clean.
        failures.entries.removeAll { (key, failure) ->
            val impl = impls[key]
            impl == null || impl.failed ||
                impl.currentUrl != failure.url
        }
        val exhausted = failures.entries
            .filter { it.value.count >= MAX_FAILURES }
            .map { it.key }
        val wanted = impls.entries
            .filter { desired(it.value) }
            .sortedWith(
                compareByDescending<Map.Entry<MediaFaceKey, MediaImplState>> {
                    it.value.focused
                }.thenBy {
                    when (it.value.state) {
                        MediaPlaybackState.PLAYING -> 0
                        MediaPlaybackState.PAUSED -> 1
                        else -> 2
                    }
                }.thenBy { it.key.objectId.toString() }
                    .thenBy { it.key.faceIndex },
            )
        val winners = LinkedHashMap<MediaFaceKey, MediaImplState>()
        var pendingOverCap = 0
        var pendingRetry = 0
        for ((key, impl) in wanted) {
            val failure = failures[key]
            if (failure != null &&
                failure.count >= MAX_FAILURES
            ) {
                continue
            }
            if (failure != null && nowMs < failure.retryAfterMs &&
                key !in live
            ) {
                pendingRetry++
                continue
            }
            if (winners.size >= MAX_CONCURRENT) {
                pendingOverCap++
                continue
            }
            winners[key] = impl
        }
        val commands = ArrayList<MediaDecoderCommand>()
        // Stops: no longer wanted, over the
        // cap, or the impl moved under the
        // live decoder (URL / plugin / size).
        val stopKeys = live.keys.filter { key ->
            val impl = winners[key]
            val session = live.getValue(key)
            impl == null ||
                impl.currentUrl != session.url ||
                impl.plugin != session.plugin ||
                impl.textureWidth != session.textureWidth ||
                impl.textureHeight != session.textureHeight ||
                // Step 412: the source has no
                // set-loop verb, so a loop move
                // (parcel LOOP_SET, an entry edit)
                // restarts the decoder on the new
                // loop rather than silently keeping
                // the old one.
                impl.autoLoop != session.autoLoop
        }
        for (key in stopKeys) {
            val impl = impls[key]
            val reason = when {
                key in winners ->
                    MediaDecoderStopReason.REPLACED
                impl != null && desired(impl) ->
                    MediaDecoderStopReason.OVER_CAP
                else -> MediaDecoderStopReason.UNLOADED
            }
            commands += MediaDecoderCommand.Stop(key, reason)
            live.remove(key)
        }
        // Starts: wanted, slotted, not standing.
        for ((key, impl) in winners) {
            if (key in live) continue
            val volume = volumeFor(key)
            val paused = wantsPaused(impl)
            commands += MediaDecoderCommand.Start(
                key = key,
                url = impl.currentUrl,
                plugin = impl.plugin,
                textureWidth = impl.textureWidth,
                textureHeight = impl.textureHeight,
                autoLoop = impl.autoLoop,
                volume = volume,
                seekSeconds = impl.previousTime,
                startPaused = paused,
            )
            live[key] = Live(
                url = impl.currentUrl,
                plugin = impl.plugin,
                textureWidth = impl.textureWidth,
                textureHeight = impl.textureHeight,
                paused = paused,
                volume = volume,
                autoLoop = impl.autoLoop,
            )
        }
        // Sync: pause/resume and volume follow
        // the impl and the wearer.
        for ((key, impl) in winners) {
            val session = live[key] ?: continue
            val paused = wantsPaused(impl)
            if (paused != session.paused) {
                commands += if (paused) {
                    MediaDecoderCommand.Pause(key)
                } else {
                    MediaDecoderCommand.Resume(key)
                }
                session.paused = paused
            }
            val volume = volumeFor(key)
            if (volume != session.volume) {
                commands += MediaDecoderCommand.SetVolume(
                    key, volume,
                )
                session.volume = volume
            }
        }
        return MediaDecoderReconcile(
            commands, exhausted, pendingOverCap, pendingRetry,
        )
    }

    /**
     * Translate one applied wearer control
     * (step 407) into decoder commands. Only
     * a live decoder can be commanded: a
     * seek/volume/pause with no source stands
     * in the impl's vendored memory and rides
     * the next Start instead. PLAY orders
     * nothing here — a paused decoder resumes
     * through the reconcile's pause sync once
     * the impl stands PLAYING, and an
     * idle/stopped impl the control loaded
     * starts through the reconcile too, so
     * there is one start path, not two.
     */
    fun applyControl(
        command: MediaControlCommand,
    ): List<MediaDecoderCommand> {
        val session = live[command.key] ?: return emptyList()
        return when (command.action) {
            MediaControlAction.PLAY -> emptyList()
            MediaControlAction.PAUSE ->
                if (session.paused) {
                    emptyList()
                } else {
                    session.paused = true
                    listOf(MediaDecoderCommand.Pause(command.key))
                }
            MediaControlAction.STOP -> {
                live.remove(command.key)
                listOf(
                    MediaDecoderCommand.Stop(
                        command.key,
                        MediaDecoderStopReason.USER_STOP,
                    ),
                )
            }
            MediaControlAction.SEEK ->
                command.value?.let {
                    listOf(
                        MediaDecoderCommand.Seek(command.key, it),
                    )
                } ?: emptyList()
            MediaControlAction.VOLUME ->
                command.value?.let {
                    session.volume = it
                    listOf(
                        MediaDecoderCommand.SetVolume(
                            command.key, it,
                        ),
                    )
                } ?: emptyList()
        }
    }

    /**
     * A decoded frame landed for [key] on
     * [url]: the decoder is proven, its
     * failure budget clears. False when no
     * live session stands on that URL (a
     * stale frame's bookkeeping only — the
     * session still queues the frame itself
     * through its own impl check).
     */
    fun markFrame(
        key: MediaFaceKey,
        url: String,
        nowMs: Long,
    ): Boolean {
        val session = live[key] ?: return false
        if (session.url != url) return false
        session.lastFrameMs = nowMs
        failures.remove(key)
        return true
    }

    /**
     * The decoder for [key] on [url] died.
     * The session leaves the live set; the
     * same URL retries after [RETRY_MS]
     * until [MAX_FAILURES], then the answer
     * is exhausted and the caller retires the
     * impl. Null when no live session stands
     * on that URL — a stale death (the impl
     * navigated, stopped, or left) retires
     * nothing.
     */
    fun markFailed(
        key: MediaFaceKey,
        url: String,
        nowMs: Long,
    ): MediaDecoderFailure? {
        val session = live[key] ?: return null
        if (session.url != url) return null
        live.remove(key)
        val count = (failures[key]
            ?.takeIf { it.url == url }?.count ?: 0) + 1
        failures[key] = Failures(url, count, nowMs + RETRY_MS)
        return MediaDecoderFailure(
            count, count >= MAX_FAILURES,
        )
    }

    /**
     * Stop every ordered decoder (world clear
     * / disconnect) and forget all failure
     * budgets — they were the old region's
     * media. The stops are the caller's to
     * deliver; a source that never started a
     * face tolerates its Stop.
     */
    fun stopAll(): List<MediaDecoderCommand> {
        val commands = live.keys.map {
            MediaDecoderCommand.Stop(
                it, MediaDecoderStopReason.SESSION_END,
            )
        }
        live.clear()
        failures.clear()
        return commands
    }

    companion object {
        /**
         * Live decoders at once. This shell's
         * choice, not a pinned viewer value:
         * each decoder is a WebView or a
         * MediaPlayer with frame buffers at up
         * to 2048x2048 on a headset.
         */
        const val MAX_CONCURRENT = 4

        /** A failed decoder's retry delay, the media trackers' 30 s. */
        const val RETRY_MS = 30_000L

        /** Consecutive failures on one URL before the impl retires. */
        const val MAX_FAILURES = 3
    }
}
