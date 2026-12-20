package app.linkpoint.quest.xr

import app.linkpoint.core.audio.SoundScene
import kotlin.math.roundToInt

/**
 * M6 parity, step 183 — sound settings from VR
 * (docs/M6-AUDIO-SETTINGS.md).
 *
 * Pure Kotlin, no Android imports: the model behind the
 * shell's sound settings — the flat viewer's
 * [app.linkpoint.viewer.audio.AudioSettings] shape, carried
 * into VR. The step-181 preview played at full volume and
 * the step-182 world scene ran enabled at full volume
 * because the shell carried no soundOn / soundVolume yet;
 * this step carries the record, applies it to both, and
 * persists it per device (the flat viewer's Prefs keys,
 * `sound_on` / `sound_volume` / `music_on` /
 * `music_volume`, in the shell's `linkpoint_quest_audio`
 * store — the capture toggles' SharedPreferences shape).
 *
 * The flat defaults ride unchanged: sound on at 0.8 ("a
 * little under full so a loud sound does not startle"),
 * music on at 0.6. The volume steps 0.1 a tap — the panel
 * has no slider, so the wearer steps it — and a step while
 * sound is off is a no-op: the flat viewer's slider is
 * disabled while sound is off, so the value cannot move
 * while off.
 *
 * Music is applied by the parcel music player (M6
 * step 185 — docs/M6-PARCEL-MUSIC.md): the parcel's
 * music stream URL plays while music is on, the
 * parcel media plays when it is audio-only and the
 * simulator commands it, both at the music volume —
 * the flat viewer's ParcelAudioPlayer rule. The MUSIC
 * row on the sound view is the toggle + the music
 * volume steppers.
 *
 * Application is the flat viewer's SoundController rule:
 * `scene.enabled = soundOn; scene.masterVolume =
 * soundVolume` — and the preview plays flat at the same
 * volume, silent while sound is off. Everything here is
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
data class VrAudioSettings(
    val soundOn: Boolean = true,
    val soundVolume: Float = 0.8f,
    val musicOn: Boolean = true,
    val musicVolume: Float = 0.6f,
) {
    /** The sound toggle flipped — the volume stands, so turning sound back on restores it. */
    fun withSoundOn(on: Boolean): VrAudioSettings = copy(soundOn = on)

    /** The music toggle flipped — the volume stands, so turning music back on restores it. */
    fun withMusicOn(on: Boolean): VrAudioSettings = copy(musicOn = on)

    /**
     * One music-volume step up (0.1), clamped at full — a
     * no-op while music is off, the sound volume's rule:
     * the flat music slider is disabled while music is
     * off, so the value cannot move while off. The step
     * lands on a clean tenth, like the sound steppers.
     */
    fun musicVolumeUp(): VrAudioSettings =
        if (!musicOn) this else copy(musicVolume = stepped(musicVolume + VOLUME_STEP))

    /**
     * One music-volume step down (0.1), clamped at
     * silent — a no-op while music is off, like
     * musicVolumeUp. Zero music volume is not off: the
     * player still runs, its streams silent.
     */
    fun musicVolumeDown(): VrAudioSettings =
        if (!musicOn) this else copy(musicVolume = stepped(musicVolume - VOLUME_STEP))

    /** The music volume as 0..10 filled blocks for the view's level bar — rounded, like the sound level. */
    val musicVolumeLevel: Int get() = (musicVolume * VOLUME_LEVELS).roundToInt().coerceIn(0, VOLUME_LEVELS)

    /** The music volume as a percent — "60%", from the level, never the raw float. */
    val musicVolumePercent: String get() = "${musicVolumeLevel * 10}%"

    /** The volume the parcel music player plays at: silent while music is off, the stored volume otherwise. */
    fun musicVolume(): Float = if (!musicOn) 0f else musicVolume.coerceIn(0f, 1f)

    /**
     * One volume step up (0.1), clamped at full — a no-op
     * while sound is off, the flat slider's disabled rule.
     * The step lands on a clean tenth, so 0.8 + 0.1 reads
     * 0.9, never 0.90000004 — the stored value stays as
     * clean as the level bar shows it.
     */
    fun volumeUp(): VrAudioSettings =
        if (!soundOn) this else copy(soundVolume = stepped(soundVolume + VOLUME_STEP))

    /**
     * One volume step down (0.1), clamped at silent — a
     * no-op while sound is off, the flat slider's disabled
     * rule. Zero volume is not off: the scene still runs,
     * its tick stopping the channels (the SoundScene rule
     * — `master <= 0f` reads as silence, not as disabled).
     * The step lands on a clean tenth, like volumeUp.
     */
    fun volumeDown(): VrAudioSettings =
        if (!soundOn) this else copy(soundVolume = stepped(soundVolume - VOLUME_STEP))

    /** One step's landing: the nearest tenth, clamped 0..1. */
    private fun stepped(value: Float): Float =
        ((value * VOLUME_LEVELS).roundToInt() / VOLUME_LEVELS.toFloat()).coerceIn(0f, 1f)

    /**
     * The volume as 0..10 filled blocks for the view's
     * level bar — rounded, so float dust (0.8f + 0.1f)
     * never shows as a ninth block at 90%.
     */
    val volumeLevel: Int get() = (soundVolume * VOLUME_LEVELS).roundToInt().coerceIn(0, VOLUME_LEVELS)

    /** The volume as a percent — "80%", from the level, never the raw float. */
    val volumePercent: String get() = "${volumeLevel * 10}%"

    /**
     * The volume the inventory preview plays at: silent
     * while sound is off, the stored volume otherwise —
     * the preview is one flat play, so it takes the
     * setting straight, never a spatial scale.
     */
    fun previewVolume(): Float = if (!soundOn) 0f else soundVolume.coerceIn(0f, 1f)

    /**
     * The flat viewer's SoundController rule, applied to
     * the world scene: enabled follows soundOn, the
     * master follows the volume. The scene's own tick
     * stops the channels the moment it sees either gate
     * closed, so applying this is all the silencing the
     * activity owes the scene.
     */
    fun applyToScene(scene: SoundScene) {
        scene.enabled = soundOn
        scene.masterVolume = soundVolume.coerceIn(0f, 1f)
    }

    companion object {
        /** The flat viewer's defaults: sound on at 0.8, music on at 0.6. */
        val DEFAULT = VrAudioSettings()

        /** The flat Prefs keys, reused verbatim so the store is the flat viewer's shape per key. */
        const val PREFS_SOUND_ON: String = "sound_on"
        const val PREFS_SOUND_VOLUME: String = "sound_volume"
        const val PREFS_MUSIC_ON: String = "music_on"
        const val PREFS_MUSIC_VOLUME: String = "music_volume"

        /** One tap's volume step. */
        const val VOLUME_STEP: Float = 0.1f

        /** The level bar's blocks. */
        const val VOLUME_LEVELS: Int = 10

        /**
         * Restores the settings from a prefs map — the
         * activity's loadAudioSettings shape: each key read
         * with its own type, a missing or wrong-typed value
         * reading as the flat default, the volume clamped
         * 0..1 (a stored value outside the range never
         * reaches the scene).
         */
        fun fromPrefs(prefs: Map<String, Any?>): VrAudioSettings = VrAudioSettings(
            soundOn = prefs[PREFS_SOUND_ON] as? Boolean ?: true,
            // M6 step 569: a stored NaN reads
            // as the default, like a missing
            // value — coerceIn passes NaN
            // through, and the level bars'
            // roundToInt() then threw on it
            // (docs/M6-FLOAT-INT-SATURATION.md).
            soundVolume = (prefs[PREFS_SOUND_VOLUME] as? Float)
                ?.takeUnless { it.isNaN() }?.coerceIn(0f, 1f) ?: 0.8f,
            musicOn = prefs[PREFS_MUSIC_ON] as? Boolean ?: true,
            musicVolume = (prefs[PREFS_MUSIC_VOLUME] as? Float)
                ?.takeUnless { it.isNaN() }?.coerceIn(0f, 1f) ?: 0.6f,
        )
    }
}
