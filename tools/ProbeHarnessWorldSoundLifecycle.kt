package app.linkpoint.quest.tools

import app.linkpoint.quest.audio.SoundLifecycle
import app.linkpoint.quest.audio.soundFinishRemainingMs
import app.linkpoint.quest.audio.soundLifecycle
import app.linkpoint.quest.audio.soundLifecycleApply
import app.linkpoint.quest.audio.soundLifecycleGatePausedAfter
import app.linkpoint.quest.audio.soundStartAllowed
import java.io.File

/**
 * ProbeHarness section 971 (M6 step 917)
 * lives in its own file, like sections
 * 332-970. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 915/916 gated parcel
 * music/media and object-media decoders;
 * SoundPool previews/loops still sounded
 * through an activity pause. Fix: a
 * per-stream lifecycle gate in the
 * backend. Shell-owned, no SEAM, no
 * wire. Docs:
 * docs/M6-WORLD-SOUND-LIFECYCLE.md.
 */
internal fun worldSoundLifecycleChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val backend = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/audio/AndroidSoundBackend.kt",
    )
    fun gate(
        foreground: Boolean,
        streamStarted: Boolean = false,
        gatePaused: Boolean = false,
        waitingForSample: Boolean = false,
    ) = soundLifecycle(
        foreground, streamStarted, gatePaused,
        waitingForSample,
    )

    // --- 971. M6, world sound lifecycle
    // gate, step 917
    // (docs/M6-WORLD-SOUND-LIFECYCLE.md).
    check("sound lifecycle: doc exists") {
        File(seed, "docs/M6-WORLD-SOUND-LIFECYCLE.md")
            .exists()
    }
    check("sound lifecycle: background pauses sounding") {
        // Loops and one-shots alike: a
        // started stream pauses in place.
        gate(false, streamStarted = true) ==
            SoundLifecycle.PAUSE_STREAM
    }
    check("sound lifecycle: background defers waiting") {
        // No stream yet — the claim makes
        // the load completing (or a play
        // ordered) while paused defer.
        gate(false, waitingForSample = true) ==
            SoundLifecycle.DEFER_START &&
            !soundStartAllowed(false) &&
            soundStartAllowed(true)
    }
    check("sound lifecycle: background holds claimed/gone") {
        // Already claimed, or finished and
        // removed (neither stream nor
        // waiting): nothing to silence.
        gate(
            false, streamStarted = true,
            gatePaused = true,
        ) == SoundLifecycle.HOLD &&
            gate(false) == SoundLifecycle.HOLD
    }
    check("sound lifecycle: foreground resumes claimed") {
        gate(
            true, streamStarted = true,
            gatePaused = true,
        ) == SoundLifecycle.RESUME_STREAM &&
            gate(
                true, waitingForSample = true,
                gatePaused = true,
            ) == SoundLifecycle.START_DEFERRED
    }
    check("sound lifecycle: foreground never restarts rest") {
        // Unclaimed sounding/waiting and
        // finished channels: a return
        // starts none of them — a stop or
        // finish under the pause stands.
        gate(true, streamStarted = true) ==
            SoundLifecycle.HOLD &&
            gate(true, waitingForSample = true) ==
            SoundLifecycle.HOLD &&
            gate(true, gatePaused = true) ==
            SoundLifecycle.HOLD
    }
    check("sound lifecycle: gate claim transitions") {
        soundLifecycleGatePausedAfter(
            SoundLifecycle.PAUSE_STREAM, false,
        ) &&
            soundLifecycleGatePausedAfter(
                SoundLifecycle.DEFER_START, false,
            ) &&
            !soundLifecycleGatePausedAfter(
                SoundLifecycle.RESUME_STREAM, true,
            ) &&
            !soundLifecycleGatePausedAfter(
                SoundLifecycle.START_DEFERRED, true,
            ) &&
            soundLifecycleGatePausedAfter(
                SoundLifecycle.HOLD, true,
            ) &&
            !soundLifecycleGatePausedAfter(
                SoundLifecycle.HOLD, false,
            )
    }
    check("sound lifecycle: finish timer remaining") {
        // Suspended with its stream: time
        // left stands, never negative, so
        // a paused one-shot is not reported
        // finished under the gate.
        soundFinishRemainingMs(5_000L, 2_000L) ==
            3_000L &&
            soundFinishRemainingMs(5_000L, 5_000L) ==
            0L &&
            soundFinishRemainingMs(5_000L, 9_000L) ==
            0L &&
            backend.contains("pool.pause(c.stream)") &&
            backend.contains("pool.resume(c.stream)") &&
            !backend.contains("pool.autoPause")
    }
    check("sound lifecycle: backend gate wired") {
        backend.contains(
            "fun setForeground(foreground: Boolean)",
        ) &&
            backend.contains(
                "if (!soundStartAllowed(activityForeground))",
            ) &&
            backend.contains("channels[channel] === c")
    }
    check("sound lifecycle: cold start creates nothing") {
        !soundLifecycleApply(false) &&
            soundLifecycleApply(true) &&
            activity.contains(
                "soundBackend?.setForeground(false)",
            ) &&
            activity.contains(
                "soundBackend?.setForeground(true)",
            ) &&
            activity.contains(
                "created.setForeground(activityForeground)",
            )
    }
    audioFocusChecks(seed)
}
