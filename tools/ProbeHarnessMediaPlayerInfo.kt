package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaPlayerInfo
import app.linkpoint.quest.session.mediaPlayerInfo
import app.linkpoint.quest.session.mediaPlayerInfoStatusLine
import java.io.File

/**
 * ProbeHarness section 510 (M6 step 456)
 * lives in its own file, like sections
 * 332-509. UNVERIFIED-ON-DEVICE.
 *
 * A VIDEO decoder's player info or
 * warning is reported on the wearer's
 * status line the first time a decoder
 * is told; repeats stay silent, the
 * codes are never read, the answer
 * stays false so the info is discarded
 * exactly as having no listener
 * discarded it, and the decoder is not
 * stopped. No check claims a player
 * ran. Docs:
 * docs/M6-MEDIA-PLAYER-INFO.md.
 */
internal fun mediaPlayerInfoChecks(seed: File) {
    // --- 510. M6, media player info,
    // step 456 (docs/M6-MEDIA-PLAYER-
    // INFO.md).
    check("first player info reported both kinds") {
        mediaPlayerInfo(false, true, false) ==
            MediaPlayerInfo.REPORTED &&
            mediaPlayerInfo(false, false, false) ==
                MediaPlayerInfo.REPORTED
    }
    check("repeat player info stays silent") {
        mediaPlayerInfo(true, true, false) ==
            MediaPlayerInfo.IGNORED &&
            mediaPlayerInfo(true, false, false) ==
                MediaPlayerInfo.IGNORED
    }
    check("paused and kind change nothing") {
        mediaPlayerInfo(false, true, true) ==
            MediaPlayerInfo.REPORTED &&
            mediaPlayerInfo(false, false, true) ==
                MediaPlayerInfo.REPORTED &&
            mediaPlayerInfo(true, true, true) ==
                MediaPlayerInfo.IGNORED &&
            mediaPlayerInfo(true, false, true) ==
                MediaPlayerInfo.IGNORED
    }
    check("player info lines name face and parcel") {
        mediaPlayerInfoStatusLine(
            2, true, MediaPlayerInfo.REPORTED,
        ) == "FACE 2 PLAYER INFO" &&
            mediaPlayerInfoStatusLine(
                0, true, MediaPlayerInfo.REPORTED,
            ) == "FACE 0 PLAYER INFO" &&
            mediaPlayerInfoStatusLine(
                0, false, MediaPlayerInfo.REPORTED,
            ) == "PARCEL PLAYER INFO"
    }
    check("ignored player info has no line") {
        mediaPlayerInfoStatusLine(
            2, true, MediaPlayerInfo.IGNORED,
        ) == "" &&
            mediaPlayerInfoStatusLine(
                0, false, MediaPlayerInfo.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports first current only") {
        val body = platform.substringAfter(
            "player.setOnInfoListener",
        ).substringBefore(
            "player.setOnSeekCompleteListener",
        )
        body.isNotEmpty() &&
            body.contains("current(decoder)") &&
            body.contains("mediaPlayerInfo(") &&
            body.contains(
                "MediaPlayerInfo.REPORTED",
            ) &&
            body.contains("playerInfoReported") &&
            body.contains("onPlayerInfo(")
    }
    check("info answer stays false discarded") {
        val body = platform.substringAfter(
            "player.setOnInfoListener",
        ).substringBefore(
            "player.setOnSeekCompleteListener",
        )
        body.contains("false") &&
            !body.contains("true\n        }")
    }
    check("info codes never read") {
        val body = platform.substringAfter(
            "player.setOnInfoListener",
        ).substringBefore(
            "player.setOnSeekCompleteListener",
        )
        body.contains("{ _, _, _ ->") &&
            !body.contains("what") &&
            !body.contains("extra") &&
            !body.contains("Log")
    }
    check("decoder not stopped by player info") {
        val body = platform.substringAfter(
            "player.setOnInfoListener",
        ).substringBefore(
            "player.setOnSeekCompleteListener",
        )
        !body.contains("fail(") &&
            !body.contains(".stop") &&
            !body.contains(".pause()") &&
            !body.contains(".reset") &&
            !body.contains(".release")
    }
    check("exactly one info listener") {
        platform.split(
            "setOnInfoListener",
        ).size - 1 == 1 &&
            platform.split(
                "playerInfoReported",
            ).size - 1 == 3
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaPlayerInfo(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onPlayerInfo = {") &&
            body.contains(
                "mediaPlayerInfoStatusLine(",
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
    check("player info carries no media content") {
        val body = platform.substringAfter(
            "player.setOnInfoListener",
        ).substringBefore(
            "player.setOnSeekCompleteListener",
        )
        !body.contains("url") &&
            !body.contains("title") &&
            !body.contains("getTrackInfo") &&
            !body.contains("metrics")
    }
    check("error listener still stands beside info") {
        platform.contains("setOnErrorListener") &&
            platform.contains("setOnPreparedListener") &&
            platform.contains("setOnCompletionListener")
    }
}
