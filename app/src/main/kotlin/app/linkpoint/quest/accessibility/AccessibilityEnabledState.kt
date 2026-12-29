package app.linkpoint.quest.accessibility

/**
 * M6 step 992 — the accessibility
 * enabled state contract, pure
 * decision half
 * (docs/M6-ACCESSIBILITY-ENABLED-STATE.md).
 *
 * Step 991 exhausted the
 * ConnectivityManager getters
 * (getConnectionOwnerUid passed
 * over); surveying a new surface,
 * AccessibilityManager was still
 * unread (grep confirmed,
 * case-insensitive — only the
 * media WebView's View-level
 * accessibility locks exist).
 * Honest shape: the classifier
 * takes a Boolean — whether the
 * platform reports accessibility
 * enabled, i.e. an accessibility
 * service is running for the
 * wearer. A refused read or a
 * missing service is UNKNOWN
 * (null), never disabled. The
 * class and isEnabled date to
 * API 4 (api-versions.xml),
 * below minSdk 29, so no guard.
 * No state speaks in-world:
 * enabled and disabled are both
 * ordinary wearer choices —
 * flat word only, like the
 * network type-valid word. The
 * flat status always names the
 * state beside network type
 * valid. The shell never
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

/** Accessibility enablement, as classified. */
enum class AccessibilityEnabledState {
    /** No read, or a refused read. */
    UNKNOWN,

    /** Platform reports accessibility enabled. */
    ENABLED,

    /** Platform reports accessibility disabled. */
    DISABLED,
}

/**
 * Classify one platform read.
 * Null (refused read) is
 * UNKNOWN, never disabled;
 * true is ENABLED; false is
 * DISABLED.
 */
fun accessibilityEnabledState(
    enabled: Boolean?,
): AccessibilityEnabledState = when (enabled) {
    null -> AccessibilityEnabledState.UNKNOWN
    true -> AccessibilityEnabledState.ENABLED
    false -> AccessibilityEnabledState.DISABLED
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun accessibilityEnabledIsNoted(
    state: AccessibilityEnabledState,
): Boolean = false

/** The flat status word, always shown. */
fun accessibilityEnabledStatusWord(
    state: AccessibilityEnabledState,
): String = when (state) {
    AccessibilityEnabledState.UNKNOWN -> "unknown"
    AccessibilityEnabledState.ENABLED -> "enabled"
    AccessibilityEnabledState.DISABLED -> "disabled"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun accessibilityEnabledLoopLine(
    state: AccessibilityEnabledState,
): String = ""
