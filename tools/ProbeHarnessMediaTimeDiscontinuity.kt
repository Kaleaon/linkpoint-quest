package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaTimeDiscontinuity
import app.linkpoint.quest.session.mediaTimeDiscontinuity
import app.linkpoint.quest.session.mediaTimeDiscontinuityStatusLine
import java.io.File

/**
 * ProbeHarness section 516 (M6 step 462)
 * lives in its own file, like sections
 * 332-515. UNVERIFIED-ON-DEVICE.
 *
 * A VIDEO decoder's media-time
 * discontinuity call is reported on the
 * wearer's status line the first time a
 * decoder is told; repeats stay silent,
 * the timestamp the call carries is
 * never read, and the decoder is not
 * stopped. No check claims a player
 * ran. Docs:
 * docs/M6-MEDIA-TIME-DISCONTINUITY.md.
 */
internal fun mediaTimeDiscontinuityChecks(seed: File) {
    // --- 516. M6, media time
    // discontinuity, step 462
    // (docs/M6-MEDIA-TIME-
    // DISCONTINUITY.md).
    check("first discontinuity reported both kinds") {
        mediaTimeDiscontinuity(false, true, false) ==
            MediaTimeDiscontinuity.REPORTED &&
            mediaTimeDiscontinuity(false, false, false) ==
                MediaTimeDiscontinuity.REPORTED
    }
    check("repeat discontinuity stays silent") {
        mediaTimeDiscontinuity(true, true, false) ==
            MediaTimeDiscontinuity.IGNORED &&
            mediaTimeDiscontinuity(true, false, false) ==
                MediaTimeDiscontinuity.IGNORED
    }
    check("paused and kind change nothing") {
        mediaTimeDiscontinuity(false, true, true) ==
            MediaTimeDiscontinuity.REPORTED &&
            mediaTimeDiscontinuity(false, false, true) ==
                MediaTimeDiscontinuity.REPORTED &&
            mediaTimeDiscontinuity(true, true, true) ==
                MediaTimeDiscontinuity.IGNORED &&
            mediaTimeDiscontinuity(true, false, true) ==
                MediaTimeDiscontinuity.IGNORED
    }
    check("discontinuity lines name face and parcel") {
        mediaTimeDiscontinuityStatusLine(
            2, true, MediaTimeDiscontinuity.REPORTED,
        ) == "FACE 2 TIME DISCONTINUITY" &&
            mediaTimeDiscontinuityStatusLine(
                0, true, MediaTimeDiscontinuity.REPORTED,
            ) == "FACE 0 TIME DISCONTINUITY" &&
            mediaTimeDiscontinuityStatusLine(
                0, false, MediaTimeDiscontinuity.REPORTED,
            ) == "PARCEL TIME DISCONTINUITY"
    }
    check("ignored discontinuity has no line") {
        mediaTimeDiscontinuityStatusLine(
            2, true, MediaTimeDiscontinuity.IGNORED,
        ) == "" &&
            mediaTimeDiscontinuityStatusLine(
                0, false, MediaTimeDiscontinuity.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports first current only") {
        val body = platform.substringAfter(
            "player.setOnMediaTimeDiscontinuityListener",
        ).substringBefore(
            "player.setOnCompletionListener",
        )
        body.isNotEmpty() &&
            body.contains("current(decoder)") &&
            body.contains("mediaTimeDiscontinuity(") &&
            body.contains(
                "MediaTimeDiscontinuity.REPORTED",
            ) &&
            body.contains("timeDiscontinuityReported") &&
            body.contains("onTimeDiscontinuity(")
    }
    check("timestamp never read") {
        val body = platform.substringAfter(
            "player.setOnMediaTimeDiscontinuityListener",
        ).substringBefore(
            "player.setOnCompletionListener",
        )
        body.contains("{ _, _ ->") &&
            !body.contains("getAnchorMediaTimeUs") &&
            !body.contains("getAnchorSystemNanoTime") &&
            !body.contains("getMediaClockRate") &&
            !body.contains("Log")
    }
    check("decoder not stopped by discontinuity") {
        val body = platform.substringAfter(
            "player.setOnMediaTimeDiscontinuityListener",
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
    check("exactly one discontinuity listener") {
        platform.split(
            "setOnMediaTimeDiscontinuityListener",
        ).size - 1 == 1 &&
            platform.split(
                "timeDiscontinuityReported",
            ).size - 1 == 3
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaTimeDiscontinuity(",
        ).substringBefore(
            "private fun onMediaSubtitleData(",
        )
        activity.contains("onTimeDiscontinuity = {") &&
            body.contains(
                "mediaTimeDiscontinuityStatusLine(",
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
    check("discontinuity carries no media content") {
        val body = platform.substringAfter(
            "player.setOnMediaTimeDiscontinuityListener",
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
    check("discontinuity listener before prepare") {
        platform.indexOf(
            "player.setOnMediaTimeDiscontinuityListener",
        ) in 0 until platform.indexOf(
            "player.prepareAsync()",
        )
    }
}
