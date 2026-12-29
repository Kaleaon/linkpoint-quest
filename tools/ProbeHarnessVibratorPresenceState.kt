package app.linkpoint.quest.tools

import app.linkpoint.quest.haptics.VibratorPresenceState
import app.linkpoint.quest.haptics.vibratorPresenceIsNoted
import app.linkpoint.quest.haptics.vibratorPresenceLoopLine
import app.linkpoint.quest.haptics.vibratorPresenceState
import app.linkpoint.quest.haptics.vibratorPresenceStatusWord
import java.io.File

/**
 * ProbeHarness section 1059 (M6 step 1005)
 * lives in its own file, like sections
 * 332-1058. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1004 named
 * Vibrator getters next;
 * hasVibrator (since API 11,
 * below minSdk 29, so unguarded)
 * was still unread; a refused
 * read or a missing service is
 * unknown, never absent; no
 * state speaks in-world; nothing
 * is ever vibrated.
 * Fix: read at create, re-read
 * on resume (no listener), flat
 * status always names it,
 * nothing gated, no permission
 * needed. Shell-owned, no SEAM,
 * no wire.
 * Docs: docs/M6-VIBRATOR-PRESENCE-STATE.md.
 */
internal fun vibratorPresenceStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/haptics/VibratorPresenceState.kt",
    )

    // --- 1059. M6, vibrator
    // state, step 1005
    // (docs/M6-VIBRATOR-PRESENCE-STATE.md).
    check("vibrator: doc exists") {
        File(
            seed,
            "docs/M6-VIBRATOR-PRESENCE-STATE.md",
        ).exists()
    }
    check("vibrator: present") {
        vibratorPresenceState(true) ==
            VibratorPresenceState.PRESENT
    }
    check("vibrator: absent") {
        vibratorPresenceState(false) ==
            VibratorPresenceState.ABSENT
    }
    check("vibrator: unread unknown") {
        vibratorPresenceState(null) ==
            VibratorPresenceState.UNKNOWN &&
            vibratorPresenceState(null) !=
            VibratorPresenceState.ABSENT
    }
    check("vibrator: noted set") {
        VibratorPresenceState.entries.filter {
            vibratorPresenceIsNoted(it)
        } == emptyList<VibratorPresenceState>()
    }
    check("vibrator: flat word") {
        vibratorPresenceStatusWord(
            VibratorPresenceState.UNKNOWN,
        ) == "unknown" &&
            vibratorPresenceStatusWord(
                VibratorPresenceState.PRESENT,
            ) == "present" &&
            vibratorPresenceStatusWord(
                VibratorPresenceState.ABSENT,
            ) == "absent"
    }
    check("vibrator: loop line") {
        VibratorPresenceState.entries.all {
            vibratorPresenceLoopLine(it) == ""
        }
    }
    check("vibrator: initial read") {
        activity.contains(
            "VibratorPresenceState =\n" +
                "        VibratorPresenceState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyLocationServicesRead()\n" +
                    "        // M6 step 1005",
            ).let { tail ->
                tail.indexOf(
                    "applyVibratorPresenceRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("vibrator: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyVibratorPresenceRead()",
        ) &&
            !activity.contains(
                "vibratorPresenceListener",
            )
    }
    check("vibrator: status lines") {
        activity.contains(
            "\"Vibrator: \" +",
        ) &&
            activity.contains(
                "vibratorPresenceStatusWord(",
            ) &&
            activity.contains(
                "vibratorPresenceLoopLine(",
            )
    }
    check("vibrator: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "hasVibrator",
            ) &&
            activity.contains(
                "Vibrator::class.java",
            )
    }
    check("vibrator: own words") {
        VibratorPresenceState.entries
            .map { vibratorPresenceStatusWord(it) }
            .distinct().size ==
            VibratorPresenceState.entries.size
    }
    vibratorAmplitudeStateChecks(seed)
}
