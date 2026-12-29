package app.linkpoint.quest.accessibility

/**
 * M6 step 994 — the accessibility
 * button supported state
 * contract, pure decision half
 * (docs/M6-ACCESSIBILITY-BUTTON-SUPPORTED-STATE.md).
 *
 * Step 993 continued the
 * AccessibilityManager surface
 * and named the remaining
 * getters; the accessibility
 * button was still unread
 * (grep confirmed,
 * case-insensitive — no hits).
 * Honest shape: the classifier
 * takes a Boolean — whether the
 * platform reports an
 * accessibility button
 * supported on this device.
 * A refused read is UNKNOWN
 * (null), never unsupported.
 * isAccessibilityButtonSupported
 * is static and dates to API 27
 * (api-versions.xml), below
 * minSdk 29, so no guard and
 * no service lookup. No state
 * speaks in-world: supported
 * and unsupported are both
 * ordinary platform answers —
 * flat word only, like the
 * touch exploration word.
 * The flat status always names
 * the state beside touch
 * exploration. The shell never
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

/** Accessibility button support, as classified. */
enum class AccessibilityButtonSupportedState {
    /** No read, or a refused read. */
    UNKNOWN,

    /** Platform reports the button supported. */
    SUPPORTED,

    /** Platform reports the button unsupported. */
    UNSUPPORTED,
}

/**
 * Classify one platform read.
 * Null (refused read) is
 * UNKNOWN, never unsupported;
 * true is SUPPORTED; false is
 * UNSUPPORTED.
 */
fun accessibilityButtonSupportedState(
    supported: Boolean?,
): AccessibilityButtonSupportedState = when (supported) {
    null -> AccessibilityButtonSupportedState.UNKNOWN
    true -> AccessibilityButtonSupportedState.SUPPORTED
    false -> AccessibilityButtonSupportedState.UNSUPPORTED
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun accessibilityButtonSupportedIsNoted(
    state: AccessibilityButtonSupportedState,
): Boolean = false

/** The flat status word, always shown. */
fun accessibilityButtonSupportedStatusWord(
    state: AccessibilityButtonSupportedState,
): String = when (state) {
    AccessibilityButtonSupportedState.UNKNOWN -> "unknown"
    AccessibilityButtonSupportedState.SUPPORTED -> "supported"
    AccessibilityButtonSupportedState.UNSUPPORTED -> "unsupported"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun accessibilityButtonSupportedLoopLine(
    state: AccessibilityButtonSupportedState,
): String = ""
