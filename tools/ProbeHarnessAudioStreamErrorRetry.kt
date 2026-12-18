package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.audioStreamRetry
import app.linkpoint.quest.xr.parcelMusicStatusLine
import java.io.File

/**
 * ProbeHarness section 523 (M6 step 469)
 * lives in its own file, like sections
 * 332-522. UNVERIFIED-ON-DEVICE.
 *
 * A parcel audio stream that errored
 * retries when play is asked again: the
 * error stood forever, the per-frame
 * plan reopening only on a new address,
 * so toggling music off and on did
 * nothing. A fresh want reopens the
 * same address once; the standing want
 * never retries. No check claims a
 * player ran. Docs:
 * docs/M6-AUDIO-STREAM-ERROR-RETRY.md.
 */
internal fun audioStreamErrorRetryChecks(seed: File) {
    // --- 523. M6, audio stream error
    // retry, step 469
    // (docs/M6-AUDIO-STREAM-ERROR-RETRY.md).
    check("errored stream retries when asked again") {
        audioStreamRetry(
            errored = true, wasWantPlaying = false, wantPlaying = true,
        )
    }
    check("standing want never retries") {
        !audioStreamRetry(
            errored = true, wasWantPlaying = true, wantPlaying = true,
        )
    }
    check("unwanting never retries") {
        !audioStreamRetry(
            errored = true, wasWantPlaying = false, wantPlaying = false,
        ) && !audioStreamRetry(
            errored = true, wasWantPlaying = true, wantPlaying = false,
        )
    }
    check("unerrored stream never retries") {
        !audioStreamRetry(
            errored = false, wasWantPlaying = false, wantPlaying = true,
        )
    }
    check("music row says COULD NOT PLAY on error") {
        parcelMusicStatusLine(true, "https://example.invalid/s", "ERROR") ==
            "COULD NOT PLAY" &&
            parcelMusicStatusLine(true, "https://example.invalid/s", "PLAYING") ==
            "PLAYING"
    }
    val player = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/audio/" +
            "StreamPlayer.kt",
    ).readText()
    check("retry gated on the pure rule in update") {
        player.contains(
            "audioStreamRetry(errored, wantPlaying, play)",
        ) && player.split("audioStreamRetry(").size - 1 == 1
    }
    check("retry reopens the same address once") {
        player.contains(
            "release(); this.url = address; open(address)",
        ) && player.contains("val address = url")
    }
    check("retry never opens a blank address") {
        player.contains("if (!address.isNullOrBlank())")
    }
    check("error listener marks the stream errored") {
        player.contains(
            "prepared = false; buffering = false; seeking = false; " +
                "errored = true",
        )
    }
    check("failed open marks the stream errored") {
        player.contains(
            "player = null; prepared = false; buffering = false; " +
                "seeking = false; errored = true",
        )
    }
    check("release clears the error") {
        player.contains(
            "url = null; ended = false; buffering = false; " +
                "seeking = false; errored = false",
        )
    }
    check("exactly one error listener, before prepare") {
        player.split("m.setOnErrorListener").size - 1 == 1 &&
            player.indexOf("m.setOnErrorListener") in
            0 until player.indexOf("m.prepareAsync()")
    }
    check("status enum unchanged by the retry") {
        player.contains(
            "enum class StreamStatus " +
                "{ IDLE, PREPARING, PLAYING, BUFFERING, SEEKING, PAUSED, ENDED, ERROR }",
        )
    }
}
