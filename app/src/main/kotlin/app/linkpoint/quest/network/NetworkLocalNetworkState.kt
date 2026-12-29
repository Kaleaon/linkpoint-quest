package app.linkpoint.quest.network

/**
 * M6 step 960 — the network
 * local-network state
 * contract, pure decision half
 * (docs/M6-NETWORK-LOCAL-NETWORK-STATE.md).
 *
 * Steps 921–959 claimed the system
 * contracts around the session —
 * memory trim through network
 * prioritize latency (958) and
 * network prioritize bandwidth (959).
 * Whether the platform says
 * the active network
 * is a local-network-only
 * network was still unclaimed: nothing
 * read the active network's
 * capabilities for
 * NET_CAPABILITY_LOCAL_NETWORK
 * (surveyed by grep; no
 * LOCAL_NETWORK or
 * LocalNetwork anywhere in
 * the shell, tools or docs).
 * The capability marks a
 * local-network-only network —
 * relevant to a LAN OpenSim or
 * local grid host, where the
 * useful destination is on the
 * same network rather than the
 * wider internet — and the
 * shell had no word for it.
 * The remaining unclaimed
 * public capabilities are
 * carrier/telephony words
 * (CBS/DUN/EIMS/ENTERPRISE/
 * FOTA/HEAD_UNIT/IA/IMS/MCX/
 * MMS/MMTEL/RCS/SUPL/XCAP)
 * and NOT_ROAMING (no cellular
 * radio on Quest), passed over.
 *
 * The honest shape matches
 * steps 956–959: absence of
 * this capability is the NORMAL
 * state of almost every network
 * and does NOT prove the link
 * lacks internet reach or is
 * faulty; it is the normal
 * internet-capable state.
 * So absence
 * earns no warning here, ever.
 * The flat status line always
 * names the state beside
 * network prioritize bandwidth,
 * and the
 * in-world line speaks only
 * while the capability is
 * PRESENT, as a positive note
 * (NETWORK LOCAL NETWORK).
 * It is distinct from its
 * neighbours: connectivity
 * (923) is whether a validated
 * network exists; network
 * congested (949) is traffic
 * delayed by congestion, an
 * observed condition; network
 * internet (953), trusted (951),
 * foreground (952), not-VPN
 * (954), not-metered (955),
 * temporarily-not-metered (956),
 * Wi-Fi P2P (957),
 * prioritize latency (958) and
 * prioritize bandwidth (959) are
 * their own capability words; data
 * saver (931) is restraint
 * policy. The shell never
 * changes network settings,
 * never asks the platform to
 * reroute anything, and never
 * refuses a login over this
 * word. No receiver: the
 * family's only public
 * broadcast, CONNECTIVITY_ACTION,
 * is deprecated and is not a
 * local-network signal, so
 * the read lands at create and
 * on resume, like network
 * prioritize bandwidth (959). Reading
 * rides the ACCESS_NETWORK_STATE
 * permission step 923 already
 * declared, so the manifest is
 * untouched. The constant is a
 * compile-time int (36 in the
 * android-34 jar, confirmed via
 * javap beside
 * NetworkCapabilities
 * .hasCapability(int)), so
 * asking an older runtime is
 * safe: it simply answers
 * absent.
 *
 * An unread state (a refused
 * read, no active network, or no
 * capabilities to classify) reads
 * unknown and never alarms.
 * Unknown is not
 * local-network.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The active network's local-network affirmation, as classified. */
enum class NetworkLocalNetworkState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** hasCapability(NET_CAPABILITY_LOCAL_NETWORK): local-network-only. */
    LOCAL_NETWORK,

    /**
     * NET_CAPABILITY_LOCAL_NETWORK absent: the
     * ordinary state. It proves nothing wrong with
         * the link; it is the normal
     * internet-capable state.
     */
    NOT_LOCAL_NETWORK,
}

/**
 * Classify one platform read of
 * the active network's
 * capabilities. The raw answer
 * is the LOCAL_NETWORK
 * capability itself: true is
 * LOCAL_NETWORK, false is
 * NOT_LOCAL_NETWORK (the
 * normal state, never a fault
 * verdict). It arrives as a
 * Boolean so this half stays
 * pure; null for a refused
 * read, no active network, or
 * missing capabilities — none
 * of which can name a verdict —
 * is UNKNOWN, never guessed at.
 * Confirmed in the android-34
 * jar via javap:
 * NetworkCapabilities
 * .hasCapability(int) and
 * NET_CAPABILITY_LOCAL_NETWORK
 * = 36, and ConnectivityManager
 * .getNetworkCapabilities(Network).
 */
fun networkLocalNetworkState(
    rawLocalNetwork: Boolean?,
): NetworkLocalNetworkState = when (rawLocalNetwork) {
    true ->
        NetworkLocalNetworkState.LOCAL_NETWORK
    false ->
        NetworkLocalNetworkState.NOT_LOCAL_NETWORK
    null -> NetworkLocalNetworkState.UNKNOWN
}

/**
 * Whether the state earns the in-world word. This is a
 * positive note, not a warning: only the capability's
 * presence speaks; its absence is ordinary and silent.
 */
fun networkLocalNetworkIsNoted(
    state: NetworkLocalNetworkState,
): Boolean =
    state ==
        NetworkLocalNetworkState.LOCAL_NETWORK

/**
 * The flat status line's
 * network-local-network word, always shown.
 */
fun networkLocalNetworkStatusWord(
    state: NetworkLocalNetworkState,
): String = when (state) {
    NetworkLocalNetworkState.UNKNOWN -> "unknown"
    NetworkLocalNetworkState.LOCAL_NETWORK ->
        "local network"
    NetworkLocalNetworkState.NOT_LOCAL_NETWORK ->
        "not local network"
}

/**
 * The in-world status suffix:
 * only a local-network-only
 * network speaks, as a positive
 * note. NOT_LOCAL_NETWORK
 * and UNKNOWN say nothing —
 * absence is the normal state
 * and proves nothing about the
 * link.
 */
fun networkLocalNetworkLoopLine(
    state: NetworkLocalNetworkState,
): String = when (state) {
    NetworkLocalNetworkState.LOCAL_NETWORK ->
        " — NETWORK LOCAL NETWORK"
    NetworkLocalNetworkState.UNKNOWN,
    NetworkLocalNetworkState.NOT_LOCAL_NETWORK -> ""
}
