package app.linkpoint.quest.tools

import app.linkpoint.quest.accessibility.AccessibilityButtonSupportedState
import app.linkpoint.quest.accessibility.accessibilityButtonSupportedIsNoted
import app.linkpoint.quest.accessibility.accessibilityButtonSupportedLoopLine
import app.linkpoint.quest.accessibility.accessibilityButtonSupportedState
import app.linkpoint.quest.accessibility.accessibilityButtonSupportedStatusWord
import java.io.File

/**
 * ProbeHarness section 1048 (M6 step 994)
 * lives in its own file, like sections
 * 332-1047. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 992 opened the
 * AccessibilityManager surface;
 * the accessibility button was still
 * unread. Honest shape: whether
 * the platform reports an
 * accessibility button
 * supported
 * (isAccessibilityButtonSupported
 * static, since API 27, below
 * minSdk 29); a refused read
 * is unknown, never
 * unsupported; no
 * state speaks in-world. Fix:
 * read at create, re-read on
 * resume (no listener), flat
 * status always names it,
 * nothing gated, no permission
 * needed. Shell-owned, no SEAM,
 * no wire.
 * Docs: docs/M6-ACCESSIBILITY-BUTTON-SUPPORTED-STATE.md.
 */
internal fun accessibilityButtonSupportedStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/accessibility/AccessibilityButtonSupportedState.kt",
    )

    // --- 1048. M6, accessibility
    // button supported state, step 994
    // (docs/M6-ACCESSIBILITY-BUTTON-SUPPORTED-STATE.md).
    check("accessibility button: doc exists") {
        File(
            seed,
            "docs/M6-ACCESSIBILITY-BUTTON-SUPPORTED-STATE.md",
        ).exists()
    }
    check("accessibility button: supported") {
        accessibilityButtonSupportedState(true) ==
            AccessibilityButtonSupportedState.SUPPORTED
    }
    check("accessibility button: unsupported") {
        accessibilityButtonSupportedState(false) ==
            AccessibilityButtonSupportedState.UNSUPPORTED
    }
    check("accessibility button: unread unknown") {
        accessibilityButtonSupportedState(null) ==
            AccessibilityButtonSupportedState.UNKNOWN &&
            accessibilityButtonSupportedState(null) !=
            AccessibilityButtonSupportedState.UNSUPPORTED
    }
    check("accessibility button: noted set") {
        AccessibilityButtonSupportedState.entries.filter {
            accessibilityButtonSupportedIsNoted(it)
        } == emptyList<AccessibilityButtonSupportedState>()
    }
    check("accessibility button: flat word") {
        accessibilityButtonSupportedStatusWord(
            AccessibilityButtonSupportedState.UNKNOWN,
        ) == "unknown" &&
            accessibilityButtonSupportedStatusWord(
                AccessibilityButtonSupportedState.SUPPORTED,
            ) == "supported" &&
            accessibilityButtonSupportedStatusWord(
                AccessibilityButtonSupportedState.UNSUPPORTED,
            ) == "unsupported"
    }
    check("accessibility button: loop line") {
        AccessibilityButtonSupportedState.entries.all {
            accessibilityButtonSupportedLoopLine(it) == ""
        }
    }
    check("accessibility button: initial read") {
        activity.contains(
            "AccessibilityButtonSupportedState =\n" +
                "        AccessibilityButtonSupportedState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyAccessibilityTouchExplorationRead()\n" +
                    "        // M6 step 994",
            ).let { tail ->
                tail.indexOf(
                    "applyAccessibilityButtonSupportedRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("accessibility button: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyAccessibilityButtonSupportedRead()",
        ) &&
            !activity.contains(
                "accessibilityButtonSupportedListener",
            )
    }
    check("accessibility button: status lines") {
        activity.contains(
            "\"Accessibility button: \" +",
        ) &&
            activity.contains(
                "accessibilityButtonSupportedStatusWord(",
            ) &&
            activity.contains(
                "accessibilityButtonSupportedLoopLine(",
            )
    }
    check("accessibility button: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "AccessibilityManager.",
            ) &&
            activity.contains(
                "isAccessibilityButtonSupported()",
            )
    }
    check("accessibility button: own words") {
        AccessibilityButtonSupportedState.entries
            .map { accessibilityButtonSupportedStatusWord(it) }
            .distinct().size ==
            AccessibilityButtonSupportedState.entries.size
    }
    accessibilityRecommendedTimeoutStateChecks(seed)
}
