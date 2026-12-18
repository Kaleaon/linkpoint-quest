package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.AudioStreamSeekRequest
import app.linkpoint.quest.xr.audioStreamSeekRequest
import java.io.File

/**
 * ProbeHarness section 532 (M6 step 478)
 * lives in its own file, like sections
 * 332-531. UNVERIFIED-ON-DEVICE.
 *
 * seekTo() stood gated whole on
 * prepared, so a seek asked while the
 * stream still prepared — the normal
 * join-a-parcel-mid-media frame, where
 * update() has just opened the address
 * — was dropped, and the plan emits
 * each position once and advances its
 * seek clock regardless, so the media
 * played from the start out of step
 * with the parcel. No check claims a
 * player ran. Docs:
 * docs/M6-AUDIO-STREAM-SEEK-BEFORE-PREPARED.md.
 */
internal fun audioStreamSeekBeforePreparedChecks(seed: File) {
    // --- 532. M6, audio stream seek
    // before prepared, step 478
    // (docs/M6-AUDIO-STREAM-SEEK-BEFORE-PREPARED.md).
    check("prepared stream seeks now") {
        audioStreamSeekRequest(prepared = true, hasStream = true) ==
            AudioStreamSeekRequest.NOW
    }
    check("preparing stream holds the seek") {
        audioStreamSeekRequest(prepared = false, hasStream = true) ==
            AudioStreamSeekRequest.HELD
    }
    check("no stream standing drops the seek") {
        audioStreamSeekRequest(prepared = false, hasStream = false) ==
            AudioStreamSeekRequest.DROPPED
    }
    check("plan asks each position once while the stream stands") {
        // Step 479: the ask and the clock
        // both stand on the media stream
        // standing, so a silenced position
        // is re-asked when it stands again.
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/" +
                "VrParcelMusic.kt",
        ).readText()
        src.contains(
            "parcelMediaSeekDue(mediaStreamStands, " +
                "playback.timeSeconds, lastSeekSeconds, sameStream)",
        ) && src.contains(
            "val nextSeek = parcelMediaSeekClock(" +
                "mediaStreamStands, playback.timeSeconds)",
        )
    }
    val player = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/audio/" +
            "StreamPlayer.kt",
    ).readText()
    check("seek request rule asked once, of prepared and standing stream") {
        player.split(
            "audioStreamSeekRequest(prepared, player != null || errored)",
        ).size - 1 == 1
    }
    check("held seek stands latest-wins, clamped") {
        player.contains(
            "AudioStreamSeekRequest.HELD -> " +
                "pendingSeekMs = ms.coerceAtLeast(0)",
        )
    }
    check("prepared issues the held seek before apply") {
        val listener = player.substringAfter("m.setOnPreparedListener")
            .substringBefore("m.setOnCompletionListener")
        listener.indexOf("pendingSeekMs?.let") in 0 until
            listener.lastIndexOf("apply()") &&
            listener.contains("pendingSeekMs = null; seekNow(it)")
    }
    check("live seek clears any held seek and goes now") {
        player.contains(
            "AudioStreamSeekRequest.NOW -> " +
                "{ pendingSeekMs = null; seekNow(ms) }",
        )
    }
    check("release clears the held seek with the stream") {
        player.contains("errored = false; pendingSeekMs = null")
    }
    check("retry reopen restores the held seek") {
        player.contains(
            "release(); this.url = address; open(address); " +
                "pendingSeekMs = held",
        )
    }
    check("seek itself still issued once, clamped") {
        player.split("player?.seekTo(ms.coerceAtLeast(0))")
            .size - 1 == 1
    }
    check("all five listeners still guard on identity") {
        player.split("callbackStands(m)").size - 1 == 5
    }
    check("errored configure gate unchanged") {
        player.contains("if (audioStreamMayConfigure(errored)) {")
    }
}
