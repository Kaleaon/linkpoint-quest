package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.audioStreamMayConfigure
import app.linkpoint.quest.xr.parcelMusicStatusLine
import java.io.File

/**
 * ProbeHarness section 531 (M6 step 477)
 * lives in its own file, like sections
 * 332-530. UNVERIFIED-ON-DEVICE.
 *
 * Step 470 gated apply() against a dead
 * player, but update()'s per-frame loop
 * and volume touch stood ungated: the
 * error listener retains the player for
 * the deliberate retry, so every frame
 * after an error configured a player in
 * MediaPlayer's Error state, where only
 * reset and release are valid. No check
 * claims a player ran. Docs:
 * docs/M6-AUDIO-STREAM-ERRORED-CONFIGURE.md.
 */
internal fun audioStreamErroredConfigureChecks(seed: File) {
    // --- 531. M6, audio stream errored
    // configure, step 477
    // (docs/M6-AUDIO-STREAM-ERRORED-CONFIGURE.md).
    check("unerrored stream may configure") {
        audioStreamMayConfigure(errored = false)
    }
    check("errored stream may not configure") {
        !audioStreamMayConfigure(errored = true)
    }
    check("music row words unchanged") {
        parcelMusicStatusLine(true, "https://example.invalid/s", "ERROR") ==
            "COULD NOT PLAY" &&
            parcelMusicStatusLine(true, "https://example.invalid/s", "PLAYING") ==
            "PLAYING" &&
            parcelMusicStatusLine(true, "https://example.invalid/s", "PREPARING") ==
            "LOADING STREAM..."
    }
    val player = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/audio/" +
            "StreamPlayer.kt",
    ).readText()
    val update = player.substringAfter("fun update(url: String?")
        .substringBefore("fun seekTo(ms: Int)")
    check("configure rule asked once, of the errored flag") {
        player.split("audioStreamMayConfigure(errored)")
            .size - 1 == 1
    }
    check("loop and volume stand inside the gate") {
        update.contains(
            "if (audioStreamMayConfigure(errored)) {\n" +
                "            player?.let { it.isLooping = loop; " +
                "it.setVolume(volume, volume) }",
        )
    }
    check("configure is the only loop/volume touch in update") {
        update.split("it.isLooping = loop").size - 1 == 1 &&
            update.split("it.setVolume(volume, volume)").size - 1 == 1
    }
    check("retry reopen precedes the configure gate") {
        update.indexOf("open(address)") in 0 until
            update.indexOf("audioStreamMayConfigure(errored)")
    }
    check("new address reopen precedes the configure gate") {
        update.indexOf("if (!url.isNullOrBlank()) open(url)") in 0 until
            update.indexOf("audioStreamMayConfigure(errored)")
    }
    check("error listener still retains the player for retry") {
        player.contains(
            "prepared = false; buffering = false; seeking = false; errored = true",
        )
    }
    check("apply gate unchanged") {
        player.contains(
            "if (!audioStreamMayApply(prepared, errored)) return",
        ) && player.split(".start()").size - 1 == 1
    }
    check("all five listeners still guard on identity") {
        player.split("callbackStands(m)").size - 1 == 5
    }
    check("open failure release unchanged") {
        player.contains("audioStreamOpenFailureReleases(created != null)")
    }
    check("status enum unchanged by the gate") {
        player.contains(
            "enum class StreamStatus " +
                "{ IDLE, PREPARING, PLAYING, BUFFERING, SEEKING, PAUSED, ENDED, ERROR }",
        )
    }
}
