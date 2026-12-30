package app.linkpoint.quest.tools

import app.linkpoint.quest.haptics.VibratorResonantFrequencyState
import app.linkpoint.quest.haptics.vibratorResonantFrequencyIsNoted
import app.linkpoint.quest.haptics.vibratorResonantFrequencyLoopLine
import app.linkpoint.quest.haptics.vibratorResonantFrequencyState
import app.linkpoint.quest.haptics.vibratorResonantFrequencyStatusWord
import java.io.File

/**
 * ProbeHarness section 1070 (M6 step 1016)
 * lives in its own file, like sections
 * 332-1069. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1015 named the
 * remaining Vibrator getter
 * next; getResonantFrequency
 * (since API 34, above
 * minSdk 29, guarded read;
 * NaN when the platform does
 * not know it) was still
 * unread; a refused read, a
 * missing service, a platform
 * below API 34, NaN, a
 * non-finite value, or zero
 * / negative is unknown,
 * never reported; no state
 * speaks in-world; nothing
 * ever vibrated, the raw
 * value never stored or
 * shown. Fix: read at
 * create, re-read on resume
 * (no listener), flat status
 * always names it, nothing
 * gated, no permission
 * needed. Shell-owned, no
 * SEAM, no wire. Docs:
 * docs/M6-VIBRATOR-RESONANT-FREQUENCY-STATE.md.
 */
internal fun vibratorResonantFrequencyStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/haptics/VibratorResonantFrequencyState.kt",
    )

    // --- 1070. M6, vibrator resonant
    // frequency state, step 1016
    // (docs/M6-VIBRATOR-RESONANT-FREQUENCY-STATE.md).
    check("vibrator resonant frequency: doc exists") {
        File(
            seed,
            "docs/M6-VIBRATOR-RESONANT-FREQUENCY-STATE.md",
        ).exists()
    }
    check("vibrator resonant frequency: reported") {
        vibratorResonantFrequencyState(150f) ==
            VibratorResonantFrequencyState.REPORTED
    }
    check("vibrator resonant frequency: named answers") {
        vibratorResonantFrequencyState(Float.NaN) ==
            VibratorResonantFrequencyState.UNKNOWN &&
            vibratorResonantFrequencyState(0f) ==
            VibratorResonantFrequencyState.UNKNOWN &&
            vibratorResonantFrequencyState(-3f) ==
            VibratorResonantFrequencyState.UNKNOWN &&
            vibratorResonantFrequencyState(
                Float.POSITIVE_INFINITY,
            ) == VibratorResonantFrequencyState.UNKNOWN
    }
    check("vibrator resonant frequency: unread unknown") {
        vibratorResonantFrequencyState(null) ==
            VibratorResonantFrequencyState.UNKNOWN &&
            vibratorResonantFrequencyState(null) !=
            VibratorResonantFrequencyState.REPORTED
    }
    check("vibrator resonant frequency: noted set") {
        VibratorResonantFrequencyState.entries.filter {
            vibratorResonantFrequencyIsNoted(it)
        } == emptyList<VibratorResonantFrequencyState>()
    }
    check("vibrator resonant frequency: flat word") {
        vibratorResonantFrequencyStatusWord(
            VibratorResonantFrequencyState.UNKNOWN,
        ) == "unknown" &&
            vibratorResonantFrequencyStatusWord(
                VibratorResonantFrequencyState.REPORTED,
            ) == "reported"
    }
    check("vibrator resonant frequency: loop line") {
        VibratorResonantFrequencyState.entries.all {
            vibratorResonantFrequencyLoopLine(it) == ""
        }
    }
    check("vibrator resonant frequency: initial read") {
        activity.contains(
            "VibratorResonantFrequencyState =\n" +
                "        VibratorResonantFrequencyState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyVibratorQFactorRead()\n" +
                    "        // M6 step 1016",
            ).let { tail ->
                tail.indexOf(
                    "applyVibratorResonantFrequencyRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("vibrator resonant frequency: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyVibratorResonantFrequencyRead()",
        ) &&
            !activity.contains(
                "vibratorResonantFrequencyListener",
            )
    }
    check("vibrator resonant frequency: status lines") {
        activity.contains(
            "\"Vibrator resonant frequency: \" +",
        ) &&
            activity.contains(
                "vibratorResonantFrequencyStatusWord(",
            ) &&
            activity.contains(
                "vibratorResonantFrequencyLoopLine(",
            )
    }
    check("vibrator resonant frequency: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "getResonantFrequency(",
            ) &&
            activity.contains(
                "SDK_INT >= 34",
            )
    }
    check("vibrator resonant frequency: own words") {
        VibratorResonantFrequencyState.entries
            .map { vibratorResonantFrequencyStatusWord(it) }
            .distinct().size ==
            VibratorResonantFrequencyState.entries.size
    }
    vibratorIdStateChecks(seed)
}
