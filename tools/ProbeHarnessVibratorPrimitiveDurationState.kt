package app.linkpoint.quest.tools

import app.linkpoint.quest.haptics.VibratorPrimitiveDurationState
import app.linkpoint.quest.haptics.vibratorPrimitiveDurationIsNoted
import app.linkpoint.quest.haptics.vibratorPrimitiveDurationLoopLine
import app.linkpoint.quest.haptics.vibratorPrimitiveDurationState
import app.linkpoint.quest.haptics.vibratorPrimitiveDurationStatusWord
import java.io.File

/**
 * ProbeHarness section 1068 (M6 step 1014)
 * lives in its own file, like sections
 * 332-1067. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1013 named the
 * last Vibrator per-item
 * getter next;
 * getPrimitiveDurations (since
 * API 31, above minSdk 29,
 * guarded read; durations in
 * milliseconds, zero for an
 * unsupported primitive) was
 * still unread; a refused
 * read, a missing service, a
 * platform below API 31, an
 * empty answer, a
 * length-mismatched partial
 * array, or any negative
 * element is unknown, never
 * none; no state speaks
 * in-world; nothing ever
 * vibrated, raw durations
 * never stored or shown.
 * Fix: read at create, re-read
 * on resume (no listener),
 * flat status always names
 * it, nothing gated, no
 * permission needed.
 * Shell-owned, no SEAM, no
 * wire. Docs:
 * docs/M6-VIBRATOR-PRIMITIVE-DURATION-STATE.md.
 */
internal fun vibratorPrimitiveDurationStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/haptics/VibratorPrimitiveDurationState.kt",
    )

    // --- 1068. M6, vibrator primitive
    // duration state, step 1014
    // (docs/M6-VIBRATOR-PRIMITIVE-DURATION-STATE.md).
    check("vibrator primitive duration: doc exists") {
        File(
            seed,
            "docs/M6-VIBRATOR-PRIMITIVE-DURATION-STATE.md",
        ).exists()
    }
    check("vibrator primitive duration: all") {
        vibratorPrimitiveDurationState(
            listOf(10, 5, 20, 30, 15),
        ) == VibratorPrimitiveDurationState.ALL
    }
    check("vibrator primitive duration: named answers") {
        vibratorPrimitiveDurationState(
            listOf(10, 0, 20, 0, 15),
        ) == VibratorPrimitiveDurationState.SOME &&
            vibratorPrimitiveDurationState(
                listOf(0, 0, 0, 0, 0),
            ) == VibratorPrimitiveDurationState.NONE
    }
    check("vibrator primitive duration: unread unknown") {
        vibratorPrimitiveDurationState(null) ==
            VibratorPrimitiveDurationState.UNKNOWN &&
            vibratorPrimitiveDurationState(emptyList()) ==
            VibratorPrimitiveDurationState.UNKNOWN &&
            vibratorPrimitiveDurationState(
                listOf(10, -1, 20, 0, 15),
            ) == VibratorPrimitiveDurationState.UNKNOWN &&
            vibratorPrimitiveDurationState(null) !=
            VibratorPrimitiveDurationState.NONE &&
            activity.contains("size == 5")
    }
    check("vibrator primitive duration: noted set") {
        VibratorPrimitiveDurationState.entries.filter {
            vibratorPrimitiveDurationIsNoted(it)
        } == emptyList<VibratorPrimitiveDurationState>()
    }
    check("vibrator primitive duration: flat word") {
        vibratorPrimitiveDurationStatusWord(
            VibratorPrimitiveDurationState.UNKNOWN,
        ) == "unknown" &&
            vibratorPrimitiveDurationStatusWord(
                VibratorPrimitiveDurationState.ALL,
            ) == "all" &&
            vibratorPrimitiveDurationStatusWord(
                VibratorPrimitiveDurationState.SOME,
            ) == "some"
    }
    check("vibrator primitive duration: loop line") {
        VibratorPrimitiveDurationState.entries.all {
            vibratorPrimitiveDurationLoopLine(it) == ""
        }
    }
    check("vibrator primitive duration: initial read") {
        activity.contains(
            "VibratorPrimitiveDurationState =\n" +
                "        VibratorPrimitiveDurationState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyVibratorEffectDetailRead()\n" +
                    "        // M6 step 1014",
            ).let { tail ->
                tail.indexOf(
                    "applyVibratorPrimitiveDurationRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("vibrator primitive duration: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyVibratorPrimitiveDurationRead()",
        ) &&
            !activity.contains(
                "vibratorPrimitiveDurationListener",
            )
    }
    check("vibrator primitive duration: status lines") {
        activity.contains(
            "\"Vibrator primitive duration: \" +",
        ) &&
            activity.contains(
                "vibratorPrimitiveDurationStatusWord(",
            ) &&
            activity.contains(
                "vibratorPrimitiveDurationLoopLine(",
            )
    }
    check("vibrator primitive duration: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "getPrimitiveDurations(",
            ) &&
            activity.contains(
                "SDK_INT >= 31",
            )
    }
    check("vibrator primitive duration: own words") {
        VibratorPrimitiveDurationState.entries
            .map { vibratorPrimitiveDurationStatusWord(it) }
            .distinct().size ==
            VibratorPrimitiveDurationState.entries.size
    }
    vibratorQFactorStateChecks(seed)
}
