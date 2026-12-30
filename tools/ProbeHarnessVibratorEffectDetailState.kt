package app.linkpoint.quest.tools

import app.linkpoint.quest.haptics.VibratorEffectDetailState
import app.linkpoint.quest.haptics.vibratorEffectDetailIsNoted
import app.linkpoint.quest.haptics.vibratorEffectDetailLoopLine
import app.linkpoint.quest.haptics.vibratorEffectDetailState
import app.linkpoint.quest.haptics.vibratorEffectDetailStatusWord
import java.io.File

/**
 * ProbeHarness section 1067 (M6 step 1013)
 * lives in its own file, like sections
 * 332-1066. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1012 named the
 * remaining Vibrator per-item
 * getters next;
 * areEffectsSupported (since
 * API 30, above minSdk 29,
 * guarded read; int codes
 * UNKNOWN 0 / YES 1 / NO 2)
 * was still unread; a refused
 * read, a missing service, a
 * platform below API 30, an
 * empty answer, a
 * length-mismatched partial
 * array, or any platform
 * UNKNOWN / unrecognised code
 * is unknown, never none; no
 * state speaks in-world;
 * nothing ever vibrated, raw
 * codes never stored or shown.
 * Fix: read at create, re-read
 * on resume (no listener),
 * flat status always names
 * it, nothing gated, no
 * permission needed.
 * Shell-owned, no SEAM, no
 * wire. Docs:
 * docs/M6-VIBRATOR-EFFECT-DETAIL-STATE.md.
 */
internal fun vibratorEffectDetailStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/haptics/VibratorEffectDetailState.kt",
    )

    // --- 1067. M6, vibrator effect
    // detail state, step 1013
    // (docs/M6-VIBRATOR-EFFECT-DETAIL-STATE.md).
    check("vibrator effect detail: doc exists") {
        File(
            seed,
            "docs/M6-VIBRATOR-EFFECT-DETAIL-STATE.md",
        ).exists()
    }
    check("vibrator effect detail: all") {
        vibratorEffectDetailState(
            listOf(1, 1, 1, 1),
        ) == VibratorEffectDetailState.ALL
    }
    check("vibrator effect detail: named answers") {
        vibratorEffectDetailState(
            listOf(1, 2, 1, 2),
        ) == VibratorEffectDetailState.SOME &&
            vibratorEffectDetailState(
                listOf(2, 2, 2, 2),
            ) == VibratorEffectDetailState.NONE
    }
    check("vibrator effect detail: unread unknown") {
        vibratorEffectDetailState(null) ==
            VibratorEffectDetailState.UNKNOWN &&
            vibratorEffectDetailState(emptyList()) ==
            VibratorEffectDetailState.UNKNOWN &&
            vibratorEffectDetailState(
                listOf(1, 0, 2, 1),
            ) == VibratorEffectDetailState.UNKNOWN &&
            vibratorEffectDetailState(
                listOf(1, 99, 2, 1),
            ) == VibratorEffectDetailState.UNKNOWN &&
            vibratorEffectDetailState(null) !=
            VibratorEffectDetailState.NONE &&
            activity.contains("size == 4")
    }
    check("vibrator effect detail: noted set") {
        VibratorEffectDetailState.entries.filter {
            vibratorEffectDetailIsNoted(it)
        } == emptyList<VibratorEffectDetailState>()
    }
    check("vibrator effect detail: flat word") {
        vibratorEffectDetailStatusWord(
            VibratorEffectDetailState.UNKNOWN,
        ) == "unknown" &&
            vibratorEffectDetailStatusWord(
                VibratorEffectDetailState.ALL,
            ) == "all" &&
            vibratorEffectDetailStatusWord(
                VibratorEffectDetailState.SOME,
            ) == "some"
    }
    check("vibrator effect detail: loop line") {
        VibratorEffectDetailState.entries.all {
            vibratorEffectDetailLoopLine(it) == ""
        }
    }
    check("vibrator effect detail: initial read") {
        activity.contains(
            "VibratorEffectDetailState =\n" +
                "        VibratorEffectDetailState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyVibratorPrimitiveDetailRead()\n" +
                    "        // M6 step 1013",
            ).let { tail ->
                tail.indexOf(
                    "applyVibratorEffectDetailRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("vibrator effect detail: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyVibratorEffectDetailRead()",
        ) &&
            !activity.contains(
                "vibratorEffectDetailListener",
            )
    }
    check("vibrator effect detail: status lines") {
        activity.contains(
            "\"Vibrator effect detail: \" +",
        ) &&
            activity.contains(
                "vibratorEffectDetailStatusWord(",
            ) &&
            activity.contains(
                "vibratorEffectDetailLoopLine(",
            )
    }
    check("vibrator effect detail: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "areEffectsSupported(",
            ) &&
            activity.contains(
                "SDK_INT >= 30",
            )
    }
    check("vibrator effect detail: own words") {
        VibratorEffectDetailState.entries
            .map { vibratorEffectDetailStatusWord(it) }
            .distinct().size ==
            VibratorEffectDetailState.entries.size
    }
    vibratorPrimitiveDurationStateChecks(seed)
}
