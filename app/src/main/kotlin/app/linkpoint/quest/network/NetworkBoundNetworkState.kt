package app.linkpoint.quest.network

/**
 * M6 step 980 — the network
 * bound-network state
 * contract, pure decision
 * half
 * (docs/M6-NETWORK-BOUND-NETWORK-STATE.md).
 *
 * Step 979 read whether the
 * default network is active;
 * whether this process is
 * bound to a specific network
 * was still unread — nothing
 * read boundNetworkForProcess
 * (grep confirmed,
 * case-insensitive). It
 * matters beside the
 * default-active word: a
 * process bound to one
 * network rides that link
 * even when the default
 * changes, while unbound is
 * the ordinary default every
 * unbound process lives in —
 * either way it explains
 * which link a login is
 * actually riding.
 *
 * Honest shape, mirroring the
 * default-active step: only
 * presence is read — whether
 * a bound network exists,
 * never the Network object
 * or its handle. The method
 * arrived in API 23, below
 * the shell's minSdk 29, so
 * no guard is needed.
 * Neither state is distinctive
 * enough to speak in-world:
 * bound is ordinary when an
 * app or the platform binds
 * the process, and unbound
 * is the ordinary default —
 * neither is a fault on its
 * own, so both stay silent
 * and only the flat status
 * names the state, beside
 * network default active. No
 * read is unknown, never
 * read as unbound. The shell
 * never binds or unbinds the
 * process and never refuses
 * a login over this word. No
 * receiver or listener: the
 * read lands at create and on
 * resume. Reading rides step
 * 923's
 * ACCESS_NETWORK_STATE; the
 * manifest is untouched. The
 * method is confirmed via
 * javap in android-34
 * (Network, since API 23 per
 * api-versions.xml).
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** The process's bound-network presence, as classified. */
enum class NetworkBoundNetworkState {
    /** No read has landed, or it carried no answer. */
    UNKNOWN,

    /** A network is bound to the process: ordinary, silent. */
    BOUND,

    /** No network bound: the ordinary default, silent. */
    UNBOUND,
}

/**
 * Classify one platform read.
 * True (a bound network is
 * present) is BOUND, false
 * UNBOUND; null (refused
 * read, no connectivity
 * service) is UNKNOWN, never
 * guessed at. The platform's
 * own null Network means
 * unbound and arrives here
 * as false, not null.
 */
fun networkBoundNetworkState(
    rawBound: Boolean?,
): NetworkBoundNetworkState = when (rawBound) {
    true -> NetworkBoundNetworkState.BOUND
    false -> NetworkBoundNetworkState.UNBOUND
    null -> NetworkBoundNetworkState.UNKNOWN
}

/**
 * Whether the state earns the
 * in-world word: never — both
 * bound (ordinary when the
 * process is bound) and
 * unbound (the ordinary
 * default) are unremarkable,
 * and unknown must not guess.
 */
fun networkBoundNetworkIsNoted(
    state: NetworkBoundNetworkState,
): Boolean = false

/** The flat status word, always shown. */
fun networkBoundNetworkStatusWord(
    state: NetworkBoundNetworkState,
): String = when (state) {
    NetworkBoundNetworkState.UNKNOWN -> "unknown"
    NetworkBoundNetworkState.BOUND -> "bound"
    NetworkBoundNetworkState.UNBOUND -> "unbound"
}

/**
 * The in-world suffix: no state
 * speaks — both are ordinary.
 */
fun networkBoundNetworkLoopLine(
    state: NetworkBoundNetworkState,
): String = when (state) {
    NetworkBoundNetworkState.UNKNOWN,
    NetworkBoundNetworkState.BOUND,
    NetworkBoundNetworkState.UNBOUND -> ""
}
