package app.linkpoint.quest.network

/**
 * M6 step 930 — the airplane-mode
 * contract, pure decision half
 * (docs/M6-AIRPLANE-MODE-STATE.md).
 *
 * Steps 921–929 claimed the system
 * contracts around the session —
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle. Airplane
 * mode was still unclaimed: nothing
 * read Settings.Global's
 * AIRPLANE_MODE_ON or listened for
 * ACTION_AIRPLANE_MODE_CHANGED.
 * Connectivity (step 923) says the
 * headset is offline, but not why —
 * and airplane mode is the one
 * offline cause that is the wearer
 * or the platform deliberately
 * switching every radio off, not a
 * dropped join, a captive portal,
 * or a dozing headset. A login that
 * refuses "no network" while the
 * wearer forgot airplane mode is
 * on sends them hunting Wi-Fi
 * settings for a switch that lives
 * somewhere else entirely; naming
 * the cause is the fix.
 *
 * The state surfaces, never gates:
 * the flat status line always names
 * it beside device idle (the login
 * form is where "why is there no
 * network?" gets asked), and the
 * in-world line speaks only while
 * airplane mode is on — off is the
 * normal state and a standing word
 * for it would bury the lines that
 * matter, the same rule the
 * network, battery, thermal,
 * power-save, storage and
 * device-idle lines follow. Login
 * is not refused here: step 923's
 * known-OFFLINE refusal already
 * covers the attempt, and this
 * state only explains it. The
 * circuit is never torn down, and
 * the shell never toggles radios —
 * no WRITE_SETTINGS, no write to
 * the setting; the switch is the
 * wearer's.
 *
 * An unread state (the setting
 * absent, a refused read, a value
 * the platform never defined)
 * reads unknown and never alarms —
 * the network, battery, thermal,
 * power-save, storage and
 * device-idle states' UNKNOWN
 * discipline. Unknown is not off:
 * a read that could not answer is
 * not evidence the radios are on.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The airplane-mode state, as the shell classifies it. */
enum class AirplaneModeState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** Airplane mode is off; the normal state. */
    OFF,

    /** Airplane mode is on; the radios are off. */
    ON,
}

/**
 * Classify one platform read of
 * AIRPLANE_MODE_ON. The setting is
 * an int: 0 is off, 1 is on, and
 * anything else — the absent-
 * setting sentinel the shell passes
 * as its default, any value the
 * platform never defined, or null
 * for a refused read — is UNKNOWN,
 * never guessed at and never
 * alarmed on.
 */
fun airplaneModeState(
    rawSetting: Int?,
): AirplaneModeState = when (rawSetting) {
    0 -> AirplaneModeState.OFF
    1 -> AirplaneModeState.ON
    else -> AirplaneModeState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun airplaneModeIsWarning(
    state: AirplaneModeState,
): Boolean = state == AirplaneModeState.ON

/**
 * The flat status line's
 * airplane-mode word, always
 * shown: "unknown" when no read
 * could answer, "off" or "on"
 * otherwise.
 */
fun airplaneModeStatusWord(
    state: AirplaneModeState,
): String = when (state) {
    AirplaneModeState.UNKNOWN -> "unknown"
    AirplaneModeState.OFF -> "off"
    AirplaneModeState.ON -> "on"
}

/**
 * The in-world status suffix: only
 * airplane mode actually on
 * speaks. OFF and UNKNOWN say
 * nothing.
 */
fun airplaneModeLoopLine(
    state: AirplaneModeState,
): String = when (state) {
    AirplaneModeState.ON -> " — AIRPLANE MODE"
    AirplaneModeState.UNKNOWN,
    AirplaneModeState.OFF -> ""
}
