package app.linkpoint.quest.tools

import app.linkpoint.quest.haptics.VibratorPrimitiveSupportState
import app.linkpoint.quest.haptics.vibratorPrimitiveSupportIsNoted
import app.linkpoint.quest.haptics.vibratorPrimitiveSupportLoopLine
import app.linkpoint.quest.haptics.vibratorPrimitiveSupportState
import app.linkpoint.quest.haptics.vibratorPrimitiveSupportStatusWord
import java.io.File

/**
 * ProbeHarness section 1062 (M6 step 1008)
 * lives in its own file, like sections
 * 332-1061. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1007 named
 * Vibrator getters next;
 * areAllPrimitivesSupported
 * (since API 30, above minSdk
 * 29, so guarded; a plain
 * boolean, no platform UNKNOWN
 * code) was still unread; a
 * refused read, missing service
 * or below-API-30 device is
 * unknown, never unsupported;
 * no state speaks in-world;
 * nothing is ever vibrated.
 * Fix: read at create, re-read
 * on resume (no listener), flat
 * status always names it,
 * nothing gated, no permission
 * needed. Shell-owned, no SEAM,
 * no wire.
 * Docs: docs/M6-VIBRATOR-PRIMITIVE-SUPPORT-STATE.md.
 */
internal fun vibratorPrimitiveSupportStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/haptics/VibratorPrimitiveSupportState.kt",
    )

    // --- 1062. M6, vibrator primitive
    // support state, step 1008
    // (docs/M6-VIBRATOR-PRIMITIVE-SUPPORT-STATE.md).
    check("vibrator primitives: doc exists") {
        File(
            seed,
            "docs/M6-VIBRATOR-PRIMITIVE-SUPPORT-STATE.md",
        ).exists()
    }
    check("vibrator primitives: supported") {
        vibratorPrimitiveSupportState(true) ==
            VibratorPrimitiveSupportState.SUPPORTED
    }
    check("vibrator primitives: unsupported") {
        vibratorPrimitiveSupportState(false) ==
            VibratorPrimitiveSupportState.UNSUPPORTED
    }
    check("vibrator primitives: unread unknown") {
        vibratorPrimitiveSupportState(null) ==
            VibratorPrimitiveSupportState.UNKNOWN &&
            vibratorPrimitiveSupportState(null) !=
            VibratorPrimitiveSupportState.UNSUPPORTED
    }
    check("vibrator primitives: noted set") {
        VibratorPrimitiveSupportState.entries.filter {
            vibratorPrimitiveSupportIsNoted(it)
        } == emptyList<VibratorPrimitiveSupportState>()
    }
    check("vibrator primitives: flat word") {
        vibratorPrimitiveSupportStatusWord(
            VibratorPrimitiveSupportState.UNKNOWN,
        ) == "unknown" &&
            vibratorPrimitiveSupportStatusWord(
                VibratorPrimitiveSupportState.SUPPORTED,
            ) == "supported" &&
            vibratorPrimitiveSupportStatusWord(
                VibratorPrimitiveSupportState.UNSUPPORTED,
            ) == "unsupported"
    }
    check("vibrator primitives: loop line") {
        VibratorPrimitiveSupportState.entries.all {
            vibratorPrimitiveSupportLoopLine(it) == ""
        }
    }
    check("vibrator primitives: initial read") {
        activity.contains(
            "VibratorPrimitiveSupportState =\n" +
                "        VibratorPrimitiveSupportState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyVibratorEffectSupportRead()\n" +
                    "        // M6 step 1008",
            ).let { tail ->
                tail.indexOf(
                    "applyVibratorPrimitiveSupportRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("vibrator primitives: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyVibratorPrimitiveSupportRead()",
        ) &&
            !activity.contains(
                "vibratorPrimitiveSupportListener",
            )
    }
    check("vibrator primitives: status lines") {
        activity.contains(
            "\"Vibrator primitives: \" +",
        ) &&
            activity.contains(
                "vibratorPrimitiveSupportStatusWord(",
            ) &&
            activity.contains(
                "vibratorPrimitiveSupportLoopLine(",
            )
    }
    check("vibrator primitives: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "areAllPrimitivesSupported",
            ) &&
            activity.contains(
                "Build.VERSION.SDK_INT >= 30",
            ) &&
            activity.contains(
                "VibrationEffect.Composition.PRIMITIVE_CLICK",
            )
    }
    check("vibrator primitives: own words") {
        VibratorPrimitiveSupportState.entries
            .map { vibratorPrimitiveSupportStatusWord(it) }
            .distinct().size ==
            VibratorPrimitiveSupportState.entries.size
    }
    uiModeTypeStateChecks(seed)
}
