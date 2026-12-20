package app.linkpoint.quest.tools

import app.linkpoint.core.model.MediaPlayback
import app.linkpoint.core.model.MediaState
import app.linkpoint.core.model.ParcelMedia
import app.linkpoint.quest.session.mediaSeekMs
import app.linkpoint.quest.xr.TeleportHistory
import app.linkpoint.quest.xr.VrAudioSettings
import app.linkpoint.quest.xr.parcelMusicPlan
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 623 (M6 step 569)
 * lives in its own file, like sections
 * 332-622. UNVERIFIED-ON-DEVICE.
 *
 * Survey: shell Float/Double-to-Int
 * conversions whose result is acted on.
 * Genuinely unsafe: the parcel-audio
 * seek (a wire TIME infinite or past
 * ~24.8 days saturated Float.toInt() to
 * Int.MAX_VALUE and the player seeked
 * to a time never commanded); the video
 * decoder seek mediaSeekMs (a huge
 * finite seek saturated roundToInt()
 * the same way, aliasing distinct
 * commanded times); teleport-history
 * recording (a finite component past
 * the Int range saturated roundToInt()
 * to a destination the arrival never
 * named, persisted and refilled into
 * the teleport form); stored audio
 * volumes (a NaN passed coerceIn and
 * the level bars' roundToInt() threw).
 * Safe, left alone: panel/layout UV
 * rows and rects (finite-checked,
 * bounded fractions), stereo/texture
 * scales (contract/area bounded),
 * volume stepping (clamp semantics,
 * NaN refused), media position label
 * (Int-ms source), frame-pack channels
 * (byte bounded), distance / sit-offset
 * / classified-position text
 * (display-only), eye/panel buffer
 * byte counts (Long-guarded, steps
 * 563-564), event/place region math
 * (bounded steps 565-568). Shell-owned
 * only, no SEAM entry.
 * Docs: docs/M6-FLOAT-INT-SATURATION.md.
 */
internal fun floatIntSaturationChecks(
    seed: File,
) {
    // --- 623. M6, Float-to-Int
    // saturation, step 569
    // (docs/M6-FLOAT-INT-SATURATION.md).
    check("decoder seek ordinary and past-end exact") {
        mediaSeekMs(90.5f) == 90500 &&
            mediaSeekMs(0f) == 0 &&
            mediaSeekMs(-5f) == 0 &&
            mediaSeekMs(2100000f) == 2100000000 &&
            (mediaSeekMs(2147483f) ?: 0) > 2147482900
    }
    check("decoder seek past Int milliseconds refuses") {
        mediaSeekMs(2147484f) == null &&
            mediaSeekMs(3000000f) == null &&
            mediaSeekMs(1.0e30f) == null &&
            mediaSeekMs(Float.POSITIVE_INFINITY) == null &&
            mediaSeekMs(Float.NaN) == null
    }
    check("parcel audio seek ordinary exact") {
        val media = ParcelMedia(
            "https://example.invalid/stream.mp3",
            UUID(0, 1), false, "audio/mpeg", "", 0, 0, true,
        )
        val result = parcelMusicPlan(
            true, VrAudioSettings.DEFAULT, null, media,
            MediaPlayback(MediaState.PLAYING, 90.5f, false),
            lastSeekSeconds = Float.NaN,
        )
        result.plan.mediaSeekMs == 90500 &&
            result.lastSeekSeconds == 90.5f
    }
    check("parcel audio seek infinite or huge refuses") {
        val media = ParcelMedia(
            "https://example.invalid/stream.mp3",
            UUID(0, 1), false, "audio/mpeg", "", 0, 0, true,
        )
        fun planAt(time: Float) = parcelMusicPlan(
            true, VrAudioSettings.DEFAULT, null, media,
            MediaPlayback(MediaState.PLAYING, time, false),
            lastSeekSeconds = Float.NaN,
        )
        val infinite = planAt(Float.POSITIVE_INFINITY)
        val huge = planAt(3000000f)
        infinite.plan.mediaSeekMs == null &&
            infinite.lastSeekSeconds ==
            Float.POSITIVE_INFINITY &&
            huge.plan.mediaSeekMs == null &&
            huge.lastSeekSeconds == 3000000f
    }
    check("teleport history ordinary arrival exact") {
        val history = TeleportHistory()
            .withArrival(
                "Haven", floatArrayOf(128.4f, 64.6f, 30f), 1000L,
            )
            .withArrival(
                "HAVEN", floatArrayOf(128.4f, 64.6f, 30f), 2000L,
            )
        history.entries.size == 1 &&
            history.entries.single().let {
                it.x == 128 && it.y == 65 && it.z == 30 &&
                    it.atEpochMs == 2000L
            }
    }
    check("teleport history past Int range records nothing") {
        val base = TeleportHistory().withArrival(
            "Haven", floatArrayOf(128f, 64f, 30f), 1000L,
        )
        val huge = base.withArrival(
            "Far", floatArrayOf(1.0e30f, 64f, 30f), 2000L,
        )
        val pastMax = base.withArrival(
            "Far",
            floatArrayOf(2147483648f, 64f, 30f), 2000L,
        )
        val atMin = base.withArrival(
            "Edge",
            floatArrayOf(-2147483648f, 64f, 30f), 3000L,
        )
        huge == base && pastMax == base &&
            atMin.entries.first().x == Int.MIN_VALUE
    }
    check("stored NaN volume reads as the default") {
        val restored = VrAudioSettings.fromPrefs(
            mapOf(
                VrAudioSettings.PREFS_SOUND_VOLUME to Float.NaN,
                VrAudioSettings.PREFS_MUSIC_VOLUME to Float.NaN,
            ),
        )
        val clamped = VrAudioSettings.fromPrefs(
            mapOf(
                VrAudioSettings.PREFS_SOUND_VOLUME to
                    Float.POSITIVE_INFINITY,
                VrAudioSettings.PREFS_MUSIC_VOLUME to 0.3f,
            ),
        )
        restored.soundVolume == 0.8f &&
            restored.musicVolume == 0.6f &&
            restored.volumeLevel == 8 &&
            restored.musicVolumeLevel == 6 &&
            clamped.soundVolume == 1f &&
            clamped.musicVolume == 0.3f
    }
    check("saturation guards stand in the shell files") {
        fun read(path: String) = File(seed, path).readText()
        val base = "app/src/main/kotlin/app/linkpoint/quest/"
        "ms >= 2147483648f" in
            read(base + "session/MediaDecoderPlatform.kt") &&
            "ms < 2147483648f" in
            read(base + "xr/VrParcelMusic.kt") &&
            "it < 2147483648f" in
            read(base + "xr/VrTeleportHistory.kt") &&
            "takeUnless { it.isNaN() }" in
            read(base + "xr/VrAudioSettings.kt")
    }
}
