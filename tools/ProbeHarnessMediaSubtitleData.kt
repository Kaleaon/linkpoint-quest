package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaSubtitleData
import app.linkpoint.quest.session.mediaSubtitleData
import app.linkpoint.quest.session.mediaSubtitleDataStatusLine
import java.io.File

/**
 * ProbeHarness section 515 (M6 step 461)
 * lives in its own file, like sections
 * 332-514. UNVERIFIED-ON-DEVICE.
 *
 * A VIDEO decoder's subtitle-data call is
 * reported on the wearer's status line
 * the first time a decoder is told;
 * repeats stay silent, the data
 * the call carries is never read, and
 * the decoder is not stopped. No check
 * claims a player ran. Docs:
 * docs/M6-MEDIA-SUBTITLE-DATA.md.
 */
internal fun mediaSubtitleDataChecks(seed: File) {
    // --- 515. M6, media subtitle data,
    // step 461 (docs/M6-MEDIA-
    // SUBTITLE-DATA.md).
    check("first subtitle data reported both kinds") {
        mediaSubtitleData(false, true, false) ==
            MediaSubtitleData.REPORTED &&
            mediaSubtitleData(false, false, false) ==
                MediaSubtitleData.REPORTED
    }
    check("repeat subtitle data stays silent") {
        mediaSubtitleData(true, true, false) ==
            MediaSubtitleData.IGNORED &&
            mediaSubtitleData(true, false, false) ==
                MediaSubtitleData.IGNORED
    }
    check("paused and kind change nothing") {
        mediaSubtitleData(false, true, true) ==
            MediaSubtitleData.REPORTED &&
            mediaSubtitleData(false, false, true) ==
                MediaSubtitleData.REPORTED &&
            mediaSubtitleData(true, true, true) ==
                MediaSubtitleData.IGNORED &&
            mediaSubtitleData(true, false, true) ==
                MediaSubtitleData.IGNORED
    }
    check("subtitle data lines name face and parcel") {
        mediaSubtitleDataStatusLine(
            2, true, MediaSubtitleData.REPORTED,
        ) == "FACE 2 SUBTITLE DATA" &&
            mediaSubtitleDataStatusLine(
                0, true, MediaSubtitleData.REPORTED,
            ) == "FACE 0 SUBTITLE DATA" &&
            mediaSubtitleDataStatusLine(
                0, false, MediaSubtitleData.REPORTED,
            ) == "PARCEL SUBTITLE DATA"
    }
    check("ignored subtitle data has no line") {
        mediaSubtitleDataStatusLine(
            2, true, MediaSubtitleData.IGNORED,
        ) == "" &&
            mediaSubtitleDataStatusLine(
                0, false, MediaSubtitleData.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports first current only") {
        val body = platform.substringAfter(
            "player.setOnSubtitleDataListener",
        ).substringBefore(
            "player.setOnCompletionListener",
        )
        body.isNotEmpty() &&
            body.contains("current(decoder)") &&
            body.contains("mediaSubtitleData(") &&
            body.contains(
                "MediaSubtitleData.REPORTED",
            ) &&
            body.contains("subtitleDataReported") &&
            body.contains("onSubtitleData(")
    }
    check("subtitle data never read") {
        val body = platform.substringAfter(
            "player.setOnSubtitleDataListener",
        ).substringBefore(
            "player.setOnCompletionListener",
        )
        body.contains("{ _, _ ->") &&
            !body.contains("getData") &&
            !body.contains("getTrackIndex") &&
            !body.contains("Log")
    }
    check("decoder not stopped by subtitle data") {
        val body = platform.substringAfter(
            "player.setOnSubtitleDataListener",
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
    check("exactly one subtitle data listener") {
        platform.split(
            "setOnSubtitleDataListener",
        ).size - 1 == 1 &&
            platform.split(
                "subtitleDataReported",
            ).size - 1 == 3
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaSubtitleData(",
        ).substringBefore(
            "private fun onMediaTimedMetadata(",
        )
        activity.contains("onSubtitleData = {") &&
            body.contains(
                "mediaSubtitleDataStatusLine(",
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
    check("subtitle data carries no media content") {
        val body = platform.substringAfter(
            "player.setOnSubtitleDataListener",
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
    check("subtitle data listener before prepare") {
        platform.indexOf(
            "player.setOnSubtitleDataListener",
        ) in 0 until platform.indexOf(
            "player.prepareAsync()",
        )
    }
}
