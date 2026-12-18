package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.AudioStreamSeek
import app.linkpoint.quest.xr.audioStreamSeek
import app.linkpoint.quest.xr.parcelMusicStatusLine
import java.io.File

/**
 * ProbeHarness section 527 (M6 step 473)
 * lives in its own file, like sections
 * 332-526. UNVERIFIED-ON-DEVICE.
 *
 * A parcel audio seek issued under a
 * standing buffering stall stands
 * pending under BUFFERING: the seek
 * rule knew nothing of the stall, so
 * seekTo flipped the word to SEEKING
 * and broke the BUFFERING precedence
 * step 472 established. No check
 * claims a player ran. Docs:
 * docs/M6-AUDIO-STREAM-SEEK-UNDER-STALL.md.
 */
internal fun audioStreamSeekUnderStallChecks(seed: File) {
    // --- 527. M6, audio stream seek under
    // stall, step 473
    // (docs/M6-AUDIO-STREAM-SEEK-UNDER-STALL.md).
    check("wanted seek under stall stands pending") {
        audioStreamSeek(
            completed = false, wantPlaying = true,
            ended = false, buffering = true,
        ) == AudioStreamSeek.PENDING
    }
    check("wanted seek without stall still seeks") {
        audioStreamSeek(
            completed = false, wantPlaying = true,
            ended = false, buffering = false,
        ) == AudioStreamSeek.SEEKS
    }
    check("paused seek under stall still pending") {
        audioStreamSeek(
            completed = false, wantPlaying = false,
            ended = false, buffering = true,
        ) == AudioStreamSeek.PENDING
    }
    check("ended seek under stall ignored") {
        audioStreamSeek(
            completed = false, wantPlaying = true,
            ended = true, buffering = true,
        ) == AudioStreamSeek.IGNORED
    }
    check("completion under stall still resumes") {
        audioStreamSeek(
            completed = true, wantPlaying = true,
            ended = false, buffering = true,
        ) == AudioStreamSeek.RESUMES &&
            audioStreamSeek(
                completed = true, wantPlaying = false,
                ended = false, buffering = true,
            ) == AudioStreamSeek.IGNORED
    }
    check("music row says BUFFERING and SEEKING") {
        parcelMusicStatusLine(true, "https://example.invalid/s", "BUFFERING") ==
            "BUFFERING" &&
            parcelMusicStatusLine(true, "https://example.invalid/s", "SEEKING") ==
            "SEEKING"
    }
    val player = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/audio/" +
            "StreamPlayer.kt",
    ).readText()
    check("seek rule is told of the stall") {
        player.contains(
            "audioStreamSeek(false, wantPlaying, ended, buffering)",
        )
    }
    check("pending seek sets the flag without the word") {
        player.contains(
            "AudioStreamSeek.PENDING -> seeking = true",
        ) && player.split("set(StreamStatus.SEEKING, null)").size - 1 == 2
    }
    check("stall end cannot flip past a pending seek") {
        val body = player.substringAfter(
            "m.setOnInfoListener",
        ).substringBefore("m.setDataSource")
        body.contains(
            "if (wantPlaying && prepared && !seeking && " +
                "status == StreamStatus.BUFFERING)",
        )
    }
    check("apply surfaces SEEKING once the stall ends") {
        player.contains(
            "else if (wantPlaying && seeking && !buffering && " +
                "status != StreamStatus.SEEKING) " +
                "set(StreamStatus.SEEKING, null)",
        )
    }
    check("apply cannot start against seek or stall") {
        player.contains(
            "!buffering && !seeking && " +
                "audioStreamMayStart(ended, wantPlaying)",
        ) && player.split(".start()").size - 1 == 1
    }
    check("seek completion under stall resumes BUFFERING") {
        val body = player.substringAfter(
            "m.setOnSeekCompleteListener",
        ).substringBefore("m.setOnInfoListener")
        body.contains(
            "if (buffering) StreamStatus.BUFFERING else StreamStatus.PLAYING",
        )
    }
    check("end error and release still clear both flags") {
        player.contains(
            "ended = true; buffering = false; seeking = false",
        ) && player.contains(
            "prepared = false; buffering = false; seeking = false",
        ) && player.contains(
            "url = null; ended = false; buffering = false; seeking = false",
        )
    }
}
