package app.linkpoint.quest.accessibility

/**
 * M6 step 998 — the accessibility
 * focus color state contract,
 * pure decision half
 * (docs/M6-ACCESSIBILITY-FOCUS-COLOR-STATE.md).
 *
 * Step 997 continued the
 * AccessibilityManager surface
 * and named getAccessibilityFocusColor
 * next; the focus color was
 * still unread (grep confirmed,
 * case-insensitive — no hits).
 * Honest shape: the platform
 * reports the color it draws
 * around the accessibility
 * focus. The classifier takes
 * that answer whole — any
 * reported color value is
 * REPORTED, the value itself
 * never shown. A refused read,
 * missing service, or a platform
 * below API 31 is UNKNOWN
 * (null), never a color.
 * getAccessibilityFocusColor
 * dates to API 31
 * (api-versions.xml), above
 * minSdk 29, so the activity
 * read is guarded with
 * Build.VERSION.SDK_INT >= 31
 * and below that reads null.
 * No state speaks in-world:
 * a reported color is an
 * ordinary platform answer —
 * flat word only, like the
 * focus stroke word. The flat
 * status always names the
 * state beside the focus
 * stroke. The shell never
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

/** Focus color, as classified. */
enum class AccessibilityFocusColorState {
    /** No read, a refused read, or below API 31. */
    UNKNOWN,

    /** Platform reports a focus color value. */
    REPORTED,
}

/**
 * Classify one platform read.
 * Null (refused read, missing
 * service, below API 31) is
 * UNKNOWN, never a color; any
 * reported value is REPORTED.
 */
fun accessibilityFocusColorState(
    color: Int?,
): AccessibilityFocusColorState = when {
    color == null ->
        AccessibilityFocusColorState.UNKNOWN
    else ->
        AccessibilityFocusColorState.REPORTED
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun accessibilityFocusColorIsNoted(
    state: AccessibilityFocusColorState,
): Boolean = false

/** The flat status word, always shown. */
fun accessibilityFocusColorStatusWord(
    state: AccessibilityFocusColorState,
): String = when (state) {
    AccessibilityFocusColorState.UNKNOWN -> "unknown"
    AccessibilityFocusColorState.REPORTED -> "reported"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun accessibilityFocusColorLoopLine(
    state: AccessibilityFocusColorState,
): String = ""
