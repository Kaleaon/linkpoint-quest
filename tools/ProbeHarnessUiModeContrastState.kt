package app.linkpoint.quest.tools

import app.linkpoint.quest.uimode.UiModeContrastState
import app.linkpoint.quest.uimode.uiModeContrastIsNoted
import app.linkpoint.quest.uimode.uiModeContrastLoopLine
import app.linkpoint.quest.uimode.uiModeContrastState
import app.linkpoint.quest.uimode.uiModeContrastStatusWord
import java.io.File

/**
 * ProbeHarness section 1065 (M6 step 1011)
 * lives in its own file, like sections
 * 332-1064. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1010 named
 * UiModeManager getContrast
 * next; it (since API 34, above
 * minSdk 29, guarded read) was
 * still unread; a non-finite
 * level, a refused read, a
 * missing service or a platform
 * below API 34 is unknown,
 * never default; no state
 * speaks in-world; contrast is
 * never set, raw level never
 * stored or shown. Fix: read
 * at create, re-read on resume
 * (no listener), flat status
 * always names it, nothing
 * gated, no permission needed.
 * Shell-owned, no SEAM, no
 * wire. Docs:
 * docs/M6-UI-MODE-CONTRAST-STATE.md.
 */
internal fun uiModeContrastStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/uimode/UiModeContrastState.kt",
    )

    // --- 1065. M6, UI mode contrast
    // state, step 1011
    // (docs/M6-UI-MODE-CONTRAST-STATE.md).
    check("ui mode contrast: doc exists") {
        File(
            seed,
            "docs/M6-UI-MODE-CONTRAST-STATE.md",
        ).exists()
    }
    check("ui mode contrast: default") {
        uiModeContrastState(0f) ==
            UiModeContrastState.DEFAULT
    }
    check("ui mode contrast: named levels") {
        uiModeContrastState(-0.5f) ==
            UiModeContrastState.LOW &&
            uiModeContrastState(0.5f) ==
            UiModeContrastState.HIGH
    }
    check("ui mode contrast: unread unknown") {
        uiModeContrastState(null) ==
            UiModeContrastState.UNKNOWN &&
            uiModeContrastState(Float.NaN) ==
            UiModeContrastState.UNKNOWN &&
            uiModeContrastState(
                Float.POSITIVE_INFINITY,
            ) == UiModeContrastState.UNKNOWN &&
            uiModeContrastState(null) !=
            UiModeContrastState.DEFAULT
    }
    check("ui mode contrast: noted set") {
        UiModeContrastState.entries.filter {
            uiModeContrastIsNoted(it)
        } == emptyList<UiModeContrastState>()
    }
    check("ui mode contrast: flat word") {
        uiModeContrastStatusWord(
            UiModeContrastState.UNKNOWN,
        ) == "unknown" &&
            uiModeContrastStatusWord(
                UiModeContrastState.DEFAULT,
            ) == "default" &&
            uiModeContrastStatusWord(
                UiModeContrastState.HIGH,
            ) == "high"
    }
    check("ui mode contrast: loop line") {
        UiModeContrastState.entries.all {
            uiModeContrastLoopLine(it) == ""
        }
    }
    check("ui mode contrast: initial read") {
        activity.contains(
            "UiModeContrastState =\n" +
                "        UiModeContrastState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyUiModeNightRead()\n" +
                    "        // M6 step 1011",
            ).let { tail ->
                tail.indexOf(
                    "applyUiModeContrastRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("ui mode contrast: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyUiModeContrastRead()",
        ) &&
            !activity.contains(
                "uiModeContrastListener",
            )
    }
    check("ui mode contrast: status lines") {
        activity.contains(
            "\"UI contrast: \" +",
        ) &&
            activity.contains(
                "uiModeContrastStatusWord(",
            ) &&
            activity.contains(
                "uiModeContrastLoopLine(",
            )
    }
    check("ui mode contrast: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "contrast",
            ) &&
            activity.contains(
                "SDK_INT >= 34",
            )
    }
    check("ui mode contrast: own words") {
        UiModeContrastState.entries
            .map { uiModeContrastStatusWord(it) }
            .distinct().size ==
            UiModeContrastState.entries.size
    }
    vibratorPrimitiveDetailStateChecks(seed)
}
