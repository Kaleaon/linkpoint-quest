package app.linkpoint.quest.power

/**
 * M6 step 936 — the do-not-disturb
 * (interruption filter) contract,
 * pure decision half
 * (docs/M6-DO-NOT-DISTURB-STATE.md).
 *
 * Steps 921–935 claimed the system
 * contracts around the session —
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction, app standby bucket,
 * interactive screen, keyguard.
 * Whether do-not-disturb is
 * filtering interruptions was still
 * unclaimed: nothing read
 * NotificationManager
 * .currentInterruptionFilter or
 * listened for
 * ACTION_INTERRUPTION_FILTER_CHANGED
 * (surveyed by grep: no
 * currentInterruptionFilter /
 * INTERRUPTION_FILTER anywhere in
 * the shell, tools or docs). With
 * DND on, alerts the wearer
 * expects — an IM chime, a script
 * dialog's sound — are silenced by
 * the platform, and the shell had
 * no word for the cause. It is
 * distinct from its neighbours:
 * volume (924) is how loud, this
 * is whether interruptions may
 * sound at all; keyguard (935) is
 * the lock, this filters while
 * unlocked and in-world.
 *
 * The state surfaces, never gates:
 * the flat status line always
 * names it beside lock, and the
 * in-world line speaks only while
 * a filter is actually filtering.
 * The shell never sets the filter
 * — no setInterruptionFilter, no
 * policy-access ask; whether DND
 * is on is the wearer's call.
 *
 * An unread state (a refused read,
 * or the platform's own UNKNOWN)
 * reads unknown and never alarms.
 * Unknown is not off.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The DND state, as the shell classifies it. */
enum class DoNotDisturbState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** INTERRUPTION_FILTER_ALL: nothing filtered. */
    ALL,

    /** INTERRUPTION_FILTER_PRIORITY: priority only. */
    PRIORITY,

    /** INTERRUPTION_FILTER_NONE: total silence. */
    NONE,

    /** INTERRUPTION_FILTER_ALARMS: alarms only. */
    ALARMS,
}

/**
 * Classify one platform read of
 * currentInterruptionFilter. The
 * raw answer arrives as an Int so
 * this half stays pure; null for a
 * refused read, the platform's own
 * UNKNOWN (0), and any value this
 * shell does not know are UNKNOWN.
 * Constants confirmed in the
 * android-34 jar via javap:
 * UNKNOWN 0, ALL 1, PRIORITY 2,
 * NONE 3, ALARMS 4.
 */
fun doNotDisturbState(
    rawFilter: Int?,
): DoNotDisturbState = when (rawFilter) {
    1 -> DoNotDisturbState.ALL
    2 -> DoNotDisturbState.PRIORITY
    3 -> DoNotDisturbState.NONE
    4 -> DoNotDisturbState.ALARMS
    else -> DoNotDisturbState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun doNotDisturbIsWarning(
    state: DoNotDisturbState,
): Boolean =
    state == DoNotDisturbState.PRIORITY ||
        state == DoNotDisturbState.NONE ||
        state == DoNotDisturbState.ALARMS

/**
 * The flat status line's DND word,
 * always shown.
 */
fun doNotDisturbStatusWord(
    state: DoNotDisturbState,
): String = when (state) {
    DoNotDisturbState.UNKNOWN -> "unknown"
    DoNotDisturbState.ALL -> "off"
    DoNotDisturbState.PRIORITY -> "priority"
    DoNotDisturbState.NONE -> "on"
    DoNotDisturbState.ALARMS -> "alarms only"
}

/**
 * The in-world status suffix: only
 * an actually-filtering state
 * speaks, each on its own word.
 * ALL and UNKNOWN say nothing.
 */
fun doNotDisturbLoopLine(
    state: DoNotDisturbState,
): String = when (state) {
    DoNotDisturbState.NONE ->
        " — DO NOT DISTURB"
    DoNotDisturbState.PRIORITY ->
        " — DND PRIORITY"
    DoNotDisturbState.ALARMS ->
        " — DND ALARMS ONLY"
    DoNotDisturbState.UNKNOWN,
    DoNotDisturbState.ALL -> ""
}
