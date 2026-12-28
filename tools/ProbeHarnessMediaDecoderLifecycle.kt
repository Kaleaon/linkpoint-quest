package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaDecoderLifecycle
import app.linkpoint.quest.session.mediaDecoderEffectivelyPaused
import app.linkpoint.quest.session.mediaDecoderGatePausedAfter
import app.linkpoint.quest.session.mediaDecoderLifecycle
import app.linkpoint.quest.session.mediaDecoderLifecycleApply
import java.io.File

/**
 * ProbeHarness section 970 (M6 step 916)
 * lives in its own file, like sections
 * 332-969. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 915 gated parcel
 * music/media on the activity
 * foreground; object-media decoders
 * (WebView/MediaPlayer behind
 * AndroidMediaDecoderSource) still
 * played through a pause. Fix: a
 * shell-owned lifecycle gate layered
 * over the commanded pause word.
 * Shell-owned, no SEAM, no wire. Docs:
 * docs/M6-MEDIA-DECODER-LIFECYCLE.md.
 */
internal fun mediaDecoderLifecycleChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val source = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/media/AndroidMediaDecoderSource.kt",
    )
    fun gate(
        foreground: Boolean,
        commandedPaused: Boolean = false,
        gatePaused: Boolean = false,
        ended: Boolean = false,
    ) = mediaDecoderLifecycle(
        foreground, commandedPaused, gatePaused, ended,
    )

    // --- 970. M6, media decoder lifecycle
    // gate, step 916
    // (docs/M6-MEDIA-DECODER-LIFECYCLE.md).
    check("decoder lifecycle: doc exists") {
        File(seed, "docs/M6-MEDIA-DECODER-LIFECYCLE.md")
            .exists()
    }
    check("decoder lifecycle: background pauses playing") {
        gate(foreground = false) ==
            MediaDecoderLifecycle.PAUSE
    }
    check("decoder lifecycle: background holds paused") {
        // Commanded-paused, already gated and
        // ended decoders are not the gate's
        // to pause.
        gate(false, commandedPaused = true) ==
            MediaDecoderLifecycle.HOLD &&
            gate(false, gatePaused = true) ==
            MediaDecoderLifecycle.HOLD &&
            gate(false, ended = true) ==
            MediaDecoderLifecycle.HOLD
    }
    check("decoder lifecycle: foreground resumes gated") {
        gate(true, gatePaused = true) ==
            MediaDecoderLifecycle.RESUME
    }
    check("decoder lifecycle: foreground never starts rest") {
        // Not gate-claimed, grid/wearer paused
        // under the gate, or ended: a return
        // starts none of them.
        gate(true) == MediaDecoderLifecycle.HOLD &&
            gate(
                true,
                commandedPaused = true,
                gatePaused = true,
            ) == MediaDecoderLifecycle.HOLD &&
            gate(true, gatePaused = true, ended = true) ==
            MediaDecoderLifecycle.HOLD
    }
    check("decoder lifecycle: gate claim transitions") {
        mediaDecoderGatePausedAfter(
            MediaDecoderLifecycle.PAUSE, false,
        ) &&
            !mediaDecoderGatePausedAfter(
                MediaDecoderLifecycle.RESUME, true,
            ) &&
            mediaDecoderGatePausedAfter(
                MediaDecoderLifecycle.HOLD, true,
            ) &&
            !mediaDecoderGatePausedAfter(
                MediaDecoderLifecycle.HOLD, false,
            )
    }
    check("decoder lifecycle: effectively paused table") {
        !mediaDecoderEffectivelyPaused(false, false) &&
            mediaDecoderEffectivelyPaused(true, false) &&
            mediaDecoderEffectivelyPaused(false, true) &&
            mediaDecoderEffectivelyPaused(true, true)
    }
    check("decoder lifecycle: cold start creates nothing") {
        !mediaDecoderLifecycleApply(false) &&
            mediaDecoderLifecycleApply(true) &&
            activity.contains(
                "mediaDecoderSource?.setForeground(false)",
            ) &&
            activity.contains(
                "mediaDecoderSource?.setForeground(true)",
            )
    }
    check("decoder lifecycle: source gate wired") {
        source.contains(
            "override fun setForeground(foreground: Boolean)",
        ) &&
            source.contains("decoder.gatePaused = !activityForeground") &&
            source.contains("if (!decoder.gatePaused)") &&
            source.contains("gatePause(decoder)") &&
            source.contains("gateResume(decoder)")
    }
    check("decoder lifecycle: commanded resume gated, seeded") {
        // A commanded Resume while
        // backgrounded claims the gate
        // instead of starting; a source
        // created while paused is seeded.
        source.contains(
            "if (!activityForeground) {\n" +
                "            decoder.gatePaused = true",
        ) &&
            activity.contains(
                "created.setForeground(activityForeground)",
            )
    }
    worldSoundLifecycleChecks(seed)
}
