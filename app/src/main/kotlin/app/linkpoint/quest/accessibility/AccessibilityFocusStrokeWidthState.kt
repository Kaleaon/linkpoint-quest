package app.linkpoint.quest.accessibility

/**
 * M6 step 997 — the accessibility
 * focus stroke width state
 * contract, pure decision half
 * (docs/M6-ACCESSIBILITY-FOCUS-STROKE-WIDTH-STATE.md).
 *
 * Step 996 continued the
 * AccessibilityManager surface
 * and named the remaining
 * getters; the focus stroke
 * width was still unread (grep
 * confirmed, case-insensitive —
 * no hits). Honest shape: the
 * platform reports the width,
 * in pixels, of the stroke it
 * draws around the accessibility
 * focus. The classifier takes
 * that answer whole — a
 * positive width is REPORTED,
 * the figure itself never
 * shown. A refused read,
 * missing service, a platform
 * below API 31, or an
 * implausible non-positive
 * width is UNKNOWN (null),
 * never a width of zero.
 * getAccessibilityFocusStrokeWidth
 * dates to API 31
 * (api-versions.xml), above
 * minSdk 29, so the activity
 * read is guarded with
 * Build.VERSION.SDK_INT >= 31
 * and below that reads null.
 * No state speaks in-world:
 * a reported width is an
 * ordinary platform answer —
 * flat word only, like the
 * audio description word. The
 * flat status always names the
 * state beside the audio
 * description. The shell never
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

/** Focus stroke width, as classified. */
enum class AccessibilityFocusStrokeWidthState {
    /** No read, a refused read, or below API 31. */
    UNKNOWN,

    /** Platform reports a positive stroke width. */
    REPORTED,
}

/**
 * Classify one platform read.
 * Null (refused read, missing
 * service, below API 31) and
 * a non-positive width are
 * UNKNOWN, never zero; a
 * positive width is REPORTED.
 */
fun accessibilityFocusStrokeWidthState(
    widthPx: Int?,
): AccessibilityFocusStrokeWidthState = when {
    widthPx == null || widthPx <= 0 ->
        AccessibilityFocusStrokeWidthState.UNKNOWN
    else ->
        AccessibilityFocusStrokeWidthState.REPORTED
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun accessibilityFocusStrokeWidthIsNoted(
    state: AccessibilityFocusStrokeWidthState,
): Boolean = false

/** The flat status word, always shown. */
fun accessibilityFocusStrokeWidthStatusWord(
    state: AccessibilityFocusStrokeWidthState,
): String = when (state) {
    AccessibilityFocusStrokeWidthState.UNKNOWN -> "unknown"
    AccessibilityFocusStrokeWidthState.REPORTED -> "reported"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun accessibilityFocusStrokeWidthLoopLine(
    state: AccessibilityFocusStrokeWidthState,
): String = ""
