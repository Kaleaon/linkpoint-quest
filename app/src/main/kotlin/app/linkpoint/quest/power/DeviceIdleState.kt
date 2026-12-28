package app.linkpoint.quest.power

/**
 * M6 step 929 — the device-idle
 * (Doze) contract, pure decision
 * half (docs/M6-DEVICE-IDLE-STATE.md).
 *
 * Steps 921–928 claimed the system
 * contracts around the session —
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage. Device idle was still
 * unclaimed: nothing read
 * PowerManager.isDeviceIdleMode or
 * listened for
 * ACTION_DEVICE_IDLE_MODE_CHANGED.
 * Idle is not power-save (step 927):
 * saver is a wearer/platform policy
 * that defers background work,
 * while device idle is the platform
 * deciding the headset itself has
 * been still and unplugged long
 * enough to defer network access
 * and jobs in maintenance windows.
 * For a live grid circuit that is
 * the difference between packets
 * flowing and packets waiting for
 * a window — immersed, or returning
 * to a headset left sitting, the
 * wearer saw a frozen or ghosted
 * session with no word for the
 * cause, the same hole the battery,
 * thermal and power-save gauges
 * filled, for a platform sleep
 * state instead of charge, heat or
 * policy.
 *
 * The state surfaces, never gates:
 * the flat status line always names
 * it beside storage (the login form
 * is where "did the headset doze
 * while it sat?" gets asked), and
 * the in-world line speaks only
 * while idle is on — off is the
 * normal state and a standing word
 * for it would bury the lines that
 * matter, the same rule the
 * network, battery, thermal,
 * power-save and storage lines
 * follow.
 *
 * Reporting only, honestly: this
 * step does not ask for a battery-
 * optimization exemption, hold a
 * wake lock, or change any circuit
 * cadence in answer to idle —
 * claiming a response the shell
 * does not make would be worse
 * than none, and fighting the
 * platform's sleep decision would
 * be worse still. The wearer gets
 * the word; picking the headset up
 * is what ends idle.
 *
 * An unread state (no PowerManager,
 * a refused read) reads unknown
 * and never alarms — the network,
 * battery, thermal, power-save and
 * storage states' UNKNOWN
 * discipline. Unknown is not off:
 * a read that could not answer is
 * not evidence the device is awake.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The device-idle state, as the shell classifies it. */
enum class DeviceIdleState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** Device idle is off; the normal state. */
    OFF,

    /** Device idle is on; network/jobs are deferred. */
    ON,
}

/**
 * Classify one platform read.
 * Null — no PowerManager, a refused
 * read — is UNKNOWN, never guessed
 * at and never alarmed on.
 */
fun deviceIdleState(
    isDeviceIdleMode: Boolean?,
): DeviceIdleState = when (isDeviceIdleMode) {
    null -> DeviceIdleState.UNKNOWN
    false -> DeviceIdleState.OFF
    true -> DeviceIdleState.ON
}

/** Whether the state earns the in-world word. */
fun deviceIdleIsWarning(
    state: DeviceIdleState,
): Boolean = state == DeviceIdleState.ON

/**
 * The flat status line's device-idle
 * word, always shown: "unknown"
 * when no read could answer, "off"
 * or "on" otherwise.
 */
fun deviceIdleStatusWord(
    state: DeviceIdleState,
): String = when (state) {
    DeviceIdleState.UNKNOWN -> "unknown"
    DeviceIdleState.OFF -> "off"
    DeviceIdleState.ON -> "on"
}

/**
 * The in-world status suffix: only
 * idle actually on speaks. OFF
 * and UNKNOWN say nothing.
 */
fun deviceIdleLoopLine(
    state: DeviceIdleState,
): String = when (state) {
    DeviceIdleState.ON -> " — DEVICE IDLE"
    DeviceIdleState.UNKNOWN,
    DeviceIdleState.OFF -> ""
}
