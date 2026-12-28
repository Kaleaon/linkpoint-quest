package app.linkpoint.quest.power

/**
 * M6 step 935 — the keyguard
 * (device lock) contract, pure
 * decision half
 * (docs/M6-KEYGUARD-STATE.md).
 *
 * Steps 921–934 claimed the system
 * contracts around the session —
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction, app standby bucket,
 * interactive screen. Whether the
 * keyguard is locked was still
 * unclaimed: nothing read
 * KeyguardManager.isKeyguardLocked
 * or listened for
 * ACTION_USER_PRESENT (surveyed by
 * grep: no isKeyguardLocked /
 * isDeviceLocked / KeyguardManager
 * / ACTION_USER_PRESENT anywhere
 * in the shell, tools or docs).
 * On a headset with a lock pattern
 * / PIN, waking to a locked
 * keyguard leaves the session
 * behind the lock with input
 * going nowhere, and the shell
 * had no word for the cause. It
 * is distinct from its nearest
 * neighbour: interactive (934)
 * says the display is on — a
 * locked headset reads screen on
 * and lock locked at once, and
 * unlocking moves this word
 * without moving that one.
 *
 * The state surfaces, never gates:
 * the flat status line always
 * names it beside screen, and the
 * in-world line speaks only while
 * locked. Login is not refused,
 * the circuit is never torn down,
 * and the shell never asks to
 * dismiss or show over the lock —
 * no requestDismissKeyguard, no
 * show-when-locked flag; whether
 * the device locks is the
 * wearer's/platform's call.
 *
 * An unread state (a refused read)
 * reads unknown and never alarms.
 * Unknown is not unlocked.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The keyguard state, as the shell classifies it. */
enum class KeyguardState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** The keyguard is not locked. */
    UNLOCKED,

    /** The keyguard is locked. */
    LOCKED,
}

/**
 * Classify one platform read of
 * isKeyguardLocked. The raw answer
 * arrives as a Boolean so this
 * half stays pure; null for a
 * refused read is UNKNOWN.
 */
fun keyguardState(
    rawLocked: Boolean?,
): KeyguardState = when (rawLocked) {
    true -> KeyguardState.LOCKED
    false -> KeyguardState.UNLOCKED
    null -> KeyguardState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun keyguardIsWarning(
    state: KeyguardState,
): Boolean =
    state == KeyguardState.LOCKED

/**
 * The flat status line's lock
 * word, always shown.
 */
fun keyguardStatusWord(
    state: KeyguardState,
): String = when (state) {
    KeyguardState.UNKNOWN -> "unknown"
    KeyguardState.UNLOCKED -> "unlocked"
    KeyguardState.LOCKED -> "locked"
}

/**
 * The in-world status suffix: only
 * locked speaks. UNLOCKED and
 * UNKNOWN say nothing.
 */
fun keyguardLoopLine(
    state: KeyguardState,
): String = when (state) {
    KeyguardState.LOCKED ->
        " — DEVICE LOCKED"
    KeyguardState.UNKNOWN,
    KeyguardState.UNLOCKED -> ""
}
