package app.linkpoint.quest.tools

import app.linkpoint.quest.accessibility.AccessibilityEnabledState
import app.linkpoint.quest.accessibility.accessibilityEnabledIsNoted
import app.linkpoint.quest.accessibility.accessibilityEnabledLoopLine
import app.linkpoint.quest.accessibility.accessibilityEnabledState
import app.linkpoint.quest.accessibility.accessibilityEnabledStatusWord
import java.io.File

/**
 * ProbeHarness section 1046 (M6 step 992)
 * lives in its own file, like sections
 * 332-1045. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 991 exhausted the
 * ConnectivityManager getters;
 * AccessibilityManager was still
 * unread on a new surface.
 * Honest shape: whether the
 * platform reports accessibility
 * enabled (class and isEnabled
 * since API 4, below minSdk 29);
 * a refused read is unknown,
 * never disabled; no state
 * speaks in-world. Fix: read
 * at create, re-read on resume
 * (no listener), flat status
 * always names it, nothing
 * gated, no permission needed.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-ACCESSIBILITY-ENABLED-STATE.md.
 */
internal fun accessibilityEnabledStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/accessibility/AccessibilityEnabledState.kt",
    )

    // --- 1046. M6, accessibility
    // enabled state, step 992
    // (docs/M6-ACCESSIBILITY-ENABLED-STATE.md).
    check("accessibility enabled: doc exists") {
        File(
            seed,
            "docs/M6-ACCESSIBILITY-ENABLED-STATE.md",
        ).exists()
    }
    check("accessibility enabled: enabled") {
        accessibilityEnabledState(true) ==
            AccessibilityEnabledState.ENABLED
    }
    check("accessibility enabled: disabled") {
        accessibilityEnabledState(false) ==
            AccessibilityEnabledState.DISABLED
    }
    check("accessibility enabled: unread unknown") {
        accessibilityEnabledState(null) ==
            AccessibilityEnabledState.UNKNOWN &&
            accessibilityEnabledState(null) !=
            AccessibilityEnabledState.DISABLED
    }
    check("accessibility enabled: noted set") {
        AccessibilityEnabledState.entries.filter {
            accessibilityEnabledIsNoted(it)
        } == emptyList<AccessibilityEnabledState>()
    }
    check("accessibility enabled: flat word") {
        accessibilityEnabledStatusWord(
            AccessibilityEnabledState.UNKNOWN,
        ) == "unknown" &&
            accessibilityEnabledStatusWord(
                AccessibilityEnabledState.ENABLED,
            ) == "enabled" &&
            accessibilityEnabledStatusWord(
                AccessibilityEnabledState.DISABLED,
            ) == "disabled"
    }
    check("accessibility enabled: loop line") {
        AccessibilityEnabledState.entries.all {
            accessibilityEnabledLoopLine(it) == ""
        }
    }
    check("accessibility enabled: initial read") {
        activity.contains(
            "AccessibilityEnabledState =\n" +
                "        AccessibilityEnabledState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkTypeValidRead()\n" +
                    "        // M6 step 992",
            ).let { tail ->
                tail.indexOf(
                    "applyAccessibilityEnabledRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("accessibility enabled: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyAccessibilityEnabledRead()",
        ) &&
            !activity.contains(
                "accessibilityEnabledListener",
            )
    }
    check("accessibility enabled: status lines") {
        activity.contains(
            "\"Accessibility: \" +",
        ) &&
            activity.contains(
                "accessibilityEnabledStatusWord(",
            ) &&
            activity.contains(
                "accessibilityEnabledLoopLine(",
            )
    }
    check("accessibility enabled: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "Context.ACCESSIBILITY_SERVICE",
            ) &&
            activity.contains(
                "AccessibilityManager)?.isEnabled",
            )
    }
    check("accessibility enabled: own words") {
        AccessibilityEnabledState.entries
            .map { accessibilityEnabledStatusWord(it) }
            .distinct().size ==
            AccessibilityEnabledState.entries.size
    }
    accessibilityTouchExplorationStateChecks(seed)
}
