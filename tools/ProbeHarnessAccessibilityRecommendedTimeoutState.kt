package app.linkpoint.quest.tools

import app.linkpoint.quest.accessibility.ACCESSIBILITY_RECOMMENDED_TIMEOUT_ORIGINAL_MILLIS
import app.linkpoint.quest.accessibility.AccessibilityRecommendedTimeoutState
import app.linkpoint.quest.accessibility.accessibilityRecommendedTimeoutIsNoted
import app.linkpoint.quest.accessibility.accessibilityRecommendedTimeoutLoopLine
import app.linkpoint.quest.accessibility.accessibilityRecommendedTimeoutState
import app.linkpoint.quest.accessibility.accessibilityRecommendedTimeoutStatusWord
import java.io.File

/**
 * ProbeHarness section 1049 (M6 step 995)
 * lives in its own file, like sections
 * 332-1048. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 992 opened the
 * AccessibilityManager surface;
 * the recommended timeout was
 * still unread. Honest shape:
 * whether the platform extends
 * the shell's nominal controls
 * timeout
 * (getRecommendedTimeoutMillis
 * since API 29, equal to
 * minSdk 29); a refused read
 * is unknown, never unchanged;
 * no state speaks in-world.
 * Fix: read at create, re-read
 * on resume (no listener), flat
 * status always names it,
 * nothing gated, no permission
 * needed. Shell-owned, no SEAM,
 * no wire.
 * Docs: docs/M6-ACCESSIBILITY-RECOMMENDED-TIMEOUT-STATE.md.
 */
internal fun accessibilityRecommendedTimeoutStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/accessibility/AccessibilityRecommendedTimeoutState.kt",
    )

    // --- 1049. M6, accessibility
    // recommended timeout state, step 995
    // (docs/M6-ACCESSIBILITY-RECOMMENDED-TIMEOUT-STATE.md).
    check("recommended timeout: doc exists") {
        File(
            seed,
            "docs/M6-ACCESSIBILITY-RECOMMENDED-TIMEOUT-STATE.md",
        ).exists()
    }
    check("recommended timeout: extended") {
        accessibilityRecommendedTimeoutState(
            ACCESSIBILITY_RECOMMENDED_TIMEOUT_ORIGINAL_MILLIS + 1,
        ) ==
            AccessibilityRecommendedTimeoutState.EXTENDED
    }
    check("recommended timeout: unchanged") {
        accessibilityRecommendedTimeoutState(
            ACCESSIBILITY_RECOMMENDED_TIMEOUT_ORIGINAL_MILLIS,
        ) ==
            AccessibilityRecommendedTimeoutState.UNCHANGED
    }
    check("recommended timeout: unread unknown") {
        accessibilityRecommendedTimeoutState(null) ==
            AccessibilityRecommendedTimeoutState.UNKNOWN &&
            accessibilityRecommendedTimeoutState(null) !=
            AccessibilityRecommendedTimeoutState.UNCHANGED &&
            accessibilityRecommendedTimeoutState(
                ACCESSIBILITY_RECOMMENDED_TIMEOUT_ORIGINAL_MILLIS - 1,
            ) ==
            AccessibilityRecommendedTimeoutState.UNKNOWN
    }
    check("recommended timeout: noted set") {
        AccessibilityRecommendedTimeoutState.entries.filter {
            accessibilityRecommendedTimeoutIsNoted(it)
        } == emptyList<AccessibilityRecommendedTimeoutState>()
    }
    check("recommended timeout: flat word") {
        accessibilityRecommendedTimeoutStatusWord(
            AccessibilityRecommendedTimeoutState.UNKNOWN,
        ) == "unknown" &&
            accessibilityRecommendedTimeoutStatusWord(
                AccessibilityRecommendedTimeoutState.UNCHANGED,
            ) == "unchanged" &&
            accessibilityRecommendedTimeoutStatusWord(
                AccessibilityRecommendedTimeoutState.EXTENDED,
            ) == "extended"
    }
    check("recommended timeout: loop line") {
        AccessibilityRecommendedTimeoutState.entries.all {
            accessibilityRecommendedTimeoutLoopLine(it) == ""
        }
    }
    check("recommended timeout: initial read") {
        activity.contains(
            "AccessibilityRecommendedTimeoutState =\n" +
                "        AccessibilityRecommendedTimeoutState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyAccessibilityButtonSupportedRead()\n" +
                    "        // M6 step 995",
            ).let { tail ->
                tail.indexOf(
                    "applyAccessibilityRecommendedTimeoutRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("recommended timeout: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyAccessibilityRecommendedTimeoutRead()",
        ) &&
            !activity.contains(
                "accessibilityRecommendedTimeoutListener",
            )
    }
    check("recommended timeout: status lines") {
        activity.contains(
            "\"Recommended timeout: \" +",
        ) &&
            activity.contains(
                "accessibilityRecommendedTimeoutStatusWord(",
            ) &&
            activity.contains(
                "accessibilityRecommendedTimeoutLoopLine(",
            )
    }
    check("recommended timeout: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "getRecommendedTimeoutMillis(",
            ) &&
            activity.contains(
                "AccessibilityManager.FLAG_CONTENT_CONTROLS",
            ) &&
            activity.contains(
                "ACCESSIBILITY_RECOMMENDED_TIMEOUT_ORIGINAL_MILLIS",
            )
    }
    check("recommended timeout: own words") {
        AccessibilityRecommendedTimeoutState.entries
            .map { accessibilityRecommendedTimeoutStatusWord(it) }
            .distinct().size ==
            AccessibilityRecommendedTimeoutState.entries.size
    }
    accessibilityAudioDescriptionRequestedStateChecks(seed)
}
