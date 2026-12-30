package app.linkpoint.quest.tools

import app.linkpoint.quest.haptics.VibratorPrimitiveDetailState
import app.linkpoint.quest.haptics.vibratorPrimitiveDetailIsNoted
import app.linkpoint.quest.haptics.vibratorPrimitiveDetailLoopLine
import app.linkpoint.quest.haptics.vibratorPrimitiveDetailState
import app.linkpoint.quest.haptics.vibratorPrimitiveDetailStatusWord
import java.io.File

/**
 * ProbeHarness section 1066 (M6 step 1012)
 * lives in its own file, like sections
 * 332-1065. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1011 named the
 * remaining Vibrator per-item
 * getters next;
 * arePrimitivesSupported (since
 * API 30, above minSdk 29,
 * guarded read) was still
 * unread; a refused read, a
 * missing service, a platform
 * below API 30, an empty answer
 * or a length-mismatched
 * partial array is unknown,
 * never none; no state speaks
 * in-world; nothing ever
 * vibrated, raw answers never
 * stored or shown. Fix: read
 * at create, re-read on resume
 * (no listener), flat status
 * always names it, nothing
 * gated, no permission needed.
 * Shell-owned, no SEAM, no
 * wire. Docs:
 * docs/M6-VIBRATOR-PRIMITIVE-DETAIL-STATE.md.
 */
internal fun vibratorPrimitiveDetailStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/haptics/VibratorPrimitiveDetailState.kt",
    )

    // --- 1066. M6, vibrator primitive
    // detail state, step 1012
    // (docs/M6-VIBRATOR-PRIMITIVE-DETAIL-STATE.md).
    check("vibrator primitive detail: doc exists") {
        File(
            seed,
            "docs/M6-VIBRATOR-PRIMITIVE-DETAIL-STATE.md",
        ).exists()
    }
    check("vibrator primitive detail: all") {
        vibratorPrimitiveDetailState(
            listOf(true, true, true, true, true),
        ) == VibratorPrimitiveDetailState.ALL
    }
    check("vibrator primitive detail: named answers") {
        vibratorPrimitiveDetailState(
            listOf(true, false, true, false, true),
        ) == VibratorPrimitiveDetailState.SOME &&
            vibratorPrimitiveDetailState(
                listOf(false, false, false, false, false),
            ) == VibratorPrimitiveDetailState.NONE
    }
    check("vibrator primitive detail: unread unknown") {
        vibratorPrimitiveDetailState(null) ==
            VibratorPrimitiveDetailState.UNKNOWN &&
            vibratorPrimitiveDetailState(emptyList()) ==
            VibratorPrimitiveDetailState.UNKNOWN &&
            vibratorPrimitiveDetailState(null) !=
            VibratorPrimitiveDetailState.NONE &&
            activity.contains("size == 5")
    }
    check("vibrator primitive detail: noted set") {
        VibratorPrimitiveDetailState.entries.filter {
            vibratorPrimitiveDetailIsNoted(it)
        } == emptyList<VibratorPrimitiveDetailState>()
    }
    check("vibrator primitive detail: flat word") {
        vibratorPrimitiveDetailStatusWord(
            VibratorPrimitiveDetailState.UNKNOWN,
        ) == "unknown" &&
            vibratorPrimitiveDetailStatusWord(
                VibratorPrimitiveDetailState.ALL,
            ) == "all" &&
            vibratorPrimitiveDetailStatusWord(
                VibratorPrimitiveDetailState.SOME,
            ) == "some"
    }
    check("vibrator primitive detail: loop line") {
        VibratorPrimitiveDetailState.entries.all {
            vibratorPrimitiveDetailLoopLine(it) == ""
        }
    }
    check("vibrator primitive detail: initial read") {
        activity.contains(
            "VibratorPrimitiveDetailState =\n" +
                "        VibratorPrimitiveDetailState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyUiModeContrastRead()\n" +
                    "        // M6 step 1012",
            ).let { tail ->
                tail.indexOf(
                    "applyVibratorPrimitiveDetailRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("vibrator primitive detail: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyVibratorPrimitiveDetailRead()",
        ) &&
            !activity.contains(
                "vibratorPrimitiveDetailListener",
            )
    }
    check("vibrator primitive detail: status lines") {
        activity.contains(
            "\"Vibrator primitive detail: \" +",
        ) &&
            activity.contains(
                "vibratorPrimitiveDetailStatusWord(",
            ) &&
            activity.contains(
                "vibratorPrimitiveDetailLoopLine(",
            )
    }
    check("vibrator primitive detail: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "arePrimitivesSupported(",
            ) &&
            activity.contains(
                "SDK_INT >= 30",
            )
    }
    check("vibrator primitive detail: own words") {
        VibratorPrimitiveDetailState.entries
            .map { vibratorPrimitiveDetailStatusWord(it) }
            .distinct().size ==
            VibratorPrimitiveDetailState.entries.size
    }
    vibratorEffectDetailStateChecks(seed)
}
