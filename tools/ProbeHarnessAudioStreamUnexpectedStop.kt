package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.audioStreamMayApply
import app.linkpoint.quest.xr.audioStreamRetry
import app.linkpoint.quest.xr.parcelMusicStatusLine
import java.io.File

/**
 * ProbeHarness section 524 (M6 step 470)
 * lives in its own file, like sections
 * 332-523. UNVERIFIED-ON-DEVICE.
 *
 * A parcel audio stream that stops
 * unexpectedly stands errored: apply()'s
 * IllegalStateException catch stood ERROR
 * but left prepared true and errored
 * false, so the per-frame plan re-applied
 * against the dead player every frame and
 * step 469's deliberate retry never saw
 * it. No check claims a player ran. Docs:
 * docs/M6-AUDIO-STREAM-UNEXPECTED-STOP.md.
 */
internal fun audioStreamUnexpectedStopChecks(seed: File) {
    // --- 524. M6, audio stream unexpected
    // stop, step 470
    // (docs/M6-AUDIO-STREAM-UNEXPECTED-STOP.md).
    check("prepared unerrored stream may apply") {
        audioStreamMayApply(prepared = true, errored = false)
    }
    check("errored stream never applies") {
        !audioStreamMayApply(prepared = true, errored = true)
    }
    check("unprepared stream never applies") {
        !audioStreamMayApply(prepared = false, errored = false) &&
            !audioStreamMayApply(prepared = false, errored = true)
    }
    check("stood error retries when asked again") {
        audioStreamRetry(
            errored = true, wasWantPlaying = false, wantPlaying = true,
        ) && !audioStreamRetry(
            errored = true, wasWantPlaying = true, wantPlaying = true,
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
    check("apply gated on the pure rule") {
        player.contains(
            "if (!audioStreamMayApply(prepared, errored)) return",
        ) && player.split("audioStreamMayApply(").size - 1 == 1
    }
    check("unexpected stop stands errored") {
        player.contains(
            "prepared = false; buffering = false; seeking = false; " +
                "errored = true; seekFromEnded = false\n            set(StreamStatus.ERROR, " +
                "\"The player stopped unexpectedly\")",
        )
    }
    check("exactly one unexpected-stop catch") {
        player.split("catch (e: IllegalStateException)").size - 1 == 1 &&
            player.split("The player stopped unexpectedly").size - 1 == 1
    }
    check("error listener stands the same state") {
        player.split(
            "prepared = false; buffering = false; seeking = false; " +
                "errored = true",
        ).size - 1 == 3
    }
    check("release clears the stood error") {
        player.contains(
            "url = null; ended = false; buffering = false; " +
                "seeking = false; errored = false",
        )
    }
    check("retry still reopens the same address once") {
        player.contains(
            "audioStreamRetry(errored, wantPlaying, play)",
        ) && player.contains(
            "release(); this.url = address; open(address)",
        )
    }
    check("no new status word for the stood error") {
        player.contains(
            "enum class StreamStatus " +
                "{ IDLE, PREPARING, PLAYING, BUFFERING, SEEKING, PAUSED, ENDED, ERROR }",
        )
    }
    check("apply gate stands before any start") {
        player.indexOf("audioStreamMayApply(prepared, errored)") in
            0 until player.indexOf("m.start()")
    }
}
