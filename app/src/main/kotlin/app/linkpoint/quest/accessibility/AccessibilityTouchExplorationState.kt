package app.linkpoint.quest.accessibility

/**
 * M6 step 993 — the accessibility
 * touch exploration state
 * contract, pure decision half
 * (docs/M6-ACCESSIBILITY-TOUCH-EXPLORATION-STATE.md).
 *
 * Step 992 opened the
 * AccessibilityManager surface
 * with isEnabled and named the
 * remaining getters; touch
 * exploration was still unread
 * (grep confirmed,
 * case-insensitive — no hits).
 * Honest shape: the classifier
 * takes a Boolean — whether the
 * platform reports touch
 * exploration enabled, i.e. the
 * wearer explores by touch with
 * spoken feedback. A refused
 * read or a missing service is
 * UNKNOWN (null), never
 * disabled. isTouchExplorationEnabled
 * dates to API 14
 * (api-versions.xml), below
 * minSdk 29, so no guard. No
 * state speaks in-world:
 * enabled and disabled are both
 * ordinary wearer choices —
 * flat word only, like the
 * accessibility enabled word.
 * The flat status always names
 * the state beside accessibility
 * enabled. The shell never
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

/** Touch exploration enablement, as classified. */
enum class AccessibilityTouchExplorationState {
    /** No read, or a refused read. */
    UNKNOWN,

    /** Platform reports touch exploration enabled. */
    ENABLED,

    /** Platform reports touch exploration disabled. */
    DISABLED,
}

/**
 * Classify one platform read.
 * Null (refused read) is
 * UNKNOWN, never disabled;
 * true is ENABLED; false is
 * DISABLED.
 */
fun accessibilityTouchExplorationState(
    enabled: Boolean?,
): AccessibilityTouchExplorationState = when (enabled) {
    null -> AccessibilityTouchExplorationState.UNKNOWN
    true -> AccessibilityTouchExplorationState.ENABLED
    false -> AccessibilityTouchExplorationState.DISABLED
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun accessibilityTouchExplorationIsNoted(
    state: AccessibilityTouchExplorationState,
): Boolean = false

/** The flat status word, always shown. */
fun accessibilityTouchExplorationStatusWord(
    state: AccessibilityTouchExplorationState,
): String = when (state) {
    AccessibilityTouchExplorationState.UNKNOWN -> "unknown"
    AccessibilityTouchExplorationState.ENABLED -> "enabled"
    AccessibilityTouchExplorationState.DISABLED -> "disabled"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun accessibilityTouchExplorationLoopLine(
    state: AccessibilityTouchExplorationState,
): String = ""
