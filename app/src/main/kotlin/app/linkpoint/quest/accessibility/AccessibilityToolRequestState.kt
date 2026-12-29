package app.linkpoint.quest.accessibility

/**
 * M6 step 999 — the accessibility
 * tool request state contract,
 * pure decision half
 * (docs/M6-ACCESSIBILITY-TOOL-REQUEST-STATE.md).
 *
 * Step 998 continued the
 * AccessibilityManager surface
 * and named
 * isRequestFromAccessibilityTool
 * next; it was still unread
 * (grep confirmed,
 * case-insensitive — no hits).
 * Honest shape: the platform
 * reports whether the current
 * request originates from an
 * accessibility tool. The
 * classifier takes that answer
 * whole — true is FROM_TOOL,
 * false is NOT_FROM_TOOL. A
 * refused read, missing
 * service, or a platform below
 * API 34 is UNKNOWN (null),
 * never not-from-tool.
 * isRequestFromAccessibilityTool
 * dates to API 34
 * (api-versions.xml), above
 * minSdk 29, so the activity
 * read is guarded with
 * Build.VERSION.SDK_INT >= 34
 * and below that reads null.
 * No state speaks in-world:
 * either answer is an ordinary
 * platform answer — flat word
 * only, like the focus color
 * word. The flat status always
 * names the state beside the
 * focus color. The shell never
 * changes accessibility
 * behaviour and never refuses
 * a login over this word; which
 * services run is never read.
 * No listener: the read lands
 * at create and on resume.
 * Reading needs no permission;
 * the manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** Tool request origin, as classified. */
enum class AccessibilityToolRequestState {
    /** No read, a refused read, or below API 34. */
    UNKNOWN,

    /** Platform reports the request is from a tool. */
    FROM_TOOL,

    /** Platform reports it is not from a tool. */
    NOT_FROM_TOOL,
}

/**
 * Classify one platform read.
 * Null (refused read, missing
 * service, below API 34) is
 * UNKNOWN, never not-from-tool.
 */
fun accessibilityToolRequestState(
    fromTool: Boolean?,
): AccessibilityToolRequestState = when (fromTool) {
    null -> AccessibilityToolRequestState.UNKNOWN
    true -> AccessibilityToolRequestState.FROM_TOOL
    false -> AccessibilityToolRequestState.NOT_FROM_TOOL
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun accessibilityToolRequestIsNoted(
    state: AccessibilityToolRequestState,
): Boolean = false

/** The flat status word, always shown. */
fun accessibilityToolRequestStatusWord(
    state: AccessibilityToolRequestState,
): String = when (state) {
    AccessibilityToolRequestState.UNKNOWN -> "unknown"
    AccessibilityToolRequestState.FROM_TOOL -> "from tool"
    AccessibilityToolRequestState.NOT_FROM_TOOL -> "not from tool"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun accessibilityToolRequestLoopLine(
    state: AccessibilityToolRequestState,
): String = ""
