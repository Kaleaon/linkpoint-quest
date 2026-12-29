package app.linkpoint.quest.tools

import app.linkpoint.quest.haptics.VibratorAmplitudeState
import app.linkpoint.quest.haptics.vibratorAmplitudeIsNoted
import app.linkpoint.quest.haptics.vibratorAmplitudeLoopLine
import app.linkpoint.quest.haptics.vibratorAmplitudeState
import app.linkpoint.quest.haptics.vibratorAmplitudeStatusWord
import java.io.File

/**
 * ProbeHarness section 1060 (M6 step 1006)
 * lives in its own file, like sections
 * 332-1059. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1005 named
 * Vibrator getters next;
 * hasAmplitudeControl (since
 * API 26, below minSdk 29, so
 * unguarded) was still unread;
 * a refused read or a missing
 * service is unknown, never
 * unsupported; no state speaks
 * in-world; nothing is ever
 * vibrated.
 * Fix: read at create, re-read
 * on resume (no listener), flat
 * status always names it,
 * nothing gated, no permission
 * needed. Shell-owned, no SEAM,
 * no wire.
 * Docs: docs/M6-VIBRATOR-AMPLITUDE-STATE.md.
 */
internal fun vibratorAmplitudeStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/haptics/VibratorAmplitudeState.kt",
    )

    // --- 1060. M6, vibrator amplitude
    // state, step 1006
    // (docs/M6-VIBRATOR-AMPLITUDE-STATE.md).
    check("vibrator amplitude: doc exists") {
        File(
            seed,
            "docs/M6-VIBRATOR-AMPLITUDE-STATE.md",
        ).exists()
    }
    check("vibrator amplitude: supported") {
        vibratorAmplitudeState(true) ==
            VibratorAmplitudeState.SUPPORTED
    }
    check("vibrator amplitude: unsupported") {
        vibratorAmplitudeState(false) ==
            VibratorAmplitudeState.UNSUPPORTED
    }
    check("vibrator amplitude: unread unknown") {
        vibratorAmplitudeState(null) ==
            VibratorAmplitudeState.UNKNOWN &&
            vibratorAmplitudeState(null) !=
            VibratorAmplitudeState.UNSUPPORTED
    }
    check("vibrator amplitude: noted set") {
        VibratorAmplitudeState.entries.filter {
            vibratorAmplitudeIsNoted(it)
        } == emptyList<VibratorAmplitudeState>()
    }
    check("vibrator amplitude: flat word") {
        vibratorAmplitudeStatusWord(
            VibratorAmplitudeState.UNKNOWN,
        ) == "unknown" &&
            vibratorAmplitudeStatusWord(
                VibratorAmplitudeState.SUPPORTED,
            ) == "supported" &&
            vibratorAmplitudeStatusWord(
                VibratorAmplitudeState.UNSUPPORTED,
            ) == "unsupported"
    }
    check("vibrator amplitude: loop line") {
        VibratorAmplitudeState.entries.all {
            vibratorAmplitudeLoopLine(it) == ""
        }
    }
    check("vibrator amplitude: initial read") {
        activity.contains(
            "VibratorAmplitudeState =\n" +
                "        VibratorAmplitudeState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyVibratorPresenceRead()\n" +
                    "        // M6 step 1006",
            ).let { tail ->
                tail.indexOf(
                    "applyVibratorAmplitudeRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("vibrator amplitude: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyVibratorAmplitudeRead()",
        ) &&
            !activity.contains(
                "vibratorAmplitudeListener",
            )
    }
    check("vibrator amplitude: status lines") {
        activity.contains(
            "\"Vibrator amplitude: \" +",
        ) &&
            activity.contains(
                "vibratorAmplitudeStatusWord(",
            ) &&
            activity.contains(
                "vibratorAmplitudeLoopLine(",
            )
    }
    check("vibrator amplitude: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "hasAmplitudeControl",
            ) &&
            activity.contains(
                "Vibrator::class.java",
            )
    }
    check("vibrator amplitude: own words") {
        VibratorAmplitudeState.entries
            .map { vibratorAmplitudeStatusWord(it) }
            .distinct().size ==
            VibratorAmplitudeState.entries.size
    }
    vibratorEffectSupportStateChecks(seed)
}
