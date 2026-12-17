package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaTimedText
import app.linkpoint.quest.session.mediaTimedText
import app.linkpoint.quest.session.mediaTimedTextStatusLine
import java.io.File

/**
 * ProbeHarness section 513 (M6 step 459)
 * lives in its own file, like sections
 * 332-512. UNVERIFIED-ON-DEVICE.
 *
 * A VIDEO decoder's timed-text call is
 * reported on the wearer's status line
 * the first time a decoder is told;
 * repeats stay silent, the text
 * the call carries is never read, and
 * the decoder is not stopped. No check
 * claims a player ran. Docs:
 * docs/M6-MEDIA-TIMED-TEXT.md.
 */
internal fun mediaTimedTextChecks(seed: File) {
    // --- 513. M6, media timed text,
    // step 459 (docs/M6-MEDIA-
    // TIMED-TEXT.md).
    check("first timed text reported both kinds") {
        mediaTimedText(false, true, false) ==
            MediaTimedText.REPORTED &&
            mediaTimedText(false, false, false) ==
                MediaTimedText.REPORTED
    }
    check("repeat timed text stays silent") {
        mediaTimedText(true, true, false) ==
            MediaTimedText.IGNORED &&
            mediaTimedText(true, false, false) ==
                MediaTimedText.IGNORED
    }
    check("paused and kind change nothing") {
        mediaTimedText(false, true, true) ==
            MediaTimedText.REPORTED &&
            mediaTimedText(false, false, true) ==
                MediaTimedText.REPORTED &&
            mediaTimedText(true, true, true) ==
                MediaTimedText.IGNORED &&
            mediaTimedText(true, false, true) ==
                MediaTimedText.IGNORED
    }
    check("timed text lines name face and parcel") {
        mediaTimedTextStatusLine(
            2, true, MediaTimedText.REPORTED,
        ) == "FACE 2 TIMED TEXT" &&
            mediaTimedTextStatusLine(
                0, true, MediaTimedText.REPORTED,
            ) == "FACE 0 TIMED TEXT" &&
            mediaTimedTextStatusLine(
                0, false, MediaTimedText.REPORTED,
            ) == "PARCEL TIMED TEXT"
    }
    check("ignored timed text has no line") {
        mediaTimedTextStatusLine(
            2, true, MediaTimedText.IGNORED,
        ) == "" &&
            mediaTimedTextStatusLine(
                0, false, MediaTimedText.IGNORED,
            ) == ""
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("standing reports first current only") {
        val body = platform.substringAfter(
            "player.setOnTimedTextListener",
        ).substringBefore(
            "player.setOnCompletionListener",
        )
        body.isNotEmpty() &&
            body.contains("current(decoder)") &&
            body.contains("mediaTimedText(") &&
            body.contains(
                "MediaTimedText.REPORTED",
            ) &&
            body.contains("timedTextReported") &&
            body.contains("onTimedText(")
    }
    check("timed text never read") {
        val body = platform.substringAfter(
            "player.setOnTimedTextListener",
        ).substringBefore(
            "player.setOnCompletionListener",
        )
        body.contains("{ _, _ ->") &&
            !body.contains("getText") &&
            !body.contains("getBounds") &&
            !body.contains("Log")
    }
    check("decoder not stopped by timed text") {
        val body = platform.substringAfter(
            "player.setOnTimedTextListener",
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
    check("exactly one timed text listener") {
        platform.split(
            "setOnTimedTextListener",
        ).size - 1 == 1 &&
            platform.split(
                "timedTextReported",
            ).size - 1 == 3
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports panel else touch") {
        val body = activity.substringAfter(
            "private fun onMediaTimedText(",
        ).substringBefore(
            "private fun onMediaHistoryRefused(",
        )
        activity.contains("onTimedText = {") &&
            body.contains(
                "mediaTimedTextStatusLine(",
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
    check("timed text carries no media content") {
        val body = platform.substringAfter(
            "player.setOnTimedTextListener",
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
    check("timed text listener before prepare") {
        platform.indexOf(
            "player.setOnTimedTextListener",
        ) in 0 until platform.indexOf(
            "player.prepareAsync()",
        )
    }
}
