package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaVideoSize
import app.linkpoint.quest.session.mediaVideoSize
import app.linkpoint.quest.session.mediaVideoSizeStatusLine
import java.io.File

/**
 * ProbeHarness section 512 (M6 step 458)
 * lives in its own file, like sections
 * 332-511. UNVERIFIED-ON-DEVICE.
 *
 * A VIDEO decoder's video-size change is
 * reported on the wearer's status line
 * the first time a decoder is told;
 * repeats stay silent, the dimensions
 * the call carries are never read, and
 * the decoder is not stopped. No check
 * claims a player ran. Docs:
 * docs/M6-MEDIA-VIDEO-SIZE.md.
 */
internal fun mediaVideoSizeChecks(seed: File) {
    // --- 512. M6, media video size,
    // step 458 (docs/M6-MEDIA-
    // VIDEO-SIZE.md).
    check("first video size reported both kinds") {
        mediaVideoSize(false, true, false) ==
            MediaVideoSize.REPORTED &&
            mediaVideoSize(false, false, false) ==
                MediaVideoSize.REPORTED
    }
    check("repeat video size stays silent") {
        mediaVideoSize(true, true, false) ==
            MediaVideoSize.IGNORED &&
            mediaVideoSize(true, false, false) ==
                MediaVideoSize.IGNORED
    }
    check("paused and kind change nothing") {
        mediaVideoSize(false, true, true) ==
            MediaVideoSize.REPORTED &&
            mediaVideoSize(false, false, true) ==
                MediaVideoSize.REPORTED &&
            mediaVideoSize(true, true, true) ==
                MediaVideoSize.IGNORED &&
            mediaVideoSize(true, false, true) ==
                MediaVideoSize.IGNORED
    }
    check("video size lines name face and parcel") {
        mediaVideoSizeStatusLine(
            2, true, MediaVideoSize.REPORTED,
        ) == "FACE 2 VIDEO SIZE" &&
            mediaVideoSizeStatusLine(
                0, true, MediaVideoSize.REPORTED,
            ) == "FACE 0 VIDEO SIZE" &&
            mediaVideoSizeStatusLine(
                0, false, MediaVideoSize.REPORTED,
            ) == "PARCEL VIDEO SIZE"
    }
    check("ignored video size has no line") {
        mediaVideoSizeStatusLine(
            2, true, MediaVideoSize.IGNORED,
        ) == "" &&
            mediaVideoSizeStatusLine(
                0, false, MediaVideoSize.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports first current only") {
        val body = platform.substringAfter(
            "player.setOnVideoSizeChangedListener",
        ).substringBefore(
            "player.setOnCompletionListener",
        )
        body.isNotEmpty() &&
            body.contains("current(decoder)") &&
            body.contains("mediaVideoSize(") &&
            body.contains(
                "MediaVideoSize.REPORTED",
            ) &&
            body.contains("videoSizeReported") &&
            body.contains("onVideoSize(")
    }
    check("video dimensions never read") {
        val body = platform.substringAfter(
            "player.setOnVideoSizeChangedListener",
        ).substringBefore(
            "player.setOnCompletionListener",
        )
        body.contains("{ _, _, _ ->") &&
            !body.contains("width") &&
            !body.contains("height") &&
            !body.contains("Log")
    }
    check("decoder not stopped by video size") {
        val body = platform.substringAfter(
            "player.setOnVideoSizeChangedListener",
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
    check("exactly one video size listener") {
        platform.split(
            "setOnVideoSizeChangedListener",
        ).size - 1 == 1 &&
            platform.split(
                "videoSizeReported",
            ).size - 1 == 3
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaVideoSize(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onVideoSize = {") &&
            body.contains(
                "mediaVideoSizeStatusLine(",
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
    check("video size carries no media content") {
        val body = platform.substringAfter(
            "player.setOnVideoSizeChangedListener",
        ).substringBefore(
            "player.setOnCompletionListener",
        )
        !body.contains("url") &&
            !body.contains(" title") &&
            !body.contains("getTrackInfo") &&
            !body.contains("metrics")
    }
    check("info buffering error listeners stand") {
        platform.contains("setOnErrorListener") &&
            platform.contains("setOnInfoListener") &&
            platform.contains(
                "setOnBufferingUpdateListener",
            ) &&
            platform.contains("setOnPreparedListener") &&
            platform.contains("setOnCompletionListener")
    }
    check("video size listener before prepare") {
        platform.indexOf(
            "player.setOnVideoSizeChangedListener",
        ) in 0 until platform.indexOf(
            "player.prepareAsync()",
        )
    }
}
