package app.linkpoint.quest.accessibility

/**
 * M6 step 995 — the accessibility
 * recommended timeout state
 * contract, pure decision half
 * (docs/M6-ACCESSIBILITY-RECOMMENDED-TIMEOUT-STATE.md).
 *
 * Step 994 continued the
 * AccessibilityManager surface
 * and named the remaining
 * getters; the recommended
 * timeout was still unread
 * (grep confirmed,
 * case-insensitive — no hits).
 * Honest shape: the shell asks
 * the platform for the timeout
 * it recommends for controls
 * given a nominal original, and
 * the classifier takes that
 * answer whole — whether the
 * platform extends the nominal
 * timeout or leaves it
 * unchanged. The figure itself
 * is never shown as a number
 * and never gates. A refused
 * read or missing service is
 * UNKNOWN (null), never
 * unchanged; an answer below
 * the original is implausible
 * (the platform recommends at
 * least the original) and also
 * reads UNKNOWN, never guessed
 * at. getRecommendedTimeoutMillis
 * dates to API 29
 * (api-versions.xml), equal to
 * minSdk 29, so no guard. No
 * state speaks in-world:
 * extended and unchanged are
 * both ordinary platform
 * answers — flat word only,
 * like the accessibility button
 * word. The flat status always
 * names the state beside the
 * accessibility button. The
 * shell never changes
 * accessibility behaviour and
 * never refuses a login over
 * this word; which services
 * run is never read. No
 * listener: the read lands at
 * create and on resume.
 * Reading needs no permission;
 * the manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/**
 * The shell's own nominal
 * original timeout, in
 * milliseconds: the baseline
 * the platform is asked to
 * extend or leave unchanged.
 * Not a platform constant and
 * not a promise about any
 * control's real timeout.
 */
const val ACCESSIBILITY_RECOMMENDED_TIMEOUT_ORIGINAL_MILLIS =
    3000

/** Recommended timeout, as classified. */
enum class AccessibilityRecommendedTimeoutState {
    /** No read, a refused read, or an implausible answer. */
    UNKNOWN,

    /** Platform leaves the nominal timeout unchanged. */
    UNCHANGED,

    /** Platform recommends longer than the nominal timeout. */
    EXTENDED,
}

/**
 * Classify one platform read.
 * Null (refused read, missing
 * service) and any answer below
 * the nominal original are
 * UNKNOWN, never unchanged;
 * exactly the original is
 * UNCHANGED; above it is
 * EXTENDED.
 */
fun accessibilityRecommendedTimeoutState(
    recommendedMillis: Int?,
): AccessibilityRecommendedTimeoutState = when {
    recommendedMillis == null ||
        recommendedMillis <
        ACCESSIBILITY_RECOMMENDED_TIMEOUT_ORIGINAL_MILLIS ->
        AccessibilityRecommendedTimeoutState.UNKNOWN
    recommendedMillis ==
        ACCESSIBILITY_RECOMMENDED_TIMEOUT_ORIGINAL_MILLIS ->
        AccessibilityRecommendedTimeoutState.UNCHANGED
    else ->
        AccessibilityRecommendedTimeoutState.EXTENDED
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun accessibilityRecommendedTimeoutIsNoted(
    state: AccessibilityRecommendedTimeoutState,
): Boolean = false

/** The flat status word, always shown. */
fun accessibilityRecommendedTimeoutStatusWord(
    state: AccessibilityRecommendedTimeoutState,
): String = when (state) {
    AccessibilityRecommendedTimeoutState.UNKNOWN -> "unknown"
    AccessibilityRecommendedTimeoutState.UNCHANGED -> "unchanged"
    AccessibilityRecommendedTimeoutState.EXTENDED -> "extended"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun accessibilityRecommendedTimeoutLoopLine(
    state: AccessibilityRecommendedTimeoutState,
): String = ""
