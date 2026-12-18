package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.AudioStreamSeek
import app.linkpoint.quest.xr.audioStreamSeek
import app.linkpoint.quest.xr.parcelMusicStatusLine
import java.io.File

/**
 * ProbeHarness section 522 (M6 step 468)
 * lives in its own file, like sections
 * 332-521. UNVERIFIED-ON-DEVICE.
 *
 * A parcel audio stream that is seeking
 * stands SEEKING: seekTo is asynchronous,
 * the seek-complete listener the player
 * never had now ends the stand, the
 * per-frame apply cannot start against
 * the seek or flip the word back to
 * PLAYING, and the MUSIC row says
 * SEEKING. No check claims a player
 * ran. Docs:
 * docs/M6-AUDIO-STREAM-SEEKING.md.
 */
internal fun audioStreamSeekingChecks(seed: File) {
    // --- 522. M6, audio stream seeking,
    // step 468
    // (docs/M6-AUDIO-STREAM-SEEKING.md).
    check("wanted stream seek stands") {
        audioStreamSeek(
            completed = false, wantPlaying = true, ended = false,
        ) == AudioStreamSeek.SEEKS
    }
    check("wanted stream seek completion resumes") {
        audioStreamSeek(
            completed = true, wantPlaying = true, ended = false,
        ) == AudioStreamSeek.RESUMES
    }
    check("unwanted stream seek stands pending") {
        audioStreamSeek(
            completed = false, wantPlaying = false, ended = false,
        ) == AudioStreamSeek.PENDING &&
            audioStreamSeek(
                completed = true, wantPlaying = false, ended = false,
            ) == AudioStreamSeek.IGNORED
    }
    check("ended stream seek ignored") {
        audioStreamSeek(
            completed = false, wantPlaying = true, ended = true,
        ) == AudioStreamSeek.IGNORED &&
            audioStreamSeek(
                completed = true, wantPlaying = true, ended = true,
            ) == AudioStreamSeek.IGNORED
    }
    check("music row says SEEKING") {
        parcelMusicStatusLine(true, "https://example.invalid/s", "SEEKING") ==
            "SEEKING" &&
            parcelMusicStatusLine(true, "https://example.invalid/s", "PLAYING") ==
            "PLAYING" &&
            parcelMusicStatusLine(false, "https://example.invalid/s", "SEEKING") ==
            "MUSIC OFF"
    }
    val player = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/audio/" +
            "StreamPlayer.kt",
    ).readText()
    check("exactly one seek-complete listener, before prepare") {
        player.split("m.setOnSeekCompleteListener").size - 1 == 1 &&
            player.indexOf("m.setOnSeekCompleteListener") in
            0 until player.indexOf("m.prepareAsync()")
    }
    check("seek stands SEEKING, completion resumes") {
        player.contains(
            "audioStreamSeek(false, wantPlaying, ended, buffering)",
        ) && player.contains("seeking = true") &&
            player.contains("set(StreamStatus.SEEKING, null)") &&
            player.contains(
                "audioStreamSeek(true, wantPlaying, ended)",
            ) && player.contains("seeking = false")
    }
    check("completion resumes to buffering or playing") {
        val body = player.substringAfter(
            "m.setOnSeekCompleteListener",
        ).substringBefore("m.setOnInfoListener")
        body.contains(
            "if (buffering) StreamStatus.BUFFERING else StreamStatus.PLAYING",
        ) && !body.contains(".start()") &&
            !body.contains(".pause()")
    }
    // Step 472 moved this pin: the flip
    // is also gated on the want.
    check("buffering end cannot flip seeking to playing") {
        player.contains(
            "if (wantPlaying && prepared && !seeking && status == StreamStatus.BUFFERING)",
        )
    }
    check("apply cannot start against the seek") {
        player.contains(
            "!buffering && !seeking && " +
                "audioStreamMayStart(ended, wantPlaying)",
        ) && player.split(".start()").size - 1 == 1
    }
    check("unwanting a seeking stream pauses it") {
        player.contains(
            "status == StreamStatus.BUFFERING || " +
                "status == StreamStatus.SEEKING",
        )
    }
    check("end error and release clear the seek") {
        player.contains(
            "ended = true; buffering = false; seeking = false",
        ) && player.contains(
            "prepared = false; buffering = false; seeking = false",
        ) && player.contains(
            "url = null; ended = false; buffering = false; seeking = false",
        )
    }
    check("status enum carries SEEKING") {
        player.contains(
            "enum class StreamStatus " +
                "{ IDLE, PREPARING, PLAYING, BUFFERING, SEEKING, PAUSED, ENDED, ERROR }",
        )
    }
}
