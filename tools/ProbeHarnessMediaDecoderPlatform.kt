package app.linkpoint.quest.tools

import app.linkpoint.quest.session.mediaCallbackCurrent
import app.linkpoint.quest.session.mediaDecoderSize
import app.linkpoint.quest.session.mediaDecoderVolume
import app.linkpoint.quest.session.mediaFrameDue
import app.linkpoint.quest.session.mediaSeekMs
import java.io.File

/**
 * ProbeHarness section 464 (M6 step 410)
 * lives in its own file, like sections
 * 332-463. UNVERIFIED-ON-DEVICE.
 *
 * Media decoder platform decisions: the
 * pure sizing / cadence / seek / volume /
 * stale-callback rules the Android source
 * (WebView WEB + MediaPlayer/ImageReader
 * VIDEO) consumes, plus source pins that
 * the platform file really wires both
 * decoders, gates WEB frames on page
 * finish, reports failures, and never logs
 * a URL. No check claims a decoder ran —
 * the platform half is Android-compile-
 * verified only.
 * Docs: docs/M6-MEDIA-DECODER-PLATFORM.md.
 */
internal fun mediaDecoderPlatformChecks(seed: File) {
    // --- 464. M6, media decoder platform,
    // step 410 (docs/M6-MEDIA-DECODER-PLATFORM.md).
    check("decoder size is the texture size") {
        mediaDecoderSize(640, 360)?.let {
            it.width == 640 && it.height == 360
        } == true &&
            mediaDecoderSize(2048, 2048) != null &&
            mediaDecoderSize(16, 16) != null
    }
    check("decoder size refuses degenerate and oversize") {
        mediaDecoderSize(0, 360) == null &&
            mediaDecoderSize(640, -1) == null &&
            mediaDecoderSize(15, 360) == null &&
            mediaDecoderSize(4096, 360) == null &&
            mediaDecoderSize(640, 4096) == null
    }
    check("frame cadence first frame always due") {
        mediaFrameDue(null, 1_000L, 100L) &&
            mediaFrameDue(null, 0L, 33L)
    }
    check("frame cadence holds then releases") {
        !mediaFrameDue(1_000L, 1_099L, 100L) &&
            mediaFrameDue(1_000L, 1_100L, 100L) &&
            mediaFrameDue(1_000L, 5_000L, 100L)
    }
    check("frame cadence backwards clock is due") {
        mediaFrameDue(5_000L, 1_000L, 100L)
    }
    check("seek seconds convert and clamp") {
        mediaSeekMs(0f) == 0 &&
            mediaSeekMs(12.5f) == 12_500 &&
            mediaSeekMs(-3f) == 0 &&
            mediaSeekMs(0.0004f) == 0
    }
    check("seek refuses NaN and infinite") {
        mediaSeekMs(Float.NaN) == null &&
            mediaSeekMs(Float.POSITIVE_INFINITY) == null &&
            mediaSeekMs(Float.NEGATIVE_INFINITY) == null
    }
    check("decoder volume clamps, NaN refuses") {
        mediaDecoderVolume(0.5f) == 0.5f &&
            mediaDecoderVolume(-1f) == 0f &&
            mediaDecoderVolume(2f) == 1f &&
            mediaDecoderVolume(Float.NaN) == null
    }
    check("stale decoder callbacks drop whole") {
        mediaCallbackCurrent(7, 7) &&
            !mediaCallbackCurrent(8, 7) &&
            !mediaCallbackCurrent(null, 7)
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("platform source wires WebView and MediaPlayer") {
        platform.contains("WebView(context)") &&
            platform.contains("MediaPlayer()") &&
            platform.contains("ImageFormat.YUV_420_888") &&
            platform.contains("packArgbMediaFrame") &&
            platform.contains("packYuv420MediaFrame")
    }
    check("web frames gate on page finish") {
        platform.contains("onPageFinished") &&
            platform.contains("decoder.pageFinished")
    }
    check("platform failures report, urls never logged") {
        platform.contains("onFailure(decoder.key, decoder.url)") &&
            !platform.contains("Log.")
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity wires decoder hook and release") {
        activity.contains("mediaDecoderCommands = { commands ->") &&
            activity.contains("submitMediaFrame(") &&
            activity.contains("reportMediaDecoderFailure(") &&
            activity.contains("mediaDecoderSource?.release()")
    }
}
