package app.linkpoint.quest.tools

import app.linkpoint.core.model.MediaPlayback
import app.linkpoint.core.model.MediaState
import app.linkpoint.core.model.ParcelMedia
import app.linkpoint.quest.xr.UserMediaControl
import app.linkpoint.quest.xr.VrAudioSettings
import app.linkpoint.quest.xr.audioStreamSeekFromEndedResumes
import app.linkpoint.quest.xr.parcelMusicPlan
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 539 (M6 step 485)
 * lives in its own file, like sections
 * 332-538. UNVERIFIED-ON-DEVICE.
 *
 * A non-looping parcel audio stream
 * that ended under a standing PLAYING
 * command, then took a TIME seek,
 * seeked a completed player that
 * seekTo does not start — and the
 * seek-complete listener flipped the
 * word to PLAYING over the silence.
 * The want never toggled and the plan
 * is not re-applied per frame, so
 * nothing ever started it. No check
 * claims a player ran. Docs:
 * docs/M6-AUDIO-STREAM-SEEK-FROM-ENDED.md.
 */
internal fun audioStreamSeekFromEndedChecks(seed: File) {
    // --- 539. M6, parcel audio seek
    // from ended, step 485
    // (docs/M6-AUDIO-STREAM-SEEK-FROM-ENDED.md).
    check("seek from ended, wanted, nothing standing: resumes") {
        audioStreamSeekFromEndedResumes(
            seekFromEnded = true, wantPlaying = true,
            buffering = false, seeking = false,
        )
    }
    check("ordinary seek never resumes: the player carries on") {
        !audioStreamSeekFromEndedResumes(
            seekFromEnded = false, wantPlaying = true,
            buffering = false, seeking = false,
        )
    }
    check("unwanted seek from ended stays paused for PLAY") {
        !audioStreamSeekFromEndedResumes(
            seekFromEnded = true, wantPlaying = false,
            buffering = false, seeking = false,
        )
    }
    check("a standing stall holds the resume for its end") {
        !audioStreamSeekFromEndedResumes(
            seekFromEnded = true, wantPlaying = true,
            buffering = true, seeking = false,
        )
    }
    check("a standing seek holds the resume for completion") {
        !audioStreamSeekFromEndedResumes(
            seekFromEnded = true, wantPlaying = true,
            buffering = false, seeking = true,
        )
    }
    val audio = ParcelMedia(
        "http://example.com/media.mp3", UUID(0L, 4850L), false,
        "audio/mpeg", "", 0, 0, false,
    )
    fun plan(playback: MediaPlayback, lastSeconds: Float) =
        parcelMusicPlan(
            true, VrAudioSettings.DEFAULT, null, audio, playback,
            UserMediaControl.FOLLOW, lastSeconds, audio.url,
            MediaState.PLAYING,
        )
    check("plan: TIME after the end seeks while play still stands") {
        val result = plan(
            MediaPlayback(MediaState.PLAYING, 30f, false), 0f,
        )
        result.plan.mediaSeekMs == 30000 && result.plan.media.play
    }
    check("plan: STOP rewind seeks with play not standing") {
        val result = plan(
            MediaPlayback(MediaState.STOPPED, 0f, false), 0f,
        )
        result.plan.mediaSeekMs == 0 && !result.plan.media.play
    }
    val player = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/audio/" +
            "StreamPlayer.kt",
    ).readText()
    check("seekNow remembers the seek began ended") {
        player.contains(
            "if (ended) { seekFromEnded = true; ended = false;",
        ) && player.contains("private var seekFromEnded = false")
    }
    check("seek-complete resumes through apply, never starts itself") {
        val body = player.substringAfter(
            "m.setOnSeekCompleteListener",
        ).substringBefore("m.setOnInfoListener")
        body.contains(
            "audioStreamSeekFromEndedResumes(",
        ) && body.contains("seekFromEnded = false; apply()") &&
            !body.contains(".start()") &&
            body.contains("if (!buffering) seekFromEnded = false")
    }
    check("stall-end resumes through apply, seek keeps the flag") {
        val body = player.substringAfter(
            "AudioStreamBuffering.RESUMES -> {",
        ).substringBefore("AudioStreamBuffering.IGNORED")
        body.contains(
            "audioStreamSeekFromEndedResumes(",
        ) && body.contains("seekFromEnded = false; apply()") &&
            body.contains("if (!seeking) seekFromEnded = false")
    }
    check("end, error and release clear the owed resume") {
        player.contains(
            "ended = true; buffering = false; seeking = false; " +
                "seekFromEnded = false",
        ) && player.contains(
            "errored = true; seekFromEnded = false",
        ) && player.contains(
            "pendingSeekMs = null; seekFromEnded = false",
        )
    }
    check("apply remains the only starter") {
        player.split(".start()").size - 1 == 1 &&
            player.contains(
                "import app.linkpoint.quest.xr." +
                    "audioStreamSeekFromEndedResumes",
            )
    }
    check("the rule is pure and shared in the parcel music file") {
        val rule = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/xr/" +
                "VrParcelMusic.kt",
        ).readText()
        rule.contains("fun audioStreamSeekFromEndedResumes(") &&
            rule.contains("seekFromEnded && wantPlaying")
    }
}
