package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.audioStreamEnds
import app.linkpoint.quest.xr.audioStreamMayStart
import app.linkpoint.quest.xr.audioStreamReplay
import app.linkpoint.quest.xr.parcelMusicStatusLine
import java.io.File

/**
 * ProbeHarness section 520 (M6 step 466)
 * lives in its own file, like sections
 * 332-519. UNVERIFIED-ON-DEVICE.
 *
 * A non-looping parcel audio stream
 * that ends stands ended: the per-frame
 * plan no longer restarts it against
 * its loop flag, and the status word
 * says ENDED. A deliberate replay
 * (play asked again), a seek, or a new
 * address clears the end. No check
 * claims a player ran.
 * Docs: docs/M6-AUDIO-STREAM-ENDED.md.
 */
internal fun audioStreamEndedChecks(seed: File) {
    // --- 520. M6, audio stream ended,
    // step 466
    // (docs/M6-AUDIO-STREAM-ENDED.md).
    check("non-looping completion ends stream") {
        audioStreamEnds(false)
    }
    check("looping completion never ends") {
        !audioStreamEnds(true)
    }
    check("ended stream may not restart on standing want") {
        !audioStreamMayStart(ended = true, wantPlaying = true) &&
            !audioStreamMayStart(ended = true, wantPlaying = false)
    }
    check("unended stream starts only when wanted") {
        audioStreamMayStart(ended = false, wantPlaying = true) &&
            !audioStreamMayStart(ended = false, wantPlaying = false)
    }
    check("play asked again is a deliberate replay") {
        audioStreamReplay(
            ended = true, wasWantPlaying = false, wantPlaying = true,
        )
    }
    check("standing want is no replay") {
        !audioStreamReplay(
            ended = true, wasWantPlaying = true, wantPlaying = true,
        ) && !audioStreamReplay(
            ended = true, wasWantPlaying = true, wantPlaying = false,
        ) && !audioStreamReplay(
            ended = true, wasWantPlaying = false, wantPlaying = false,
        )
    }
    check("unended stream has nothing to replay") {
        !audioStreamReplay(
            ended = false, wasWantPlaying = false, wantPlaying = true,
        )
    }
    check("music row says ENDED") {
        parcelMusicStatusLine(true, "https://example.invalid/s", "ENDED") ==
            "ENDED" &&
            parcelMusicStatusLine(true, "https://example.invalid/s", "PLAYING") ==
            "PLAYING" &&
            parcelMusicStatusLine(false, "https://example.invalid/s", "ENDED") ==
            "MUSIC OFF"
    }
    val player = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/audio/" +
            "StreamPlayer.kt",
    ).readText()
    check("completion stands ENDED, not PAUSED") {
        val body = player.substringAfter(
            "m.setOnCompletionListener",
        ).substringBefore("m.setOnErrorListener")
        body.contains("audioStreamEnds(it.isLooping)") &&
            body.contains("ended = true") &&
            body.contains("StreamStatus.ENDED") &&
            !body.contains("StreamStatus.PAUSED") &&
            !body.contains(".start()")
    }
    check("apply gates start on the pure rule") {
        player.contains(
            "audioStreamMayStart(ended, wantPlaying) && !m.isPlaying",
        ) && player.split(".start()").size - 1 == 1
    }
    check("replay seek and release clear the end") {
        player.contains(
            "audioStreamReplay(ended, wantPlaying, play)",
        ) && player.contains(
            "if (status == StreamStatus.ENDED) " +
                "set(StreamStatus.PAUSED, null)",
        ) && player.contains("url = null; ended = false")
    }
    check("exactly one completion listener") {
        player.split("setOnCompletionListener").size - 1 == 1 &&
            player.contains(
                "enum class StreamStatus " +
                    "{ IDLE, PREPARING, PLAYING, BUFFERING, SEEKING, PAUSED, ENDED, ERROR }",
            )
    }
    check("error and prepared listeners stand") {
        player.contains("setOnErrorListener") &&
            player.contains("setOnPreparedListener") &&
            player.indexOf("m.setOnCompletionListener") in
            0 until player.indexOf("m.prepareAsync()")
    }
}
