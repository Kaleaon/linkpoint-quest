package app.linkpoint.quest.network

/**
 * M6 step 923 — the connectivity
 * contract, pure decision half
 * (docs/M6-NETWORK-STATE.md).
 *
 * Nothing in the shell ever read
 * ConnectivityManager — the manifest
 * (step 903) deliberately left
 * ACCESS_NETWORK_STATE undeclared
 * until a consumer existed. So a
 * Quest with Wi-Fi off, or joined to
 * a captive-portal network with no
 * validated internet, gave the wearer
 * no word of it: login hung until the
 * HTTP timeout named some socket
 * error, and a network drop
 * mid-session froze the world
 * silently until the simulator timed
 * the circuit out.
 *
 * Four states, kept distinct like the
 * capture capabilities: UNKNOWN (no
 * read has landed, or the platform
 * refused the callback — never read
 * as offline), OFFLINE (no default
 * network at all), UNVALIDATED (a
 * default network stands but Android
 * has not validated internet on it —
 * captive portal, still probing, or a
 * LAN-only network), ONLINE
 * (validated internet).
 *
 * Only OFFLINE gates anything, and
 * only the login attempt: with no
 * network at all the attempt cannot
 * reach any grid, LAN included, so it
 * refuses at once with the reason
 * instead of hanging. UNVALIDATED
 * never gates — a LAN OpenSim grid is
 * reachable on a network Android
 * never validates, and validation
 * lags a fresh join. A drop
 * mid-session never tears the circuit
 * down here: a transient roam can
 * resume on the same address, and the
 * simulator's own timeout is the
 * arbiter of a dead circuit. The
 * state surfaces on the status lines
 * so the wearer knows why the world
 * froze, and clears itself when the
 * network returns.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The default network, as the shell knows it. */
enum class NetworkAvailability {
    /** No read yet, or the callback was refused. */
    UNKNOWN,

    /** No default network at all. */
    OFFLINE,

    /** A network stands; internet unvalidated. */
    UNVALIDATED,

    /** Validated internet. */
    ONLINE,
}

/**
 * One platform read's answer: no
 * default network is OFFLINE whatever
 * the validation word says (a stale
 * capability read must not resurrect
 * a lost network); a standing network
 * is ONLINE only once validated.
 */
fun networkAvailability(
    hasDefaultNetwork: Boolean,
    validated: Boolean,
): NetworkAvailability = when {
    !hasDefaultNetwork ->
        NetworkAvailability.OFFLINE
    validated -> NetworkAvailability.ONLINE
    else -> NetworkAvailability.UNVALIDATED
}

/**
 * Whether a login attempt may start.
 * Only a known OFFLINE refuses:
 * UNKNOWN (the read never landed)
 * and UNVALIDATED (LAN grids,
 * validation lag) both attempt, and
 * the attempt's own error speaks if
 * the grid is unreachable.
 */
fun networkLoginAllowed(
    state: NetworkAvailability,
): Boolean = state != NetworkAvailability.OFFLINE

/** The refusal a gated login attempt shows. */
const val NETWORK_OFFLINE_LOGIN_MESSAGE: String =
    "No network — check the headset's Wi-Fi, then log in."

/**
 * The flat status line's network
 * word, always shown: the wearer
 * checking why login will not go
 * should not have to guess whether
 * the viewer even looked.
 */
fun networkStatusWord(
    state: NetworkAvailability,
): String = when (state) {
    NetworkAvailability.UNKNOWN -> "unknown"
    NetworkAvailability.OFFLINE -> "offline"
    NetworkAvailability.UNVALIDATED ->
        "connected, internet unvalidated"
    NetworkAvailability.ONLINE -> "online"
}

/**
 * The in-world status suffix: only a
 * state that explains a frozen world
 * speaks. ONLINE and UNKNOWN say
 * nothing — a standing "network
 * fine" would bury the lines that
 * matter, and an unread state must
 * not alarm.
 */
fun networkLoopLine(
    state: NetworkAvailability,
): String = when (state) {
    NetworkAvailability.OFFLINE ->
        " — NO NETWORK"
    NetworkAvailability.UNVALIDATED ->
        " — NETWORK UNVALIDATED"
    NetworkAvailability.ONLINE,
    NetworkAvailability.UNKNOWN -> ""
}
