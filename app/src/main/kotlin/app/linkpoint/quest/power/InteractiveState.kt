package app.linkpoint.quest.power

/**
 * M6 step 934 — the interactive
 * (screen on/off) contract, pure
 * decision half
 * (docs/M6-INTERACTIVE-STATE.md).
 *
 * Steps 921–933 claimed the system
 * contracts around the session —
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction, app standby bucket.
 * Whether the display itself is
 * interactive was still unclaimed:
 * nothing read
 * PowerManager.isInteractive or
 * listened for ACTION_SCREEN_ON /
 * ACTION_SCREEN_OFF (surveyed by
 * grep: no isInteractive /
 * ACTION_SCREEN anywhere in the
 * shell, tools or docs). On a
 * headset that is the proximity /
 * power-button truth — the wearer
 * took the headset off or the
 * platform blanked the display —
 * so a session that froze or
 * ghosted while nobody was wearing
 * it had no word for the cause. It
 * is distinct from every neighbour:
 * device idle (929) is the
 * platform's doze decision
 * deferring network access,
 * power-save (927) is a battery
 * policy, standby bucket (933)
 * grades this app's background
 * deferral — this one says whether
 * the screen is on at all, and it
 * can read off while all of them
 * read clear, or on while doze
 * still defers.
 *
 * The state surfaces, never gates:
 * the flat status line always
 * names it beside standby, and the
 * in-world line speaks only while
 * the screen is off. Login is not
 * refused, the circuit is never
 * torn down, and the shell never
 * forces the screen on — no wake
 * lock, no turn-screen-on flag;
 * whether the display sleeps is
 * the wearer's/platform's call.
 *
 * An unread state (a refused read)
 * reads unknown and never alarms.
 * Unknown is not on.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The interactive state, as the shell classifies it. */
enum class InteractiveState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** The display is on and interactive. */
    ON,

    /** The display is off / non-interactive. */
    OFF,
}

/**
 * Classify one platform read of
 * isInteractive. The raw answer
 * arrives as a Boolean so this
 * half stays pure; null for a
 * refused read is UNKNOWN.
 */
fun interactiveState(
    rawInteractive: Boolean?,
): InteractiveState = when (rawInteractive) {
    true -> InteractiveState.ON
    false -> InteractiveState.OFF
    null -> InteractiveState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun interactiveIsWarning(
    state: InteractiveState,
): Boolean =
    state == InteractiveState.OFF

/**
 * The flat status line's screen
 * word, always shown.
 */
fun interactiveStatusWord(
    state: InteractiveState,
): String = when (state) {
    InteractiveState.UNKNOWN -> "unknown"
    InteractiveState.ON -> "on"
    InteractiveState.OFF -> "off"
}

/**
 * The in-world status suffix: only
 * off speaks. ON and UNKNOWN say
 * nothing.
 */
fun interactiveLoopLine(
    state: InteractiveState,
): String = when (state) {
    InteractiveState.OFF ->
        " — SCREEN OFF"
    InteractiveState.UNKNOWN,
    InteractiveState.ON -> ""
}
