package app.linkpoint.quest.uimode

/**
 * M6 step 1011 — the UI mode
 * contrast state contract, pure
 * decision half
 * (docs/M6-UI-MODE-CONTRAST-STATE.md).
 *
 * Step 1010 named UiModeManager
 * getContrast next. It was
 * still unread (grep confirmed,
 * case-insensitive — no hits).
 * Honest shape: the platform
 * answers one float contrast
 * level — below zero, exactly
 * zero, or above zero. A
 * non-finite answer, a refused
 * read, a missing service or a
 * platform below API 34 (where
 * getContrast arrived, per
 * api-versions.xml; above
 * minSdk 29, so the shell
 * guards the read) is UNKNOWN,
 * never default: no answer
 * named is not the default
 * answer. Only the sign is
 * classified; the raw level is
 * never stored or shown. No
 * state speaks in-world: every
 * answer is an ordinary
 * platform answer — flat word
 * only, like the night mode
 * word. The shell never sets
 * contrast and never refuses a
 * login over this word. No
 * listener: the read lands at
 * create and on resume.
 * Reading needs no permission;
 * the manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** UI mode contrast, as classified. */
enum class UiModeContrastState {
    /** No read, non-finite. */
    UNKNOWN,

    /** Platform reports below zero. */
    LOW,

    /** Platform reports exactly zero. */
    DEFAULT,

    /** Platform reports above zero. */
    HIGH,
}

/**
 * Classify one platform read.
 * The level is a plain float
 * so this half stays pure.
 * Null (refused read, missing
 * service, below API 34) and
 * any non-finite level are
 * UNKNOWN, never default.
 */
fun uiModeContrastState(
    contrast: Float?,
): UiModeContrastState = when {
    contrast == null ||
        !contrast.isFinite() ->
        UiModeContrastState.UNKNOWN
    contrast < 0f ->
        UiModeContrastState.LOW
    contrast > 0f ->
        UiModeContrastState.HIGH
    else -> UiModeContrastState.DEFAULT
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun uiModeContrastIsNoted(
    state: UiModeContrastState,
): Boolean = false

/** The flat status word, always shown. */
fun uiModeContrastStatusWord(
    state: UiModeContrastState,
): String = when (state) {
    UiModeContrastState.UNKNOWN -> "unknown"
    UiModeContrastState.LOW -> "low"
    UiModeContrastState.DEFAULT -> "default"
    UiModeContrastState.HIGH -> "high"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun uiModeContrastLoopLine(
    state: UiModeContrastState,
): String = ""
