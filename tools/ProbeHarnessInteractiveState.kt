package app.linkpoint.quest.tools

import app.linkpoint.quest.power.InteractiveState
import app.linkpoint.quest.power.interactiveIsWarning
import app.linkpoint.quest.power.interactiveLoopLine
import app.linkpoint.quest.power.interactiveState
import app.linkpoint.quest.power.interactiveStatusWord
import java.io.File

/**
 * ProbeHarness section 988 (M6 step 934)
 * lives in its own file, like sections
 * 332-987. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-933 claimed
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction and app standby
 * bucket; whether the display is
 * interactive was still unclaimed
 * — nothing read isInteractive or
 * listened for ACTION_SCREEN_ON /
 * OFF, so a headset taken off or
 * blanked by the platform froze /
 * ghosted the session with no word
 * for the cause, distinct from
 * doze (the platform deferring
 * network access), power-save (a
 * battery policy) and the standby
 * bucket (this app's deferral
 * grade). Fix: isInteractive read
 * at create, re-read on every
 * SCREEN_ON / SCREEN_OFF
 * broadcast, flat status always
 * names it, in-world line speaks
 * only while off, unknown never
 * alarms and is not on, nothing
 * gated and no wake lock claimed.
 * Shell-owned, no SEAM, no wire,
 * no permission.
 * Docs: docs/M6-INTERACTIVE-STATE.md.
 */
internal fun interactiveStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val manifest = read(
        "app/src/main/AndroidManifest.xml",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/power/InteractiveState.kt",
    )

    // --- 988. M6, interactive state,
    // step 934
    // (docs/M6-INTERACTIVE-STATE.md).
    check("interactive state: doc exists") {
        File(
            seed,
            "docs/M6-INTERACTIVE-STATE.md",
        ).exists()
    }
    check("interactive state: reads classify") {
        interactiveState(true) ==
            InteractiveState.ON &&
            interactiveState(false) ==
            InteractiveState.OFF
    }
    check("interactive state: unread is unknown, not on") {
        interactiveState(null) ==
            InteractiveState.UNKNOWN &&
            interactiveState(null) !=
            InteractiveState.ON
    }
    check("interactive state: warning only off") {
        !interactiveIsWarning(
            InteractiveState.UNKNOWN,
        ) &&
            !interactiveIsWarning(
                InteractiveState.ON,
            ) &&
            interactiveIsWarning(
                InteractiveState.OFF,
            )
    }
    check("interactive state: flat word names state") {
        interactiveStatusWord(
            InteractiveState.UNKNOWN,
        ) == "unknown" &&
            interactiveStatusWord(
                InteractiveState.ON,
            ) == "on" &&
            interactiveStatusWord(
                InteractiveState.OFF,
            ) == "off"
    }
    check("interactive state: loop line speaks only off") {
        interactiveLoopLine(
            InteractiveState.UNKNOWN,
        ) == "" &&
            interactiveLoopLine(
                InteractiveState.ON,
            ) == "" &&
            interactiveLoopLine(
                InteractiveState.OFF,
            ) == " — SCREEN OFF"
    }
    check("interactive state: initial read at create") {
        // UNKNOWN until a read lands;
        // the register stands after
        // the standby read, before
        // first render.
        activity.contains(
            "private var interactiveStateValue: " +
                "InteractiveState =\n" +
                "        InteractiveState.UNKNOWN",
        ) &&
            activity.contains("isInteractive") &&
            activity.substringAfter(
                "applyAppStandbyBucketRead()\n" +
                    "        // M6 step 934",
            ).let { tail ->
                tail.indexOf(
                    "registerInteractiveReceiver()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("interactive state: broadcasts re-read") {
        activity.contains(
            "Intent.ACTION_SCREEN_ON",
        ) &&
            activity.contains(
                "Intent.ACTION_SCREEN_OFF",
            ) &&
            activity.contains(
                "unregisterInteractiveReceiver()",
            )
    }
    check("interactive state: status lines carry it") {
        activity.contains("\"Screen: \" +") &&
            activity.contains(
                "interactiveStatusWord(",
            ) &&
            activity.contains(
                "interactiveLoopLine(",
            )
    }
    check("interactive state: no permission, nothing gated") {
        !manifest.contains("WAKE_LOCK") &&
            !model.contains("import android") &&
            !activity.contains("WakeLock") &&
            !activity.contains(
                "FLAG_TURN_SCREEN_ON",
            )
    }
    check("interactive state: off is not doze") {
        // The display being off warns
        // on its own word even though
        // it is neither doze nor a
        // battery policy.
        interactiveState(false) !=
            InteractiveState.ON &&
            interactiveLoopLine(
                interactiveState(false),
            ) != ""
    }
    keyguardStateChecks(seed)
}
