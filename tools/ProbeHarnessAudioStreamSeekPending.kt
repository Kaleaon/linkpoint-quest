package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.AudioStreamSeek
import app.linkpoint.quest.xr.audioStreamSeek
import app.linkpoint.quest.xr.parcelMusicStatusLine
import java.io.File

/**
 * ProbeHarness section 525 (M6 step 471)
 * lives in its own file, like sections
 * 332-524. UNVERIFIED-ON-DEVICE.
 *
 * A parcel audio seek issued while
 * paused stands pending: the plan seeks
 * the media whenever the simulator's
 * playback time moves, wanted or not,
 * yet the seek rule ignored an unwanted
 * seek, so play pressed before it
 * completed started against it and read
 * PLAYING through its silence — and
 * pausing mid-seek cleared the flag the
 * same way. No check claims a player
 * ran. Docs:
 * docs/M6-AUDIO-STREAM-SEEK-PENDING.md.
 */
internal fun audioStreamSeekPendingChecks(seed: File) {
    // --- 525. M6, audio stream seek
    // pending, step 471
    // (docs/M6-AUDIO-STREAM-SEEK-PENDING.md).
    check("paused seek stands pending") {
        audioStreamSeek(
            completed = false, wantPlaying = false, ended = false,
        ) == AudioStreamSeek.PENDING
    }
    check("wanted seek still stands seeking") {
        audioStreamSeek(
            completed = false, wantPlaying = true, ended = false,
        ) == AudioStreamSeek.SEEKS
    }
    check("pending completion while paused is quiet") {
        audioStreamSeek(
            completed = true, wantPlaying = false, ended = false,
        ) == AudioStreamSeek.IGNORED
    }
    check("pending completion while wanted resumes") {
        audioStreamSeek(
            completed = true, wantPlaying = true, ended = false,
        ) == AudioStreamSeek.RESUMES
    }
    check("ended seek never stands pending") {
        audioStreamSeek(
            completed = false, wantPlaying = false, ended = true,
        ) == AudioStreamSeek.IGNORED &&
            audioStreamSeek(
                completed = false, wantPlaying = true, ended = true,
            ) == AudioStreamSeek.IGNORED
    }
    check("music row says SEEKING, paused says PAUSED") {
        parcelMusicStatusLine(true, "https://example.invalid/s", "SEEKING") ==
            "SEEKING" &&
            parcelMusicStatusLine(true, "https://example.invalid/s", "PAUSED") ==
            "PAUSED"
    }
    val player = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/audio/" +
            "StreamPlayer.kt",
    ).readText()
    check("pending seek sets the flag without the word") {
        player.contains(
            "AudioStreamSeek.PENDING -> seeking = true",
        ) && player.split("set(StreamStatus.SEEKING, null)").size - 1 == 2
    }
    check("play during a pending seek reads SEEKING") {
        player.contains(
            "else if (wantPlaying && seeking && !buffering && " +
                "status != StreamStatus.SEEKING) " +
                "set(StreamStatus.SEEKING, null)",
        )
    }
    check("apply cannot start against a pending seek") {
        player.contains(
            "!buffering && !seeking && " +
                "audioStreamMayStart(ended, wantPlaying)",
        ) && player.split(".start()").size - 1 == 1
    }
    // Step 472 moved these pins: pausing
    // clears neither pending flag now.
    check("pausing never clears the pending seek") {
        !player.contains(
            "m.pause(); buffering = false; seeking = false",
        ) && player.contains(
            "m.pause(); set(StreamStatus.PAUSED, null)",
        )
    }
    check("unwanting stands PAUSED, seek still pending") {
        player.contains(
            "status == StreamStatus.BUFFERING || " +
                "status == StreamStatus.SEEKING)) { " +
                "set(StreamStatus.PAUSED, null) }",
        )
    }
    check("completion clears the pending flag") {
        val body = player.substringAfter(
            "m.setOnSeekCompleteListener",
        ).substringBefore("m.setOnInfoListener")
        body.contains("if (!callbackStands(m) || !seeking) return@setOnSeekCompleteListener") &&
            body.contains("seeking = false") &&
            body.contains("AudioStreamSeek.PENDING")
    }
    check("end error and release still clear the seek") {
        player.contains(
            "ended = true; buffering = false; seeking = false",
        ) && player.contains(
            "prepared = false; buffering = false; seeking = false",
        ) && player.contains(
            "url = null; ended = false; buffering = false; seeking = false",
        )
    }
}
