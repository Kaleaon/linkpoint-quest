package app.linkpoint.quest.tools

import app.linkpoint.quest.haptics.VibratorEffectSupportState
import app.linkpoint.quest.haptics.vibratorEffectSupportIsNoted
import app.linkpoint.quest.haptics.vibratorEffectSupportLoopLine
import app.linkpoint.quest.haptics.vibratorEffectSupportState
import app.linkpoint.quest.haptics.vibratorEffectSupportStatusWord
import java.io.File

/**
 * ProbeHarness section 1061 (M6 step 1007)
 * lives in its own file, like sections
 * 332-1060. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1006 named
 * Vibrator getters next;
 * areAllEffectsSupported (since
 * API 30, above minSdk 29, so
 * guarded) was still unread;
 * a refused read, missing
 * service, below-API-30 device
 * or the platform UNKNOWN code
 * is unknown, never
 * unsupported; no state speaks
 * in-world; nothing is ever
 * vibrated.
 * Fix: read at create, re-read
 * on resume (no listener), flat
 * status always names it,
 * nothing gated, no permission
 * needed. Shell-owned, no SEAM,
 * no wire.
 * Docs: docs/M6-VIBRATOR-EFFECT-SUPPORT-STATE.md.
 */
internal fun vibratorEffectSupportStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/haptics/VibratorEffectSupportState.kt",
    )

    // --- 1061. M6, vibrator effect
    // support state, step 1007
    // (docs/M6-VIBRATOR-EFFECT-SUPPORT-STATE.md).
    check("vibrator effects: doc exists") {
        File(
            seed,
            "docs/M6-VIBRATOR-EFFECT-SUPPORT-STATE.md",
        ).exists()
    }
    check("vibrator effects: supported") {
        vibratorEffectSupportState(1) ==
            VibratorEffectSupportState.SUPPORTED
    }
    check("vibrator effects: unsupported") {
        vibratorEffectSupportState(2) ==
            VibratorEffectSupportState.UNSUPPORTED
    }
    check("vibrator effects: unread unknown") {
        vibratorEffectSupportState(null) ==
            VibratorEffectSupportState.UNKNOWN &&
            vibratorEffectSupportState(0) ==
            VibratorEffectSupportState.UNKNOWN &&
            vibratorEffectSupportState(99) !=
            VibratorEffectSupportState.UNSUPPORTED
    }
    check("vibrator effects: noted set") {
        VibratorEffectSupportState.entries.filter {
            vibratorEffectSupportIsNoted(it)
        } == emptyList<VibratorEffectSupportState>()
    }
    check("vibrator effects: flat word") {
        vibratorEffectSupportStatusWord(
            VibratorEffectSupportState.UNKNOWN,
        ) == "unknown" &&
            vibratorEffectSupportStatusWord(
                VibratorEffectSupportState.SUPPORTED,
            ) == "supported" &&
            vibratorEffectSupportStatusWord(
                VibratorEffectSupportState.UNSUPPORTED,
            ) == "unsupported"
    }
    check("vibrator effects: loop line") {
        VibratorEffectSupportState.entries.all {
            vibratorEffectSupportLoopLine(it) == ""
        }
    }
    check("vibrator effects: initial read") {
        activity.contains(
            "VibratorEffectSupportState =\n" +
                "        VibratorEffectSupportState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyVibratorAmplitudeRead()\n" +
                    "        // M6 step 1007",
            ).let { tail ->
                tail.indexOf(
                    "applyVibratorEffectSupportRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("vibrator effects: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyVibratorEffectSupportRead()",
        ) &&
            !activity.contains(
                "vibratorEffectSupportListener",
            )
    }
    check("vibrator effects: status lines") {
        activity.contains(
            "\"Vibrator effects: \" +",
        ) &&
            activity.contains(
                "vibratorEffectSupportStatusWord(",
            ) &&
            activity.contains(
                "vibratorEffectSupportLoopLine(",
            )
    }
    check("vibrator effects: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "areAllEffectsSupported",
            ) &&
            activity.contains(
                "Build.VERSION.SDK_INT >= 30",
            ) &&
            activity.contains(
                "VibrationEffect.EFFECT_CLICK",
            )
    }
    check("vibrator effects: own words") {
        VibratorEffectSupportState.entries
            .map { vibratorEffectSupportStatusWord(it) }
            .distinct().size ==
            VibratorEffectSupportState.entries.size
    }
    vibratorPrimitiveSupportStateChecks(seed)
}
