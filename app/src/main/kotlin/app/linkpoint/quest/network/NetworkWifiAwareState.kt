package app.linkpoint.quest.network

/**
 * M6 step 964 — the network
 * Wi-Fi Aware-transport state
 * contract, pure decision half
 * (docs/M6-NETWORK-WIFI-AWARE-STATE.md).
 *
 * Steps 921–963 claimed the system
 * contracts around the session,
 * through network USB (962) and
 * network Bluetooth (963). Of the
 * transport words, VPN (946),
 * ethernet (961), USB (962) and
 * Bluetooth (963) were claimed;
 * TRANSPORT_WIFI stays passed
 * over (Wi-Fi presence is the
 * normal Quest state, so noting
 * it in-world would always
 * speak). Whether the active
 * network rides Wi-Fi Aware was
 * still unclaimed: nothing read
 * TRANSPORT_WIFI_AWARE (grep
 * confirmed; the Wi-Fi mentions
 * were the radio state (938) and
 * the WIFI_P2P capability word —
 * neither asks what transport
 * the active network rides).
 * Wi-Fi Aware (NAN) is a peer
 * link between nearby devices:
 * if it is the active network,
 * there is ordinarily no route
 * to the internet or the grid
 * over it, and the shell had no
 * word naming why login or
 * streaming would fail.
 *
 * Honest shape: absence is the
 * normal Wi-Fi state and proves
 * nothing wrong, so it never
 * warns and is silent in-world.
 * Presence is the warning: a
 * peer link as the active
 * network likely cannot reach
 * the grid, so only it speaks
 * in-world and the pure
 * predicate is IsWarning. The
 * flat status always names the
 * state beside network
 * Bluetooth. Distinct from
 * Wi-Fi radio (938), the
 * WIFI_P2P capability word,
 * ethernet (961), USB (962),
 * Bluetooth (963), VPN (946)
 * and connectivity (923). The
 * shell never changes network
 * settings, never reroutes, and
 * never refuses a login over
 * this word. No receiver:
 * CONNECTIVITY_ACTION is
 * deprecated and is not a
 * Wi-Fi Aware signal, so the
 * read lands at create and on
 * resume. Reading rides step
 * 923's ACCESS_NETWORK_STATE;
 * the manifest is untouched.
 * The constant is a compile-time
 * int (5 in android-34,
 * confirmed via javap beside
 * hasTransport(int)), so an
 * older runtime simply answers
 * absent. Unknown is not
 * Wi-Fi Aware and never alarms.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** The active network's Wi-Fi Aware transport, as classified. */
enum class NetworkWifiAwareState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** hasTransport(TRANSPORT_WIFI_AWARE): the link is a peer link. */
    WIFI_AWARE,

    /** Absent: the ordinary Wi-Fi state, never a fault. */
    NOT_WIFI_AWARE,
}

/**
 * Classify one platform read.
 * True is WIFI_AWARE, false is
 * NOT_WIFI_AWARE (normal), null
 * (refused read, no active
 * network, no capabilities) is
 * UNKNOWN, never guessed at.
 */
fun networkWifiAwareState(
    rawWifiAware: Boolean?,
): NetworkWifiAwareState = when (rawWifiAware) {
    true -> NetworkWifiAwareState.WIFI_AWARE
    false -> NetworkWifiAwareState.NOT_WIFI_AWARE
    null -> NetworkWifiAwareState.UNKNOWN
}

/**
 * Whether the state earns the
 * in-world word: a peer link as
 * the active network likely has
 * no grid route; absence is
 * ordinary.
 */
fun networkWifiAwareIsWarning(
    state: NetworkWifiAwareState,
): Boolean =
    state == NetworkWifiAwareState.WIFI_AWARE

/** The flat status word, always shown. */
fun networkWifiAwareStatusWord(
    state: NetworkWifiAwareState,
): String = when (state) {
    NetworkWifiAwareState.UNKNOWN -> "unknown"
    NetworkWifiAwareState.WIFI_AWARE -> "wifi aware"
    NetworkWifiAwareState.NOT_WIFI_AWARE ->
        "not wifi aware"
}

/**
 * The in-world suffix: only a
 * Wi-Fi Aware active network
 * speaks.
 */
fun networkWifiAwareLoopLine(
    state: NetworkWifiAwareState,
): String = when (state) {
    NetworkWifiAwareState.WIFI_AWARE ->
        " — NETWORK WIFI AWARE"
    NetworkWifiAwareState.UNKNOWN,
    NetworkWifiAwareState.NOT_WIFI_AWARE -> ""
}
