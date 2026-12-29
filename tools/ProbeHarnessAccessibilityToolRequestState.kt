package app.linkpoint.quest.tools

import app.linkpoint.quest.accessibility.AccessibilityToolRequestState
import app.linkpoint.quest.accessibility.accessibilityToolRequestIsNoted
import app.linkpoint.quest.accessibility.accessibilityToolRequestLoopLine
import app.linkpoint.quest.accessibility.accessibilityToolRequestState
import app.linkpoint.quest.accessibility.accessibilityToolRequestStatusWord
import java.io.File

/**
 * ProbeHarness section 1053 (M6 step 999)
 * lives in its own file, like sections
 * 332-1052. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 992 opened the
 * AccessibilityManager surface;
 * isRequestFromAccessibilityTool
 * (since API 34, above minSdk
 * 29, so the read is guarded)
 * was still unread; a refused
 * read, a platform below API
 * 34, or a missing service is
 * unknown, never not-from-tool;
 * no state speaks in-world.
 * Fix: read at create, re-read
 * on resume (no listener), flat
 * status always names it,
 * nothing gated, no permission
 * needed. Shell-owned, no SEAM,
 * no wire.
 * Docs: docs/M6-ACCESSIBILITY-TOOL-REQUEST-STATE.md.
 */
internal fun accessibilityToolRequestStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/accessibility/AccessibilityToolRequestState.kt",
    )

    // --- 1053. M6, accessibility
    // tool request state, step 999
    // (docs/M6-ACCESSIBILITY-TOOL-REQUEST-STATE.md).
    check("tool request: doc exists") {
        File(
            seed,
            "docs/M6-ACCESSIBILITY-TOOL-REQUEST-STATE.md",
        ).exists()
    }
    check("tool request: from tool") {
        accessibilityToolRequestState(true) ==
            AccessibilityToolRequestState.FROM_TOOL
    }
    check("tool request: not from tool") {
        accessibilityToolRequestState(false) ==
            AccessibilityToolRequestState.NOT_FROM_TOOL
    }
    check("tool request: unread unknown") {
        accessibilityToolRequestState(null) ==
            AccessibilityToolRequestState.UNKNOWN &&
            accessibilityToolRequestState(null) !=
            AccessibilityToolRequestState.NOT_FROM_TOOL
    }
    check("tool request: noted set") {
        AccessibilityToolRequestState.entries.filter {
            accessibilityToolRequestIsNoted(it)
        } == emptyList<AccessibilityToolRequestState>()
    }
    check("tool request: flat word") {
        accessibilityToolRequestStatusWord(
            AccessibilityToolRequestState.UNKNOWN,
        ) == "unknown" &&
            accessibilityToolRequestStatusWord(
                AccessibilityToolRequestState.FROM_TOOL,
            ) == "from tool" &&
            accessibilityToolRequestStatusWord(
                AccessibilityToolRequestState.NOT_FROM_TOOL,
            ) == "not from tool"
    }
    check("tool request: loop line") {
        AccessibilityToolRequestState.entries.all {
            accessibilityToolRequestLoopLine(it) == ""
        }
    }
    check("tool request: initial read") {
        activity.contains(
            "AccessibilityToolRequestState =\n" +
                "        AccessibilityToolRequestState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyAccessibilityFocusColorRead()\n" +
                    "        // M6 step 999",
            ).let { tail ->
                tail.indexOf(
                    "applyAccessibilityToolRequestRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("tool request: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyAccessibilityToolRequestRead()",
        ) &&
            !activity.contains(
                "accessibilityToolRequestListener",
            )
    }
    check("tool request: status lines") {
        activity.contains(
            "\"Accessibility tool request: \" +",
        ) &&
            activity.contains(
                "accessibilityToolRequestStatusWord(",
            ) &&
            activity.contains(
                "accessibilityToolRequestLoopLine(",
            )
    }
    check("tool request: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "isRequestFromAccessibilityTool()",
            ) &&
            activity.contains(
                "Build.VERSION.SDK_INT >= 34",
            )
    }
    check("tool request: own words") {
        AccessibilityToolRequestState.entries
            .map { accessibilityToolRequestStatusWord(it) }
            .distinct().size ==
            AccessibilityToolRequestState.entries.size
    }
    captioningEnabledStateChecks(seed)
}
