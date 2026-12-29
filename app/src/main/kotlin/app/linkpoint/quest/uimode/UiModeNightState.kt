package app.linkpoint.quest.uimode

/**
 * M6 step 1010 — the UI mode
 * night state contract, pure
 * decision half
 * (docs/M6-UI-MODE-NIGHT-STATE.md).
 *
 * Step 1009 named UiModeManager
 * getNightMode next. It was
 * still unread (grep confirmed,
 * case-insensitive — no hits).
 * Honest shape: the platform
 * answers one MODE_NIGHT_* int
 * — auto, no, yes, or custom
 * (a wearer-set schedule) — or
 * an unrecognised code. An
 * unrecognised code, a refused
 * read or a missing service is
 * UNKNOWN, never auto: no
 * answer named is not the auto
 * answer. getNightMode dates
 * to API 8 and MODE_NIGHT_CUSTOM
 * (3) to API 30 in
 * api-versions.xml; the read
 * itself needs no guard below
 * minSdk 29 — an older platform
 * simply never returns custom.
 * The custom start/end times
 * are never read. No state
 * speaks in-world: every answer
 * is an ordinary platform
 * answer — flat word only, like
 * the UI mode type word. The
 * shell never sets night mode
 * and never refuses a login
 * over this word. No listener:
 * the read lands at create and
 * on resume. Reading needs no
 * permission; the manifest is
 * untouched.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** UI mode night, as classified. */
enum class UiModeNightState {
    /** No read, unrecognised. */
    UNKNOWN,

    /** Platform reports auto. */
    AUTO,

    /** Platform reports no. */
    NO,

    /** Platform reports yes. */
    YES,

    /** Platform reports custom. */
    CUSTOM,
}

/**
 * Classify one platform read.
 * The codes are UiModeManager
 * MODE_NIGHT_* values, passed
 * as plain ints so this half
 * stays pure. Null (refused
 * read, missing service) and
 * any unrecognised code are
 * UNKNOWN, never auto.
 */
fun uiModeNightState(
    nightMode: Int?,
): UiModeNightState = when (nightMode) {
    0 -> UiModeNightState.AUTO
    1 -> UiModeNightState.NO
    2 -> UiModeNightState.YES
    3 -> UiModeNightState.CUSTOM
    else -> UiModeNightState.UNKNOWN
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun uiModeNightIsNoted(
    state: UiModeNightState,
): Boolean = false

/** The flat status word, always shown. */
fun uiModeNightStatusWord(
    state: UiModeNightState,
): String = when (state) {
    UiModeNightState.UNKNOWN -> "unknown"
    UiModeNightState.AUTO -> "auto"
    UiModeNightState.NO -> "no"
    UiModeNightState.YES -> "yes"
    UiModeNightState.CUSTOM -> "custom"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun uiModeNightLoopLine(
    state: UiModeNightState,
): String = ""
