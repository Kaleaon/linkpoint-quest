package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaBuffering
import app.linkpoint.quest.session.mediaBuffering
import app.linkpoint.quest.session.mediaBufferingStatusLine
import java.io.File

/**
 * ProbeHarness section 511 (M6 step 457)
 * lives in its own file, like sections
 * 332-510. UNVERIFIED-ON-DEVICE.
 *
 * A VIDEO decoder's buffering update is
 * reported on the wearer's status line
 * the first time a decoder is told;
 * repeats stay silent, the percent the
 * call carries is never read, and the
 * decoder is not stopped. No check
 * claims a player ran. Docs:
 * docs/M6-MEDIA-BUFFERING.md.
 */
internal fun mediaBufferingChecks(seed: File) {
    // --- 511. M6, media buffering,
    // step 457 (docs/M6-MEDIA-
    // BUFFERING.md).
    check("first buffering reported both kinds") {
        mediaBuffering(false, true, false) ==
            MediaBuffering.REPORTED &&
            mediaBuffering(false, false, false) ==
                MediaBuffering.REPORTED
    }
    check("repeat buffering stays silent") {
        mediaBuffering(true, true, false) ==
            MediaBuffering.IGNORED &&
            mediaBuffering(true, false, false) ==
                MediaBuffering.IGNORED
    }
    check("paused and kind change nothing") {
        mediaBuffering(false, true, true) ==
            MediaBuffering.REPORTED &&
            mediaBuffering(false, false, true) ==
                MediaBuffering.REPORTED &&
            mediaBuffering(true, true, true) ==
                MediaBuffering.IGNORED &&
            mediaBuffering(true, false, true) ==
                MediaBuffering.IGNORED
    }
    check("buffering lines name face and parcel") {
        mediaBufferingStatusLine(
            2, true, MediaBuffering.REPORTED,
        ) == "FACE 2 BUFFERING" &&
            mediaBufferingStatusLine(
                0, true, MediaBuffering.REPORTED,
            ) == "FACE 0 BUFFERING" &&
            mediaBufferingStatusLine(
                0, false, MediaBuffering.REPORTED,
            ) == "PARCEL BUFFERING"
    }
    check("ignored buffering has no line") {
        mediaBufferingStatusLine(
            2, true, MediaBuffering.IGNORED,
        ) == "" &&
            mediaBufferingStatusLine(
                0, false, MediaBuffering.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports first current only") {
        val body = platform.substringAfter(
            "player.setOnBufferingUpdateListener",
        ).substringBefore(
            "player.setOnCompletionListener",
        )
        body.isNotEmpty() &&
            body.contains("current(decoder)") &&
            body.contains("mediaBuffering(") &&
            body.contains(
                "MediaBuffering.REPORTED",
            ) &&
            body.contains("bufferingReported") &&
            body.contains("onBuffering(")
    }
    check("buffering percent never read") {
        val body = platform.substringAfter(
            "player.setOnBufferingUpdateListener",
        ).substringBefore(
            "player.setOnCompletionListener",
        )
        body.contains("{ _, _ ->") &&
            !body.contains("percent") &&
            !body.contains("%") &&
            !body.contains("Log")
    }
    check("decoder not stopped by buffering") {
        val body = platform.substringAfter(
            "player.setOnBufferingUpdateListener",
        ).substringBefore(
            "player.setOnCompletionListener",
        )
        !body.contains("fail(") &&
            !body.contains(".stop") &&
            !body.contains(".pause()") &&
            !body.contains(".reset") &&
            !body.contains(".release") &&
            !body.contains("seekTo")
    }
    check("exactly one buffering listener") {
        platform.split(
            "setOnBufferingUpdateListener",
        ).size - 1 == 1 &&
            platform.split(
                "bufferingReported",
            ).size - 1 == 3
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaBuffering(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onBuffering = {") &&
            body.contains(
                "mediaBufferingStatusLine(",
            ) &&
            body.contains("mediaControlsStatus = line") &&
            body.contains(
                "mediaControlsStatusError = false",
            ) &&
            body.contains("touchStatus = line") &&
            !body.contains("navigateMedia") &&
            !body.contains("controlMedia") &&
            !body.contains("viewerSession")
    }
    check("buffering carries no media content") {
        val body = platform.substringAfter(
            "player.setOnBufferingUpdateListener",
        ).substringBefore(
            "player.setOnCompletionListener",
        )
        !body.contains("url") &&
            !body.contains(" title") &&
            !body.contains("getTrackInfo") &&
            !body.contains("metrics")
    }
    check("info and error listeners still stand") {
        platform.contains("setOnErrorListener") &&
            platform.contains("setOnInfoListener") &&
            platform.contains("setOnPreparedListener") &&
            platform.contains("setOnCompletionListener")
    }
    check("buffering listener before prepare") {
        platform.indexOf(
            "player.setOnBufferingUpdateListener",
        ) in 0 until platform.indexOf(
            "player.prepareAsync()",
        )
    }
}
