package app.linkpoint.quest.tools

import app.linkpoint.quest.haptics.VibratorQFactorState
import app.linkpoint.quest.haptics.vibratorQFactorIsNoted
import app.linkpoint.quest.haptics.vibratorQFactorLoopLine
import app.linkpoint.quest.haptics.vibratorQFactorState
import app.linkpoint.quest.haptics.vibratorQFactorStatusWord
import java.io.File

/**
 * ProbeHarness section 1069 (M6 step 1015)
 * lives in its own file, like sections
 * 332-1068. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1014 named the
 * remaining Vibrator getters
 * next; getQFactor (since
 * API 34, above minSdk 29,
 * guarded read; NaN when the
 * platform does not know it)
 * was still unread; a refused
 * read, a missing service, a
 * platform below API 34, NaN,
 * a non-finite value, or zero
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
 * docs/M6-VIBRATOR-Q-FACTOR-STATE.md.
 */
internal fun vibratorQFactorStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/haptics/VibratorQFactorState.kt",
    )

    // --- 1069. M6, vibrator Q factor
    // state, step 1015
    // (docs/M6-VIBRATOR-Q-FACTOR-STATE.md).
    check("vibrator Q factor: doc exists") {
        File(
            seed,
            "docs/M6-VIBRATOR-Q-FACTOR-STATE.md",
        ).exists()
    }
    check("vibrator Q factor: reported") {
        vibratorQFactorState(12.5f) ==
            VibratorQFactorState.REPORTED
    }
    check("vibrator Q factor: named answers") {
        vibratorQFactorState(Float.NaN) ==
            VibratorQFactorState.UNKNOWN &&
            vibratorQFactorState(0f) ==
            VibratorQFactorState.UNKNOWN &&
            vibratorQFactorState(-3f) ==
            VibratorQFactorState.UNKNOWN &&
            vibratorQFactorState(
                Float.POSITIVE_INFINITY,
            ) == VibratorQFactorState.UNKNOWN
    }
    check("vibrator Q factor: unread unknown") {
        vibratorQFactorState(null) ==
            VibratorQFactorState.UNKNOWN &&
            vibratorQFactorState(null) !=
            VibratorQFactorState.REPORTED
    }
    check("vibrator Q factor: noted set") {
        VibratorQFactorState.entries.filter {
            vibratorQFactorIsNoted(it)
        } == emptyList<VibratorQFactorState>()
    }
    check("vibrator Q factor: flat word") {
        vibratorQFactorStatusWord(
            VibratorQFactorState.UNKNOWN,
        ) == "unknown" &&
            vibratorQFactorStatusWord(
                VibratorQFactorState.REPORTED,
            ) == "reported"
    }
    check("vibrator Q factor: loop line") {
        VibratorQFactorState.entries.all {
            vibratorQFactorLoopLine(it) == ""
        }
    }
    check("vibrator Q factor: initial read") {
        activity.contains(
            "VibratorQFactorState =\n" +
                "        VibratorQFactorState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyVibratorPrimitiveDurationRead()\n" +
                    "        // M6 step 1015",
            ).let { tail ->
                tail.indexOf(
                    "applyVibratorQFactorRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("vibrator Q factor: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyVibratorQFactorRead()",
        ) &&
            !activity.contains(
                "vibratorQFactorListener",
            )
    }
    check("vibrator Q factor: status lines") {
        activity.contains(
            "\"Vibrator Q factor: \" +",
        ) &&
            activity.contains(
                "vibratorQFactorStatusWord(",
            ) &&
            activity.contains(
                "vibratorQFactorLoopLine(",
            )
    }
    check("vibrator Q factor: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "getQFactor(",
            ) &&
            activity.contains(
                "SDK_INT >= 34",
            )
    }
    check("vibrator Q factor: own words") {
        VibratorQFactorState.entries
            .map { vibratorQFactorStatusWord(it) }
            .distinct().size ==
            VibratorQFactorState.entries.size
    }
    vibratorResonantFrequencyStateChecks(seed)
}
