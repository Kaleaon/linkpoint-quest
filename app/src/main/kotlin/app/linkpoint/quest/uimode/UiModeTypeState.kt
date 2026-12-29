package app.linkpoint.quest.uimode

/**
 * M6 step 1009 — the UI mode
 * type state contract, pure
 * decision half
 * (docs/M6-UI-MODE-TYPE-STATE.md).
 *
 * Step 1008 named the
 * UiModeManager getters next.
 * UiModeManager
 * getCurrentModeType was still
 * unread (grep confirmed,
 * case-insensitive — no hits
 * beyond the naming notes).
 * Honest shape: the platform
 * answers one Configuration
 * UI_MODE_TYPE_* int — normal,
 * desk, car, television,
 * appliance, watch, or
 * VR headset (the answer a
 * Quest should give) — or
 * UI_MODE_TYPE_UNDEFINED when
 * it has no mode to name.
 * Undefined, an unrecognised
 * code, a refused read or a
 * missing service is UNKNOWN,
 * never normal: no mode named
 * is not the normal mode.
 * The method dates to API 8
 * and UI_MODE_TYPE_VR_HEADSET
 * to API 26 in
 * api-versions.xml, both below
 * minSdk 29, so no guard.
 * No state speaks in-world:
 * every answer is an ordinary
 * platform answer — flat word
 * only, like the vibrator
 * primitives word. The shell
 * never changes mode and never
 * refuses a login over this
 * word. No listener: the read
 * lands at create and on
 * resume. Reading needs no
 * permission; the manifest is
 * untouched.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** UI mode type, as classified. */
enum class UiModeTypeState {
    /** No read, undefined, unrecognised. */
    UNKNOWN,

    /** Platform reports normal mode. */
    NORMAL,

    /** Platform reports desk mode. */
    DESK,

    /** Platform reports car mode. */
    CAR,

    /** Platform reports television mode. */
    TELEVISION,

    /** Platform reports appliance mode. */
    APPLIANCE,

    /** Platform reports watch mode. */
    WATCH,

    /** Platform reports VR headset mode. */
    VR_HEADSET,
}

/**
 * Classify one platform read.
 * The codes are Configuration
 * UI_MODE_TYPE_* values, passed
 * as plain ints so this half
 * stays pure. Null (refused
 * read, missing service), 0
 * (undefined) and any
 * unrecognised code are
 * UNKNOWN, never normal.
 */
fun uiModeTypeState(
    modeType: Int?,
): UiModeTypeState = when (modeType) {
    1 -> UiModeTypeState.NORMAL
    2 -> UiModeTypeState.DESK
    3 -> UiModeTypeState.CAR
    4 -> UiModeTypeState.TELEVISION
    5 -> UiModeTypeState.APPLIANCE
    6 -> UiModeTypeState.WATCH
    7 -> UiModeTypeState.VR_HEADSET
    else -> UiModeTypeState.UNKNOWN
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun uiModeTypeIsNoted(
    state: UiModeTypeState,
): Boolean = false

/** The flat status word, always shown. */
fun uiModeTypeStatusWord(
    state: UiModeTypeState,
): String = when (state) {
    UiModeTypeState.UNKNOWN -> "unknown"
    UiModeTypeState.NORMAL -> "normal"
    UiModeTypeState.DESK -> "desk"
    UiModeTypeState.CAR -> "car"
    UiModeTypeState.TELEVISION -> "television"
    UiModeTypeState.APPLIANCE -> "appliance"
    UiModeTypeState.WATCH -> "watch"
    UiModeTypeState.VR_HEADSET -> "vr-headset"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun uiModeTypeLoopLine(
    state: UiModeTypeState,
): String = ""
