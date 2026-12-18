package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.AudioStreamBuffering
import app.linkpoint.quest.xr.audioStreamBuffering
import app.linkpoint.quest.xr.parcelMusicStatusLine
import java.io.File

/**
 * ProbeHarness section 526 (M6 step 472)
 * lives in its own file, like sections
 * 332-525. UNVERIFIED-ON-DEVICE.
 *
 * A parcel audio stall begun while
 * paused stands pending: the buffering
 * rule ignored an unwanted stall, so
 * play pressed before it ended started
 * against it and read PLAYING through
 * its silence — and pausing mid-stall
 * cleared the flag the same way. No
 * check claims a player ran. Docs:
 * docs/M6-AUDIO-STREAM-BUFFERING-PENDING.md.
 */
internal fun audioStreamBufferingPendingChecks(seed: File) {
    // --- 526. M6, audio stream buffering
    // pending, step 472
    // (docs/M6-AUDIO-STREAM-BUFFERING-PENDING.md).
    check("paused stall stands pending") {
        audioStreamBuffering(
            started = true, wantPlaying = false, ended = false,
        ) == AudioStreamBuffering.PENDING
    }
    check("wanted stall still stands buffering") {
        audioStreamBuffering(
            started = true, wantPlaying = true, ended = false,
        ) == AudioStreamBuffering.STALLS
    }
    check("pending stall end clears while paused") {
        audioStreamBuffering(
            started = false, wantPlaying = false, ended = false,
        ) == AudioStreamBuffering.RESUMES
    }
    check("pending stall end resumes while wanted") {
        audioStreamBuffering(
            started = false, wantPlaying = true, ended = false,
        ) == AudioStreamBuffering.RESUMES
    }
    check("ended stall never stands pending") {
        audioStreamBuffering(
            started = true, wantPlaying = false, ended = true,
        ) == AudioStreamBuffering.IGNORED &&
            audioStreamBuffering(
                started = false, wantPlaying = false, ended = true,
            ) == AudioStreamBuffering.IGNORED
    }
    check("music row says BUFFERING, paused says PAUSED") {
        parcelMusicStatusLine(true, "https://example.invalid/s", "BUFFERING") ==
            "BUFFERING" &&
            parcelMusicStatusLine(true, "https://example.invalid/s", "PAUSED") ==
            "PAUSED"
    }
    val player = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/audio/" +
            "StreamPlayer.kt",
    ).readText()
    check("pending stall sets the flag without the word") {
        player.contains(
            "AudioStreamBuffering.PENDING -> buffering = true",
        ) && player.split("set(StreamStatus.BUFFERING, null)").size - 1 == 2
    }
    check("play during a pending stall reads BUFFERING") {
        player.contains(
            "else if (wantPlaying && buffering && " +
                "status != StreamStatus.BUFFERING) " +
                "set(StreamStatus.BUFFERING, null)",
        )
    }
    check("apply cannot start against a pending stall") {
        player.contains(
            "!buffering && !seeking && " +
                "audioStreamMayStart(ended, wantPlaying)",
        ) && player.split(".start()").size - 1 == 1
    }
    check("pausing never clears the pending stall") {
        !player.contains(
            "m.pause(); buffering = false",
        ) && player.contains(
            "m.pause(); set(StreamStatus.PAUSED, null)",
        )
    }
    check("unwanting stands PAUSED, stall still pending") {
        player.contains(
            "status == StreamStatus.BUFFERING || " +
                "status == StreamStatus.SEEKING)) { " +
                "set(StreamStatus.PAUSED, null) }",
        )
    }
    check("stall end clears flag, word only when wanted") {
        val body = player.substringAfter(
            "m.setOnInfoListener",
        ).substringBefore("m.setDataSource")
        body.contains("buffering = false") &&
            body.contains(
                "if (wantPlaying && prepared && !seeking && " +
                    "status == StreamStatus.BUFFERING)",
            )
    }
    check("end error and release still clear the stall") {
        player.contains(
            "ended = true; buffering = false; seeking = false",
        ) && player.contains(
            "prepared = false; buffering = false; seeking = false",
        ) && player.contains(
            "url = null; ended = false; buffering = false; seeking = false",
        )
    }
}
