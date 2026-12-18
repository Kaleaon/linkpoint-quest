package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.AudioStreamBuffering
import app.linkpoint.quest.xr.audioStreamBuffering
import app.linkpoint.quest.xr.parcelMusicStatusLine
import java.io.File

/**
 * ProbeHarness section 528 (M6 step 474)
 * lives in its own file, like sections
 * 332-527. UNVERIFIED-ON-DEVICE.
 *
 * A parcel audio stall reported before
 * the stream is prepared stands pending
 * under PREPARING, and a stall reported
 * after an error is ignored under
 * ERROR: the buffering rule knew ended
 * but not prepared or errored, so a
 * pre-prepared stall overwrote
 * PREPARING with BUFFERING and its end
 * flipped to PLAYING before apply may
 * start, and a post-error stall flipped
 * ERROR to BUFFERING then PLAYING over
 * a dead player. No check claims a
 * player ran. Docs:
 * docs/M6-AUDIO-STREAM-BUFFERING-UNPREPARED.md.
 */
internal fun audioStreamBufferingUnpreparedChecks(seed: File) {
    // --- 528. M6, audio stream buffering
    // unprepared, step 474
    // (docs/M6-AUDIO-STREAM-BUFFERING-UNPREPARED.md).
    check("wanted stall before prepared stands pending") {
        audioStreamBuffering(
            started = true, wantPlaying = true,
            ended = false, prepared = false,
        ) == AudioStreamBuffering.PENDING
    }
    check("wanted stall once prepared still stalls") {
        audioStreamBuffering(
            started = true, wantPlaying = true,
            ended = false, prepared = true,
        ) == AudioStreamBuffering.STALLS
    }
    check("paused stall before prepared still pending") {
        audioStreamBuffering(
            started = true, wantPlaying = false,
            ended = false, prepared = false,
        ) == AudioStreamBuffering.PENDING
    }
    check("stall end before prepared still resumes") {
        audioStreamBuffering(
            started = false, wantPlaying = true,
            ended = false, prepared = false,
        ) == AudioStreamBuffering.RESUMES &&
            audioStreamBuffering(
                started = false, wantPlaying = false,
                ended = false, prepared = false,
            ) == AudioStreamBuffering.RESUMES
    }
    check("stall after error ignored, start and end") {
        audioStreamBuffering(
            started = true, wantPlaying = true,
            ended = false, prepared = false,
            errored = true,
        ) == AudioStreamBuffering.IGNORED &&
            audioStreamBuffering(
                started = false, wantPlaying = true,
                ended = false, prepared = false,
                errored = true,
            ) == AudioStreamBuffering.IGNORED
    }
    check("ended stall still ignored unprepared") {
        audioStreamBuffering(
            started = true, wantPlaying = true,
            ended = true, prepared = false,
        ) == AudioStreamBuffering.IGNORED
    }
    check("music row says BUFFERING and COULD NOT PLAY") {
        parcelMusicStatusLine(true, "https://example.invalid/s", "BUFFERING") ==
            "BUFFERING" &&
            parcelMusicStatusLine(true, "https://example.invalid/s", "ERROR") ==
            "COULD NOT PLAY"
    }
    val player = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/audio/" +
            "StreamPlayer.kt",
    ).readText()
    check("buffering rule is told prepared and errored") {
        player.contains(
            "audioStreamBuffering(started, wantPlaying, ended, prepared, errored)",
        )
    }
    check("pending stall sets the flag without the word") {
        player.contains(
            "AudioStreamBuffering.PENDING -> buffering = true",
        ) && player.split("set(StreamStatus.BUFFERING, null)").size - 1 == 2
    }
    check("stall end word flip gated on prepared") {
        val body = player.substringAfter(
            "m.setOnInfoListener",
        ).substringBefore("m.setDataSource")
        body.contains(
            "if (wantPlaying && prepared && !seeking && " +
                "status == StreamStatus.BUFFERING)",
        )
    }
    check("apply surfaces BUFFERING once prepared under stall") {
        player.contains(
            "else if (wantPlaying && buffering && " +
                "status != StreamStatus.BUFFERING) " +
                "set(StreamStatus.BUFFERING, null)",
        )
    }
    check("apply cannot start against stall or unprepared") {
        player.contains(
            "if (!audioStreamMayApply(prepared, errored)) return",
        ) && player.contains(
            "!buffering && !seeking && " +
                "audioStreamMayStart(ended, wantPlaying)",
        ) && player.split(".start()").size - 1 == 1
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
