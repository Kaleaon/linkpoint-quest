package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.audioStreamCallbackStands
import app.linkpoint.quest.xr.parcelMusicStatusLine
import java.io.File

/**
 * ProbeHarness section 529 (M6 step 475)
 * lives in its own file, like sections
 * 332-528. UNVERIFIED-ON-DEVICE.
 *
 * A parcel audio callback from a
 * replaced player is stale: all five
 * listeners wrote the shared flags and
 * status word with no identity guard,
 * while a new address and the error
 * retry release the old player and
 * open a new one — so a queued stale
 * prepared could error the successor
 * through apply, and a stale error or
 * completion could stand ERROR or
 * ENDED over it. No check claims a
 * player ran. Docs:
 * docs/M6-AUDIO-STREAM-STALE-CALLBACK.md.
 */
internal fun audioStreamStaleCallbackChecks(seed: File) {
    // --- 529. M6, audio stream stale
    // callback, step 475
    // (docs/M6-AUDIO-STREAM-STALE-CALLBACK.md).
    check("current player's callback stands") {
        audioStreamCallbackStands(current = true)
    }
    check("replaced player's callback is stale") {
        !audioStreamCallbackStands(current = false)
    }
    check("music row words unchanged") {
        parcelMusicStatusLine(true, "https://example.invalid/s", "PREPARING") ==
            "LOADING STREAM..." &&
            parcelMusicStatusLine(true, "https://example.invalid/s", "ERROR") ==
            "COULD NOT PLAY" &&
            parcelMusicStatusLine(true, "https://example.invalid/s", "ENDED") ==
            "ENDED"
    }
    val player = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/audio/" +
            "StreamPlayer.kt",
    ).readText()
    check("identity rule asked once, of the current player") {
        player.split("audioStreamCallbackStands(player === m)").size - 1 == 1
    }
    check("all five listeners guard on identity") {
        player.split("callbackStands(m)").size - 1 == 5
    }
    check("prepared stands only for the current player") {
        val body = player.substringAfter(
            "m.setOnPreparedListener",
        ).substringBefore("m.setOnCompletionListener")
        body.contains("if (callbackStands(m))") &&
            body.contains("prepared = true") &&
            body.contains("pendingSeekMs?.let")
    }
    check("completion stands only for the current player") {
        val body = player.substringAfter(
            "m.setOnCompletionListener",
        ).substringBefore("m.setOnErrorListener")
        body.contains(
            "callbackStands(m) && audioStreamEnds(it.isLooping)",
        ) && body.contains("StreamStatus.ENDED")
    }
    check("error stands only for the current player, still consumed") {
        val body = player.substringAfter(
            "m.setOnErrorListener",
        ).substringBefore("m.setOnSeekCompleteListener")
        body.contains("if (callbackStands(m))") &&
            body.contains("errored = true") &&
            body.contains("StreamStatus.ERROR")
    }
    check("seek completion stands only for the current player") {
        val body = player.substringAfter(
            "m.setOnSeekCompleteListener",
        ).substringBefore("m.setOnInfoListener")
        body.contains(
            "if (!callbackStands(m) || !seeking) " +
                "return@setOnSeekCompleteListener",
        )
    }
    check("info stands only for the current player") {
        val body = player.substringAfter(
            "m.setOnInfoListener",
        ).substringBefore("m.setDataSource")
        body.contains(
            "if (!callbackStands(m)) return@setOnInfoListener true",
        ) && body.contains("return@setOnInfoListener false")
    }
    check("replacement paths still release then reopen") {
        player.contains(
            "release(); this.url = address; open(address)",
        ) && player.contains("if (!url.isNullOrBlank()) open(url)")
    }
    check("apply and start gates unchanged") {
        player.contains(
            "if (!audioStreamMayApply(prepared, errored)) return",
        ) && player.split(".start()").size - 1 == 1
    }
    check("status enum unchanged by the guard") {
        player.contains(
            "enum class StreamStatus " +
                "{ IDLE, PREPARING, PLAYING, BUFFERING, SEEKING, PAUSED, ENDED, ERROR }",
        )
    }
}
