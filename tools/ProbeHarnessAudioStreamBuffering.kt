package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.AudioStreamBuffering
import app.linkpoint.quest.xr.audioStreamBuffering
import app.linkpoint.quest.xr.parcelMusicStatusLine
import java.io.File

/**
 * ProbeHarness section 521 (M6 step 467)
 * lives in its own file, like sections
 * 332-520. UNVERIFIED-ON-DEVICE.
 *
 * A parcel audio stream that stalls
 * buffering stands BUFFERING: the info
 * listener the player never had now
 * hears the stall and its end, the
 * per-frame apply cannot start against
 * the stall or flip the word back to
 * PLAYING, and the MUSIC row says
 * BUFFERING. No check claims a player
 * ran. Docs:
 * docs/M6-AUDIO-STREAM-BUFFERING.md.
 */
internal fun audioStreamBufferingChecks(seed: File) {
    // --- 521. M6, audio stream buffering,
    // step 467
    // (docs/M6-AUDIO-STREAM-BUFFERING.md).
    check("wanted stream stall stands") {
        audioStreamBuffering(
            started = true, wantPlaying = true, ended = false,
        ) == AudioStreamBuffering.STALLS
    }
    check("wanted stream stall end resumes") {
        audioStreamBuffering(
            started = false, wantPlaying = true, ended = false,
        ) == AudioStreamBuffering.RESUMES
    }
    // Step 472 moved this pin: an
    // unwanted stall stands pending and
    // its end clears the flag.
    check("unwanted stream stall stands pending") {
        audioStreamBuffering(
            started = true, wantPlaying = false, ended = false,
        ) == AudioStreamBuffering.PENDING &&
            audioStreamBuffering(
                started = false, wantPlaying = false, ended = false,
            ) == AudioStreamBuffering.RESUMES
    }
    check("ended stream stall ignored") {
        audioStreamBuffering(
            started = true, wantPlaying = true, ended = true,
        ) == AudioStreamBuffering.IGNORED &&
            audioStreamBuffering(
                started = false, wantPlaying = true, ended = true,
            ) == AudioStreamBuffering.IGNORED
    }
    check("music row says BUFFERING") {
        parcelMusicStatusLine(true, "https://example.invalid/s", "BUFFERING") ==
            "BUFFERING" &&
            parcelMusicStatusLine(true, "https://example.invalid/s", "PLAYING") ==
            "PLAYING" &&
            parcelMusicStatusLine(false, "https://example.invalid/s", "BUFFERING") ==
            "MUSIC OFF"
    }
    val player = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/audio/" +
            "StreamPlayer.kt",
    ).readText()
    check("exactly one info listener, before prepare") {
        player.split("m.setOnInfoListener").size - 1 == 1 &&
            player.indexOf("m.setOnInfoListener") in
            0 until player.indexOf("m.prepareAsync()")
    }
    check("only buffering codes are heard") {
        val body = player.substringAfter(
            "m.setOnInfoListener",
        ).substringBefore("m.setDataSource")
        body.contains("MEDIA_INFO_BUFFERING_START") &&
            body.contains("MEDIA_INFO_BUFFERING_END") &&
            body.contains("return@setOnInfoListener false")
    }
    check("stall stands BUFFERING, end resumes PLAYING") {
        val body = player.substringAfter(
            "m.setOnInfoListener",
        ).substringBefore("m.setDataSource")
        body.contains(
            "audioStreamBuffering(started, wantPlaying, ended, prepared, errored)",
        ) && body.contains("buffering = true") &&
            body.contains("set(StreamStatus.BUFFERING, null)") &&
            body.contains("buffering = false") &&
            body.contains("set(StreamStatus.PLAYING, null)")
    }
    check("info listener never starts or pauses") {
        val body = player.substringAfter(
            "m.setOnInfoListener",
        ).substringBefore("m.setDataSource")
        !body.contains(".start()") &&
            !body.contains(".pause()") &&
            !body.contains("seekTo")
    }
    check("apply cannot start against the stall") {
        player.contains(
            "!buffering && !seeking && audioStreamMayStart(ended, wantPlaying)",
        ) && player.split(".start()").size - 1 == 1
    }
    check("unwanting a stalled stream pauses it") {
        player.contains(
            "else if (!wantPlaying && " +
                "(status == StreamStatus.BUFFERING || status == StreamStatus.SEEKING))",
        )
    }
    check("end error and release clear the stall") {
        player.contains("ended = true; buffering = false; seeking = false") &&
            player.contains("prepared = false; buffering = false; seeking = false") &&
            player.contains("url = null; ended = false; buffering = false; seeking = false")
    }
    check("status enum carries BUFFERING") {
        player.contains(
            "enum class StreamStatus " +
                "{ IDLE, PREPARING, PLAYING, BUFFERING, SEEKING, PAUSED, ENDED, ERROR }",
        )
    }
}
