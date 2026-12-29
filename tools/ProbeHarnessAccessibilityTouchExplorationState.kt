package app.linkpoint.quest.tools

import app.linkpoint.quest.accessibility.AccessibilityTouchExplorationState
import app.linkpoint.quest.accessibility.accessibilityTouchExplorationIsNoted
import app.linkpoint.quest.accessibility.accessibilityTouchExplorationLoopLine
import app.linkpoint.quest.accessibility.accessibilityTouchExplorationState
import app.linkpoint.quest.accessibility.accessibilityTouchExplorationStatusWord
import java.io.File

/**
 * ProbeHarness section 1047 (M6 step 993)
 * lives in its own file, like sections
 * 332-1046. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 992 opened the
 * AccessibilityManager surface;
 * touch exploration was still
 * unread. Honest shape: whether
 * the platform reports touch
 * exploration enabled
 * (isTouchExplorationEnabled
 * since API 14, below minSdk
 * 29); a refused read is
 * unknown, never disabled; no
 * state speaks in-world. Fix:
 * read at create, re-read on
 * resume (no listener), flat
 * status always names it,
 * nothing gated, no permission
 * needed. Shell-owned, no SEAM,
 * no wire.
 * Docs: docs/M6-ACCESSIBILITY-TOUCH-EXPLORATION-STATE.md.
 */
internal fun accessibilityTouchExplorationStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/accessibility/AccessibilityTouchExplorationState.kt",
    )

    // --- 1047. M6, accessibility
    // touch exploration state, step 993
    // (docs/M6-ACCESSIBILITY-TOUCH-EXPLORATION-STATE.md).
    check("touch exploration: doc exists") {
        File(
            seed,
            "docs/M6-ACCESSIBILITY-TOUCH-EXPLORATION-STATE.md",
        ).exists()
    }
    check("touch exploration: enabled") {
        accessibilityTouchExplorationState(true) ==
            AccessibilityTouchExplorationState.ENABLED
    }
    check("touch exploration: disabled") {
        accessibilityTouchExplorationState(false) ==
            AccessibilityTouchExplorationState.DISABLED
    }
    check("touch exploration: unread unknown") {
        accessibilityTouchExplorationState(null) ==
            AccessibilityTouchExplorationState.UNKNOWN &&
            accessibilityTouchExplorationState(null) !=
            AccessibilityTouchExplorationState.DISABLED
    }
    check("touch exploration: noted set") {
        AccessibilityTouchExplorationState.entries.filter {
            accessibilityTouchExplorationIsNoted(it)
        } == emptyList<AccessibilityTouchExplorationState>()
    }
    check("touch exploration: flat word") {
        accessibilityTouchExplorationStatusWord(
            AccessibilityTouchExplorationState.UNKNOWN,
        ) == "unknown" &&
            accessibilityTouchExplorationStatusWord(
                AccessibilityTouchExplorationState.ENABLED,
            ) == "enabled" &&
            accessibilityTouchExplorationStatusWord(
                AccessibilityTouchExplorationState.DISABLED,
            ) == "disabled"
    }
    check("touch exploration: loop line") {
        AccessibilityTouchExplorationState.entries.all {
            accessibilityTouchExplorationLoopLine(it) == ""
        }
    }
    check("touch exploration: initial read") {
        activity.contains(
            "AccessibilityTouchExplorationState =\n" +
                "        AccessibilityTouchExplorationState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyAccessibilityEnabledRead()\n" +
                    "        // M6 step 993",
            ).let { tail ->
                tail.indexOf(
                    "applyAccessibilityTouchExplorationRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("touch exploration: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyAccessibilityTouchExplorationRead()",
        ) &&
            !activity.contains(
                "accessibilityTouchExplorationListener",
            )
    }
    check("touch exploration: status lines") {
        activity.contains(
            "\"Touch exploration: \" +",
        ) &&
            activity.contains(
                "accessibilityTouchExplorationStatusWord(",
            ) &&
            activity.contains(
                "accessibilityTouchExplorationLoopLine(",
            )
    }
    check("touch exploration: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "Context.ACCESSIBILITY_SERVICE",
            ) &&
            activity.contains(
                "AccessibilityManager)?.isTouchExplorationEnabled",
            )
    }
    check("touch exploration: own words") {
        AccessibilityTouchExplorationState.entries
            .map { accessibilityTouchExplorationStatusWord(it) }
            .distinct().size ==
            AccessibilityTouchExplorationState.entries.size
    }
    accessibilityButtonSupportedStateChecks(seed)
}
