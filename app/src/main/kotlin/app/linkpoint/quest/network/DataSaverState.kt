package app.linkpoint.quest.network

/**
 * M6 step 931 — the data-saver
 * (restrict-background) contract,
 * pure decision half
 * (docs/M6-DATA-SAVER-STATE.md).
 *
 * Steps 921–930 claimed the system
 * contracts around the session —
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode. Data saver was still
 * unclaimed: nothing read
 * ConnectivityManager's
 * restrict-background status or
 * listened for
 * ACTION_RESTRICT_BACKGROUND_CHANGED.
 * Connectivity (step 923) can say
 * online and airplane mode (930)
 * off, yet background data is
 * still restricted on a metered
 * network — asset and inventory
 * fetches that run while the
 * wearer is in Horizon settings,
 * or after the activity leaves
 * the foreground, stall with no
 * word for the cause. That is a
 * different cause from offline,
 * doze (929) and power-save
 * (927): a data policy, not a
 * radio, sleep or battery state.
 *
 * The platform has three answers,
 * not two: disabled, enabled
 * (this app is restricted), and
 * whitelisted (saver is on but
 * the wearer exempted this app).
 * Whitelisted must not warn —
 * nothing is restricted for us —
 * and must not read as disabled
 * either, because the saver the
 * wearer set is still on.
 *
 * The state surfaces, never gates:
 * the flat status line always
 * names it beside airplane mode,
 * and the in-world line speaks
 * only while this app is actually
 * restricted. Login is not
 * refused (foreground data is not
 * what saver restricts), the
 * circuit is never torn down, and
 * the shell never asks for a
 * whitelist exemption — the
 * wearer's data policy is theirs.
 *
 * An unread state (a refused
 * read, a value the platform
 * never defined) reads unknown
 * and never alarms. Unknown is
 * not disabled.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The data-saver state, as the shell classifies it. */
enum class DataSaverState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** Data saver is off. */
    DISABLED,

    /** Data saver is on and this app is restricted. */
    ENABLED,

    /** Data saver is on but this app is exempt. */
    WHITELISTED,
}

/**
 * Classify one platform read of
 * the restrict-background status.
 * The raw values are
 * ConnectivityManager's constants
 * (1 disabled, 2 whitelisted,
 * 3 enabled — javap -constants,
 * android-34; step 931 had
 * 2/3 swapped, corrected step
 * 984), passed as ints
 * so this half stays pure;
 * anything else, or null for a
 * refused read, is UNKNOWN.
 */
fun dataSaverState(
    rawStatus: Int?,
): DataSaverState = when (rawStatus) {
    1 -> DataSaverState.DISABLED
    2 -> DataSaverState.WHITELISTED
    3 -> DataSaverState.ENABLED
    else -> DataSaverState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun dataSaverIsWarning(
    state: DataSaverState,
): Boolean = state == DataSaverState.ENABLED

/**
 * The flat status line's
 * data-saver word, always shown.
 */
fun dataSaverStatusWord(
    state: DataSaverState,
): String = when (state) {
    DataSaverState.UNKNOWN -> "unknown"
    DataSaverState.DISABLED -> "off"
    DataSaverState.ENABLED -> "on"
    DataSaverState.WHITELISTED -> "whitelisted"
}

/**
 * The in-world status suffix: only
 * actually-restricted speaks.
 * WHITELISTED, DISABLED and
 * UNKNOWN say nothing.
 */
fun dataSaverLoopLine(
    state: DataSaverState,
): String = when (state) {
    DataSaverState.ENABLED -> " — DATA SAVER"
    DataSaverState.UNKNOWN,
    DataSaverState.DISABLED,
    DataSaverState.WHITELISTED -> ""
}
