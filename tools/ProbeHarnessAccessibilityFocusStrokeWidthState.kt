package app.linkpoint.quest.tools

import app.linkpoint.quest.accessibility.AccessibilityFocusStrokeWidthState
import app.linkpoint.quest.accessibility.accessibilityFocusStrokeWidthIsNoted
import app.linkpoint.quest.accessibility.accessibilityFocusStrokeWidthLoopLine
import app.linkpoint.quest.accessibility.accessibilityFocusStrokeWidthState
import app.linkpoint.quest.accessibility.accessibilityFocusStrokeWidthStatusWord
import java.io.File

/**
 * ProbeHarness section 1051 (M6 step 997)
 * lives in its own file, like sections
 * 332-1050. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 992 opened the
 * AccessibilityManager surface;
 * the focus stroke width was
 * still unread. Honest shape:
 * the width of the stroke the
 * platform draws around the
 * accessibility focus
 * (getAccessibilityFocusStrokeWidth
 * since API 31, above minSdk
 * 29, so the read is guarded);
 * a refused read, a platform
 * below API 31, or a
 * non-positive width is
 * unknown, never zero; no
 * state speaks in-world.
 * Fix: read at create, re-read
 * on resume (no listener), flat
 * status always names it,
 * nothing gated, no permission
 * needed. Shell-owned, no SEAM,
 * no wire.
 * Docs: docs/M6-ACCESSIBILITY-FOCUS-STROKE-WIDTH-STATE.md.
 */
internal fun accessibilityFocusStrokeWidthStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/accessibility/AccessibilityFocusStrokeWidthState.kt",
    )

    // --- 1051. M6, accessibility
    // focus stroke width state, step 997
    // (docs/M6-ACCESSIBILITY-FOCUS-STROKE-WIDTH-STATE.md).
    check("focus stroke: doc exists") {
        File(
            seed,
            "docs/M6-ACCESSIBILITY-FOCUS-STROKE-WIDTH-STATE.md",
        ).exists()
    }
    check("focus stroke: reported") {
        accessibilityFocusStrokeWidthState(4) ==
            AccessibilityFocusStrokeWidthState.REPORTED
    }
    check("focus stroke: zero unknown") {
        accessibilityFocusStrokeWidthState(0) ==
            AccessibilityFocusStrokeWidthState.UNKNOWN
    }
    check("focus stroke: unread unknown") {
        accessibilityFocusStrokeWidthState(null) ==
            AccessibilityFocusStrokeWidthState.UNKNOWN &&
            accessibilityFocusStrokeWidthState(-1) ==
            AccessibilityFocusStrokeWidthState.UNKNOWN
    }
    check("focus stroke: noted set") {
        AccessibilityFocusStrokeWidthState.entries.filter {
            accessibilityFocusStrokeWidthIsNoted(it)
        } == emptyList<AccessibilityFocusStrokeWidthState>()
    }
    check("focus stroke: flat word") {
        accessibilityFocusStrokeWidthStatusWord(
            AccessibilityFocusStrokeWidthState.UNKNOWN,
        ) == "unknown" &&
            accessibilityFocusStrokeWidthStatusWord(
                AccessibilityFocusStrokeWidthState.REPORTED,
            ) == "reported"
    }
    check("focus stroke: loop line") {
        AccessibilityFocusStrokeWidthState.entries.all {
            accessibilityFocusStrokeWidthLoopLine(it) == ""
        }
    }
    check("focus stroke: initial read") {
        activity.contains(
            "AccessibilityFocusStrokeWidthState =\n" +
                "        AccessibilityFocusStrokeWidthState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyAccessibilityAudioDescriptionRequestedRead()\n" +
                    "        // M6 step 997",
            ).let { tail ->
                tail.indexOf(
                    "applyAccessibilityFocusStrokeWidthRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("focus stroke: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyAccessibilityFocusStrokeWidthRead()",
        ) &&
            !activity.contains(
                "accessibilityFocusStrokeWidthListener",
            )
    }
    check("focus stroke: status lines") {
        activity.contains(
            "\"Focus stroke: \" +",
        ) &&
            activity.contains(
                "accessibilityFocusStrokeWidthStatusWord(",
            ) &&
            activity.contains(
                "accessibilityFocusStrokeWidthLoopLine(",
            )
    }
    check("focus stroke: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "getAccessibilityFocusStrokeWidth()",
            ) &&
            activity.contains(
                "Build.VERSION.SDK_INT >= 31",
            )
    }
    check("focus stroke: own words") {
        AccessibilityFocusStrokeWidthState.entries
            .map { accessibilityFocusStrokeWidthStatusWord(it) }
            .distinct().size ==
            AccessibilityFocusStrokeWidthState.entries.size
    }
    accessibilityFocusColorStateChecks(seed)
}
