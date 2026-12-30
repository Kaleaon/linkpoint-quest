package app.linkpoint.quest.tools

import app.linkpoint.quest.haptics.VibratorIdState
import app.linkpoint.quest.haptics.vibratorIdIsNoted
import app.linkpoint.quest.haptics.vibratorIdLoopLine
import app.linkpoint.quest.haptics.vibratorIdState
import app.linkpoint.quest.haptics.vibratorIdStatusWord
import java.io.File

/**
 * ProbeHarness section 1071 (M6 step 1017)
 * lives in its own file, like sections
 * 332-1070. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1016 named
 * Vibrator.getId next; getId
 * (since API 31, above
 * minSdk 29, guarded read)
 * was still unread; a refused
 * read, a missing service, a
 * platform below API 31, or a
 * negative id is unknown,
 * never reported; no state
 * speaks in-world; nothing
 * ever vibrated, the raw id
 * never stored or shown.
 * Fix: read at create,
 * re-read on resume (no
 * listener), flat status
 * always names it, nothing
 * gated, no permission
 * needed. Shell-owned, no
 * SEAM, no wire. Docs:
 * docs/M6-VIBRATOR-ID-STATE.md.
 */
internal fun vibratorIdStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/haptics/VibratorIdState.kt",
    )

    // --- 1071. M6, vibrator id
    // state, step 1017
    // (docs/M6-VIBRATOR-ID-STATE.md).
    check("vibrator id: doc exists") {
        File(
            seed,
            "docs/M6-VIBRATOR-ID-STATE.md",
        ).exists()
    }
    check("vibrator id: reported") {
        vibratorIdState(1) ==
            VibratorIdState.REPORTED
    }
    check("vibrator id: named answers") {
        vibratorIdState(0) ==
            VibratorIdState.REPORTED &&
            vibratorIdState(-1) ==
            VibratorIdState.UNKNOWN &&
            vibratorIdState(Int.MIN_VALUE) ==
            VibratorIdState.UNKNOWN
    }
    check("vibrator id: unread unknown") {
        vibratorIdState(null) ==
            VibratorIdState.UNKNOWN &&
            vibratorIdState(null) !=
            VibratorIdState.REPORTED
    }
    check("vibrator id: noted set") {
        VibratorIdState.entries.filter {
            vibratorIdIsNoted(it)
        } == emptyList<VibratorIdState>()
    }
    check("vibrator id: flat word") {
        vibratorIdStatusWord(
            VibratorIdState.UNKNOWN,
        ) == "unknown" &&
            vibratorIdStatusWord(
                VibratorIdState.REPORTED,
            ) == "reported"
    }
    check("vibrator id: loop line") {
        VibratorIdState.entries.all {
            vibratorIdLoopLine(it) == ""
        }
    }
    check("vibrator id: initial read") {
        activity.contains(
            "VibratorIdState =\n" +
                "        VibratorIdState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyVibratorResonantFrequencyRead()\n" +
                    "        // M6 step 1017",
            ).let { tail ->
                tail.indexOf(
                    "applyVibratorIdRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("vibrator id: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyVibratorIdRead()",
        ) &&
            !activity.contains(
                "vibratorIdListener",
            )
    }
    check("vibrator id: status lines") {
        activity.contains(
            "\"Vibrator id: \" +",
        ) &&
            activity.contains(
                "vibratorIdStatusWord(",
            ) &&
            activity.contains(
                "vibratorIdLoopLine(",
            )
    }
    check("vibrator id: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "?.getId()",
            ) &&
            activity.contains(
                "SDK_INT >= 31",
            )
    }
    check("vibrator id: own words") {
        VibratorIdState.entries
            .map { vibratorIdStatusWord(it) }
            .distinct().size ==
            VibratorIdState.entries.size
    }
    vibratorIdsStateChecks(seed)
}
