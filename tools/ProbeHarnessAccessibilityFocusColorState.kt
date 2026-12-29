package app.linkpoint.quest.tools

import app.linkpoint.quest.accessibility.AccessibilityFocusColorState
import app.linkpoint.quest.accessibility.accessibilityFocusColorIsNoted
import app.linkpoint.quest.accessibility.accessibilityFocusColorLoopLine
import app.linkpoint.quest.accessibility.accessibilityFocusColorState
import app.linkpoint.quest.accessibility.accessibilityFocusColorStatusWord
import java.io.File

/**
 * ProbeHarness section 1052 (M6 step 998)
 * lives in its own file, like sections
 * 332-1051. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 992 opened the
 * AccessibilityManager surface;
 * the focus color width was
 * still unread. Honest shape:
 * the color the platform
 * draws around the
 * accessibility focus
 * (getAccessibilityFocusColor
 * since API 31, above minSdk
 * 29, so the read is guarded);
 * a refused read, a platform
 * below API 31, or a
 * unknown, never a color; no
 * state speaks in-world.
 * Fix: read at create, re-read
 * on resume (no listener), flat
 * status always names it,
 * nothing gated, no permission
 * needed. Shell-owned, no SEAM,
 * no wire.
 * Docs: docs/M6-ACCESSIBILITY-FOCUS-COLOR-STATE.md.
 */
internal fun accessibilityFocusColorStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/accessibility/AccessibilityFocusColorState.kt",
    )

    // --- 1052. M6, accessibility
    // focus color width state, step 998
    // (docs/M6-ACCESSIBILITY-FOCUS-COLOR-STATE.md).
    check("focus color: doc exists") {
        File(
            seed,
            "docs/M6-ACCESSIBILITY-FOCUS-COLOR-STATE.md",
        ).exists()
    }
    check("focus color: reported") {
        accessibilityFocusColorState(-16711936) ==
            AccessibilityFocusColorState.REPORTED
    }
    check("focus color: zero reported") {
        accessibilityFocusColorState(0) ==
            AccessibilityFocusColorState.REPORTED
    }
    check("focus color: unread unknown") {
        accessibilityFocusColorState(null) ==
            AccessibilityFocusColorState.UNKNOWN &&
            accessibilityFocusColorState(null) ==
            AccessibilityFocusColorState.UNKNOWN
    }
    check("focus color: noted set") {
        AccessibilityFocusColorState.entries.filter {
            accessibilityFocusColorIsNoted(it)
        } == emptyList<AccessibilityFocusColorState>()
    }
    check("focus color: flat word") {
        accessibilityFocusColorStatusWord(
            AccessibilityFocusColorState.UNKNOWN,
        ) == "unknown" &&
            accessibilityFocusColorStatusWord(
                AccessibilityFocusColorState.REPORTED,
            ) == "reported"
    }
    check("focus color: loop line") {
        AccessibilityFocusColorState.entries.all {
            accessibilityFocusColorLoopLine(it) == ""
        }
    }
    check("focus color: initial read") {
        activity.contains(
            "AccessibilityFocusColorState =\n" +
                "        AccessibilityFocusColorState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyAccessibilityFocusStrokeWidthRead()\n" +
                    "        // M6 step 998",
            ).let { tail ->
                tail.indexOf(
                    "applyAccessibilityFocusColorRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("focus color: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyAccessibilityFocusColorRead()",
        ) &&
            !activity.contains(
                "accessibilityFocusColorListener",
            )
    }
    check("focus color: status lines") {
        activity.contains(
            "\"Focus color: \" +",
        ) &&
            activity.contains(
                "accessibilityFocusColorStatusWord(",
            ) &&
            activity.contains(
                "accessibilityFocusColorLoopLine(",
            )
    }
    check("focus color: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "getAccessibilityFocusColor()",
            ) &&
            activity.contains(
                "Build.VERSION.SDK_INT >= 31",
            )
    }
    check("focus color: own words") {
        AccessibilityFocusColorState.entries
            .map { accessibilityFocusColorStatusWord(it) }
            .distinct().size ==
            AccessibilityFocusColorState.entries.size
    }
    accessibilityToolRequestStateChecks(seed)
}
