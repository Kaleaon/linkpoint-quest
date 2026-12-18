package app.linkpoint.quest.tools

import app.linkpoint.quest.session.mediaDecoderSeekFromEndedResumes
import app.linkpoint.quest.session.mediaSeekMs
import app.linkpoint.quest.session.parcelVideoSeekDue
import java.io.File

/**
 * ProbeHarness section 540 (M6 step 486)
 * lives in its own file, like sections
 * 332-539. UNVERIFIED-ON-DEVICE.
 *
 * A non-looping parcel video that
 * ended under a standing PLAYING
 * command, then took a TIME seek,
 * seeked a completed player that
 * seekTo does not start — and
 * seek-complete only reported the
 * position. The impl still stood
 * PLAYING on its last frame and
 * nothing re-applied play, so the
 * commanded position stood frozen.
 * No check claims a decoder ran.
 * Docs: docs/M6-PARCEL-VIDEO-SEEK-FROM-ENDED.md.
 */
internal fun parcelVideoSeekFromEndedChecks(seed: File) {
    // --- 540. M6, parcel video seek
    // from ended, step 486
    // (docs/M6-PARCEL-VIDEO-SEEK-FROM-ENDED.md).
    check("seek from ended, not paused: resumes") {
        mediaDecoderSeekFromEndedResumes(
            seekFromEnded = true, paused = false,
        )
    }
    check("ordinary seek never resumes: the player carries on") {
        !mediaDecoderSeekFromEndedResumes(
            seekFromEnded = false, paused = false,
        )
    }
    check("paused seek from ended stays paused for PLAY") {
        !mediaDecoderSeekFromEndedResumes(
            seekFromEnded = true, paused = true,
        )
    }
    check("paused ordinary seek resumes nothing either") {
        !mediaDecoderSeekFromEndedResumes(
            seekFromEnded = false, paused = true,
        )
    }
    check("TIME after the end is still due on the standing stream") {
        parcelVideoSeekDue(
            streamStands = true, 30f, 0f,
        ) && mediaSeekMs(30f) == 30000
    }
    check("STOP rewind to zero converts and stays due") {
        parcelVideoSeekDue(
            streamStands = true, 0f, 30f,
        ) && mediaSeekMs(0f) == 0
    }
    val source = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("completion stands ended every time, report stays once") {
        val body = source.substringAfter(
            "player.setOnCompletionListener",
        ).substringBefore("player.setDataSource")
        body.contains("decoder.ended = true") &&
            body.contains("decoder.seekFromEnded = false") &&
            body.contains("decoder.endedReported")
    }
    check("seek remembers it began ended before seekTo") {
        val body = source.substringAfter(
            "private fun seek(decoder: Standing",
        ).substringBefore("private fun setVolume")
        body.contains("if (decoder.ended) {") &&
            body.contains("decoder.seekFromEnded = true") &&
            body.contains("decoder.ended = false") &&
            body.indexOf("seekFromEnded = true") <
                body.indexOf("decoder.player.seekTo")
    }
    check("seek-complete resumes through the pure rule") {
        val body = source.substringAfter(
            "player.setOnSeekCompleteListener",
        ).substringBefore("player.setOnBufferingUpdateListener")
        body.contains("mediaDecoderSeekFromEndedResumes(") &&
            body.contains("decoder.seekFromEnded = false") &&
            body.contains("player.start()") &&
            body.contains("reportPosition(decoder)")
    }
    check("paused seek-complete drops the owed resume") {
        val body = source.substringAfter(
            "player.setOnSeekCompleteListener",
        ).substringBefore("player.setOnBufferingUpdateListener")
        body.contains("} else if (decoder.paused) {") &&
            body.contains("decoder.seekFromEnded = false")
    }
    check("pause drops the owed resume, resume clears ended") {
        val pauseBody = source.substringAfter(
            "private fun pause(decoder: Standing)",
        ).substringBefore("private fun resume")
        val resumeBody = source.substringAfter(
            "private fun resume(decoder: Standing)",
        ).substringBefore("private fun seek")
        pauseBody.contains("decoder.seekFromEnded = false") &&
            resumeBody.contains("decoder.ended = false") &&
            resumeBody.contains("decoder.seekFromEnded = false")
    }
    check("ended state is per-decoder and starts clear") {
        source.contains("var ended: Boolean = false") &&
            source.contains(
                "var seekFromEnded: Boolean = false",
            ) &&
            source.contains(
                "import app.linkpoint.quest.session." +
                    "mediaDecoderSeekFromEndedResumes",
            )
    }
    check("the rule is pure in the decoder platform file") {
        val rule = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/session/" +
                "MediaDecoderPlatform.kt",
        ).readText()
        rule.contains(
            "fun mediaDecoderSeekFromEndedResumes(",
        ) && rule.contains("seekFromEnded && !paused")
    }
}
