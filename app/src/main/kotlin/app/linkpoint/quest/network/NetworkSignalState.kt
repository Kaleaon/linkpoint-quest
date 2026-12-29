package app.linkpoint.quest.network

/**
 * M6 step 967 — the network
 * signal-strength state contract,
 * pure decision half
 * (docs/M6-NETWORK-SIGNAL-STATE.md).
 *
 * Steps 965-966 claimed the
 * estimated first-hop bandwidths;
 * the radio strength behind them
 * was still unread — nothing
 * called getSignalStrength (grep
 * confirmed). Bandwidth estimates
 * can look adequate while the
 * wearer stands at the edge of
 * coverage, where the link drops
 * and renegotiates; a weak signal
 * names that fragility directly.
 *
 * Honest shape, mirroring 965:
 * the figure is the platform's
 * dBm reading for the active
 * network, not measured grid
 * quality, so it is never shown
 * as a number and never gates.
 * Only a plainly weak reading
 * warns in-world; adequate is
 * ordinary and silent; the
 * platform's unspecified sentinel
 * and any implausible figure read
 * unknown, never weak. The flat
 * status always names the state
 * beside network upstream.
 * Distinct from downstream /
 * upstream (965/966, estimates)
 * and congested (949, observed).
 * The shell never changes network
 * settings and never refuses a
 * login over this word. No
 * receiver: CONNECTIVITY_ACTION
 * is deprecated and is not a
 * signal signal, so the read
 * lands at create and on resume.
 * Reading rides step 923's
 * ACCESS_NETWORK_STATE; the
 * manifest is untouched. The
 * method and its
 * SIGNAL_STRENGTH_UNSPECIFIED
 * sentinel are confirmed via
 * javap in android-34. Unknown
 * is not weak and never alarms.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/**
 * The shell's own weak line, in
 * dBm: below it (more negative),
 * the wearer is at coverage's
 * edge and drops are likely.
 * Not a platform constant and
 * not a promise about the grid
 * path.
 */
const val NETWORK_SIGNAL_WEAK_DBM = -75

/** The active network's signal strength, as classified. */
enum class NetworkSignalState {
    /** No read has landed, or it carried no usable figure. */
    UNKNOWN,

    /** Reading below the weak line: drops likely. */
    WEAK,

    /** Reading at or above the weak line: ordinary, silent. */
    NOT_WEAK,
}

/**
 * Classify one platform read.
 * A plausible dBm reading below
 * the weak line is WEAK, at or
 * above it NOT_WEAK; null
 * (refused read, no active
 * network, no capabilities),
 * the unspecified sentinel
 * (Integer.MIN_VALUE), any
 * non-negative figure and any
 * figure below -150 dBm are
 * UNKNOWN, never guessed at.
 */
fun networkSignalState(
    rawSignalDbm: Int?,
): NetworkSignalState = when {
    rawSignalDbm == null ||
        rawSignalDbm >= 0 ||
        rawSignalDbm < -150 ->
        NetworkSignalState.UNKNOWN
    rawSignalDbm <
        NETWORK_SIGNAL_WEAK_DBM ->
        NetworkSignalState.WEAK
    else -> NetworkSignalState.NOT_WEAK
}

/**
 * Whether the state earns the
 * in-world word: only a plainly
 * weak reading speaks; adequate
 * and unknown are silent.
 */
fun networkSignalIsWarning(
    state: NetworkSignalState,
): Boolean =
    state == NetworkSignalState.WEAK

/** The flat status word, always shown. */
fun networkSignalStatusWord(
    state: NetworkSignalState,
): String = when (state) {
    NetworkSignalState.UNKNOWN -> "unknown"
    NetworkSignalState.WEAK -> "weak signal"
    NetworkSignalState.NOT_WEAK ->
        "signal ok"
}

/**
 * The in-world suffix: only a
 * weak signal reading speaks.
 */
fun networkSignalLoopLine(
    state: NetworkSignalState,
): String = when (state) {
    NetworkSignalState.WEAK ->
        " — NETWORK WEAK SIGNAL"
    NetworkSignalState.UNKNOWN,
    NetworkSignalState.NOT_WEAK -> ""
}
