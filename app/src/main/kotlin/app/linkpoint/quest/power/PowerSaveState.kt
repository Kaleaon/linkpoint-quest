package app.linkpoint.quest.power

/**
 * M6 step 927 — the power-save
 * contract, pure decision half
 * (docs/M6-POWER-SAVE-STATE.md).
 *
 * Steps 921–926 claimed the system
 * contracts around the session —
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal. Power-save
 * mode was the last one beside
 * battery and thermal still
 * unclaimed: nothing read
 * PowerManager.isPowerSaveMode or
 * listened for
 * ACTION_POWER_SAVE_MODE_CHANGED.
 * When the platform (or the wearer,
 * in Horizon OS settings) turns
 * battery saver on, background work
 * is deferred, sync and location
 * are throttled, and on stock
 * Android the mode can also cap
 * performance — immersed, the
 * wearer saw only the symptoms (a
 * suddenly slower world, fetches
 * that lag) with no word for the
 * cause, the same hole the battery
 * and thermal gauges filled, for a
 * platform policy instead of charge
 * or heat.
 *
 * The state surfaces, never gates:
 * the flat status line always names
 * it beside network, volume,
 * battery and thermal (the login
 * form is where "did saver turn
 * itself on at low battery?" gets
 * asked), and the in-world line
 * speaks only while saver is on —
 * off is the normal state and a
 * standing word for it would bury
 * the lines that matter, the same
 * rule the network, battery and
 * thermal lines follow.
 *
 * Reporting only, honestly: this
 * step does not ask for a battery-
 * optimization exemption, hold a
 * wake lock, or change any fetch
 * cadence in answer to saver —
 * claiming a response the shell
 * does not make would be worse
 * than none, and fighting the
 * wearer's own saver choice would
 * be worse still. The wearer gets
 * the word and can turn saver off
 * themselves if they want the full
 * session back.
 *
 * An unread state (no PowerManager,
 * a refused read) reads unknown
 * and never alarms — the network,
 * battery and thermal states'
 * UNKNOWN discipline. Unknown is
 * not off: a read that could not
 * answer is not evidence saver is
 * off.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The power-save state, as the shell classifies it. */
enum class PowerSaveState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** Battery saver is off; the normal state. */
    OFF,

    /** Battery saver is on; the platform is deferring work. */
    ON,
}

/**
 * Classify one platform read.
 * Null — no PowerManager, a refused
 * read — is UNKNOWN, never guessed
 * at and never alarmed on.
 */
fun powerSaveState(
    isPowerSaveMode: Boolean?,
): PowerSaveState = when (isPowerSaveMode) {
    null -> PowerSaveState.UNKNOWN
    false -> PowerSaveState.OFF
    true -> PowerSaveState.ON
}

/** Whether the state earns the in-world word. */
fun powerSaveIsWarning(
    state: PowerSaveState,
): Boolean = state == PowerSaveState.ON

/**
 * The flat status line's power-save
 * word, always shown: "unknown"
 * when no read could answer, "off"
 * or "on" otherwise.
 */
fun powerSaveStatusWord(
    state: PowerSaveState,
): String = when (state) {
    PowerSaveState.UNKNOWN -> "unknown"
    PowerSaveState.OFF -> "off"
    PowerSaveState.ON -> "on"
}

/**
 * The in-world status suffix: only
 * saver actually on speaks. OFF
 * and UNKNOWN say nothing.
 */
fun powerSaveLoopLine(
    state: PowerSaveState,
): String = when (state) {
    PowerSaveState.ON -> " — POWER SAVE ON"
    PowerSaveState.UNKNOWN,
    PowerSaveState.OFF -> ""
}
