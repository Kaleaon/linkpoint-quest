package app.linkpoint.quest.tools

import app.linkpoint.quest.power.DoNotDisturbState
import app.linkpoint.quest.power.doNotDisturbIsWarning
import app.linkpoint.quest.power.doNotDisturbLoopLine
import app.linkpoint.quest.power.doNotDisturbState
import app.linkpoint.quest.power.doNotDisturbStatusWord
import java.io.File

/**
 * ProbeHarness section 990 (M6 step 936)
 * lives in its own file, like sections
 * 332-989. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-935 claimed
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction, app standby bucket,
 * interactive screen and keyguard;
 * whether do-not-disturb is
 * filtering interruptions was still
 * unclaimed — nothing read
 * currentInterruptionFilter or
 * listened for
 * ACTION_INTERRUPTION_FILTER_CHANGED,
 * so platform-silenced alerts had
 * no word for the cause, distinct
 * from volume (how loud) and the
 * lock (this filters while
 * unlocked). Fix:
 * currentInterruptionFilter read at
 * create, re-read on the
 * filter-changed broadcast and on
 * resume, flat status always names
 * it, in-world line speaks only
 * while filtering, unknown never
 * alarms and is not off, nothing
 * gated and no filter-setting /
 * policy-access ask. Shell-owned,
 * no SEAM, no wire, no permission.
 * Docs: docs/M6-DO-NOT-DISTURB-STATE.md.
 */
internal fun doNotDisturbStateChecks(seed: File) {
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
            "quest/power/DoNotDisturbState.kt",
    )

    // --- 990. M6, do-not-disturb state,
    // step 936
    // (docs/M6-DO-NOT-DISTURB-STATE.md).
    check("do not disturb state: doc exists") {
        File(
            seed,
            "docs/M6-DO-NOT-DISTURB-STATE.md",
        ).exists()
    }
    check("do not disturb state: reads classify") {
        doNotDisturbState(1) ==
            DoNotDisturbState.ALL &&
            doNotDisturbState(2) ==
            DoNotDisturbState.PRIORITY &&
            doNotDisturbState(3) ==
            DoNotDisturbState.NONE &&
            doNotDisturbState(4) ==
            DoNotDisturbState.ALARMS
    }
    check("do not disturb state: unread is unknown, not off") {
        doNotDisturbState(null) ==
            DoNotDisturbState.UNKNOWN &&
            doNotDisturbState(0) ==
            DoNotDisturbState.UNKNOWN &&
            doNotDisturbState(99) ==
            DoNotDisturbState.UNKNOWN &&
            doNotDisturbState(null) !=
            DoNotDisturbState.ALL
    }
    check("do not disturb state: warning only filtering") {
        !doNotDisturbIsWarning(
            DoNotDisturbState.UNKNOWN,
        ) &&
            !doNotDisturbIsWarning(
                DoNotDisturbState.ALL,
            ) &&
            doNotDisturbIsWarning(
                DoNotDisturbState.PRIORITY,
            ) &&
            doNotDisturbIsWarning(
                DoNotDisturbState.NONE,
            ) &&
            doNotDisturbIsWarning(
                DoNotDisturbState.ALARMS,
            )
    }
    check("do not disturb state: flat word names state") {
        doNotDisturbStatusWord(
            DoNotDisturbState.UNKNOWN,
        ) == "unknown" &&
            doNotDisturbStatusWord(
                DoNotDisturbState.ALL,
            ) == "off" &&
            doNotDisturbStatusWord(
                DoNotDisturbState.PRIORITY,
            ) == "priority" &&
            doNotDisturbStatusWord(
                DoNotDisturbState.NONE,
            ) == "on" &&
            doNotDisturbStatusWord(
                DoNotDisturbState.ALARMS,
            ) == "alarms only"
    }
    check("do not disturb state: loop line speaks only filtering") {
        doNotDisturbLoopLine(
            DoNotDisturbState.UNKNOWN,
        ) == "" &&
            doNotDisturbLoopLine(
                DoNotDisturbState.ALL,
            ) == "" &&
            doNotDisturbLoopLine(
                DoNotDisturbState.NONE,
            ) == " — DO NOT DISTURB" &&
            doNotDisturbLoopLine(
                DoNotDisturbState.PRIORITY,
            ) == " — DND PRIORITY" &&
            doNotDisturbLoopLine(
                DoNotDisturbState.ALARMS,
            ) == " — DND ALARMS ONLY"
    }
    check("do not disturb state: initial read at create") {
        // UNKNOWN until a read lands;
        // the register stands after
        // the keyguard register,
        // before first render.
        activity.contains(
            "private var doNotDisturbStateValue: " +
                "DoNotDisturbState =\n" +
                "        DoNotDisturbState.UNKNOWN",
        ) &&
            activity.contains(
                "currentInterruptionFilter",
            ) &&
            activity.substringAfter(
                "registerKeyguardReceiver()\n" +
                    "        // M6 step 936",
            ).let { tail ->
                tail.indexOf(
                    "registerDoNotDisturbReceiver()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("do not disturb state: broadcast and resume re-read") {
        activity.contains(
            "ACTION_INTERRUPTION_FILTER_CHANGED",
        ) &&
            activity.contains(
                "unregisterDoNotDisturbReceiver()",
            ) &&
            activity.substringAfter(
                "override fun onResume()",
            ).contains("applyDoNotDisturbRead()")
    }
    check("do not disturb state: status lines carry it") {
        activity.contains("\"DND: \" +") &&
            activity.contains(
                "doNotDisturbStatusWord(",
            ) &&
            activity.contains(
                "doNotDisturbLoopLine(",
            )
    }
    check("do not disturb state: no permission, nothing gated") {
        !manifest.contains(
            "ACCESS_NOTIFICATION_POLICY",
        ) &&
            !model.contains("import android") &&
            !activity.contains(
                "setInterruptionFilter",
            ) &&
            !activity.contains(
                "isNotificationPolicyAccessGranted",
            )
    }
    check("do not disturb state: filtering is not volume") {
        // A filtering state warns on
        // its own word even though the
        // volume may be up.
        doNotDisturbState(3) !=
            DoNotDisturbState.ALL &&
            doNotDisturbLoopLine(
                doNotDisturbState(3),
            ) != ""
    }
    check("do not disturb state: each filter own word") {
        doNotDisturbLoopLine(
            DoNotDisturbState.NONE,
        ) != doNotDisturbLoopLine(
            DoNotDisturbState.PRIORITY,
        ) &&
            doNotDisturbLoopLine(
                DoNotDisturbState.PRIORITY,
            ) != doNotDisturbLoopLine(
                DoNotDisturbState.ALARMS,
            )
    }
    ringerModeStateChecks(seed)
}
