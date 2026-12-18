package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaEnded
import app.linkpoint.quest.session.mediaEnded
import app.linkpoint.quest.session.mediaEndedStatusLine
import java.io.File

/**
 * ProbeHarness section 519 (M6 step 465)
 * lives in its own file, like sections
 * 332-518. UNVERIFIED-ON-DEVICE.
 *
 * A VIDEO decoder's completion call is
 * reported on the wearer's status line
 * the first time a decoder ends;
 * repeats stay silent, the call carries
 * nothing to read, playback is not
 * restarted, and the decoder is not
 * stopped. No check claims a player
 * ran. Docs: docs/M6-MEDIA-ENDED.md.
 */
internal fun mediaEndedChecks(seed: File) {
    // --- 519. M6, media ended,
    // step 465
    // (docs/M6-MEDIA-ENDED.md).
    check("first ended reported both kinds") {
        mediaEnded(false, true, false) ==
            MediaEnded.REPORTED &&
            mediaEnded(false, false, false) ==
                MediaEnded.REPORTED
    }
    check("repeat ended stays silent") {
        mediaEnded(true, true, false) ==
            MediaEnded.IGNORED &&
            mediaEnded(true, false, false) ==
                MediaEnded.IGNORED
    }
    check("paused and kind change nothing") {
        mediaEnded(false, true, true) ==
            MediaEnded.REPORTED &&
            mediaEnded(false, false, true) ==
                MediaEnded.REPORTED &&
            mediaEnded(true, true, true) ==
                MediaEnded.IGNORED &&
            mediaEnded(true, false, true) ==
                MediaEnded.IGNORED
    }
    check("ended lines name face and parcel") {
        mediaEndedStatusLine(
            2, true, MediaEnded.REPORTED,
        ) == "FACE 2 ENDED" &&
            mediaEndedStatusLine(
                0, true, MediaEnded.REPORTED,
            ) == "FACE 0 ENDED" &&
            mediaEndedStatusLine(
                0, false, MediaEnded.REPORTED,
            ) == "PARCEL ENDED"
    }
    check("ignored ended has no line") {
        mediaEndedStatusLine(
            2, true, MediaEnded.IGNORED,
        ) == "" &&
            mediaEndedStatusLine(
                0, false, MediaEnded.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports first current only") {
        val body = platform.substringAfter(
            "player.setOnCompletionListener",
        ).substringBefore(
            "player.setDataSource",
        )
        body.isNotEmpty() &&
            body.contains("current(decoder)") &&
            body.contains("mediaEnded(") &&
            body.contains(
                "MediaEnded.REPORTED",
            ) &&
            body.contains("endedReported") &&
            body.contains("onEnded(")
    }
    check("ended call never read, none restarted") {
        val body = platform.substringAfter(
            "player.setOnCompletionListener",
        ).substringBefore(
            "player.setDataSource",
        )
        body.contains("{ _ ->") &&
            !body.contains(".start()") &&
            !body.contains("isLooping") &&
            !body.contains("Log")
    }
    check("decoder not stopped by ended") {
        val body = platform.substringAfter(
            "player.setOnCompletionListener",
        ).substringBefore(
            "player.setDataSource",
        )
        !body.contains("fail(") &&
            !body.contains(".stop") &&
            !body.contains(".pause()") &&
            !body.contains(".reset") &&
            !body.contains(".release") &&
            !body.contains("seekTo")
    }
    check("exactly one completion listener") {
        platform.split(
            "setOnCompletionListener",
        ).size - 1 == 1 &&
            platform.split(
                "endedReported",
            ).size - 1 == 3
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaEnded(",
        ).substringBefore(
            "private fun onMediaDrmInfo(",
        )
        activity.contains("onEnded = {") &&
            body.contains(
                "mediaEndedStatusLine(",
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
    check("ended carries no media content") {
        val body = platform.substringAfter(
            "player.setOnCompletionListener",
        ).substringBefore(
            "player.setDataSource",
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
            platform.contains("setOnDrmInfoListener") &&
            platform.contains(
                "addOnRoutingChangedListener",
            )
    }
    check("completion listener before prepare") {
        platform.indexOf(
            "player.setOnCompletionListener",
        ) in 0 until platform.indexOf(
            "player.prepareAsync()",
        )
    }
}
