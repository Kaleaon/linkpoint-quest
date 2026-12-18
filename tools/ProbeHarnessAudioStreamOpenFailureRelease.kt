package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.audioStreamOpenFailureReleases
import app.linkpoint.quest.xr.parcelMusicStatusLine
import java.io.File

/**
 * ProbeHarness section 530 (M6 step 476)
 * lives in its own file, like sections
 * 332-529. UNVERIFIED-ON-DEVICE.
 *
 * A parcel audio open that fails after
 * creating its MediaPlayer leaked it:
 * open()'s catch stood player null
 * without releasing the fresh player,
 * so setDataSource or prepareAsync
 * throwing left a native player
 * unreachable, and every failed address
 * and error retry leaked another. No
 * check claims a player ran. Docs:
 * docs/M6-AUDIO-STREAM-OPEN-FAILURE-RELEASE.md.
 */
internal fun audioStreamOpenFailureReleaseChecks(seed: File) {
    // --- 530. M6, audio stream open
    // failure release, step 476
    // (docs/M6-AUDIO-STREAM-OPEN-FAILURE-RELEASE.md).
    check("failed open releases a created player") {
        audioStreamOpenFailureReleases(created = true)
    }
    check("constructor failure created nothing to release") {
        !audioStreamOpenFailureReleases(created = false)
    }
    check("music row words unchanged") {
        parcelMusicStatusLine(true, "https://example.invalid/s", "PREPARING") ==
            "LOADING STREAM..." &&
            parcelMusicStatusLine(true, "https://example.invalid/s", "ERROR") ==
            "COULD NOT PLAY" &&
            parcelMusicStatusLine(true, "https://example.invalid/s", "ENDED") ==
            "ENDED"
    }
    val player = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/audio/" +
            "StreamPlayer.kt",
    ).readText()
    val open = player.substringAfter("private fun open(address: String)")
        .substringBefore("private fun callbackStands")
    val catch = open.substringAfter("} catch (e: Exception) {")
    check("created player remembered outside the try") {
        open.contains("var created: MediaPlayer? = null") &&
            open.contains("val m = MediaPlayer().also { created = it }")
    }
    check("release rule asked once, of the created player") {
        player.split("audioStreamOpenFailureReleases(created != null)")
            .size - 1 == 1
    }
    check("catch resets and releases the created player") {
        catch.contains(
            "created?.let { runCatching { it.reset() }; " +
                "runCatching { it.release() } }",
        )
    }
    check("catch stands the error listener's state") {
        catch.contains(
            "player = null; prepared = false; buffering = false; " +
                "seeking = false; errored = true",
        ) && catch.contains("StreamStatus.ERROR")
    }
    check("release precedes the error word") {
        catch.indexOf("it.release()") in 0 until
            catch.indexOf("StreamStatus.ERROR")
    }
    check("all five listeners still guard on identity") {
        player.split("callbackStands(m)").size - 1 == 5
    }
    check("replacement paths still release then reopen") {
        player.contains(
            "release(); this.url = address; open(address)",
        ) && player.contains("if (!url.isNullOrBlank()) open(url)")
    }
    check("apply and start gates unchanged") {
        player.contains(
            "if (!audioStreamMayApply(prepared, errored)) return",
        ) && player.split(".start()").size - 1 == 1
    }
    check("status enum unchanged by the release") {
        player.contains(
            "enum class StreamStatus " +
                "{ IDLE, PREPARING, PLAYING, BUFFERING, SEEKING, PAUSED, ENDED, ERROR }",
        )
    }
}
