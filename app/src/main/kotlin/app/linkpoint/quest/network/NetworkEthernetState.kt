package app.linkpoint.quest.network

/**
 * M6 step 961 — the network
 * ethernet-transport state
 * contract, pure decision half
 * (docs/M6-NETWORK-ETHERNET-STATE.md).
 *
 * Steps 921–960 claimed the system
 * contracts around the session —
 * memory trim through network
 * prioritize bandwidth (959) and
 * network local network (960).
 * The public capability words
 * are exhausted: what remains
 * unclaimed there is
 * carrier/telephony words and
 * NOT_ROAMING (no cellular
 * radio on Quest), passed over.
 * The transport words are the
 * other half of the same
 * capabilities object, and only
 * one was claimed: VPN (946)
 * reads TRANSPORT_VPN. Whether
 * the active network actually
 * rides ethernet was still
 * unclaimed: nothing read the
 * active network's capabilities
 * for TRANSPORT_ETHERNET
 * (surveyed by grep; no
 * ETHERNET or Ethernet anywhere
 * in the shell, tools or docs,
 * and TRANSPORT_WIFI likewise
 * unclaimed). A Quest on a
 * USB-C dock or wired adapter
 * rides the best-latency link
 * available to a VR grid
 * session — no radio contention,
 * no roaming, no signal fade —
 * and the shell had no word
 * for the session riding it.
 *
 * The honest shape matches
 * steps 956–960: absence of
 * this transport is the NORMAL
 * state of almost every Quest
 * session and does NOT prove
 * the link is faulty; it is the
 * normal Wi-Fi state. So absence
 * earns no warning here, ever.
 * The flat status line always
 * names the state beside
 * network local network, and the
 * in-world line speaks only
 * while the transport is
 * PRESENT, as a positive note
 * (NETWORK ETHERNET). It is
 * distinct from its neighbours:
 * Wi-Fi radio (938) is whether
 * the radio itself is enabled,
 * not what the active network
 * rides; VPN (946) is the
 * TRANSPORT_VPN tunnel word;
 * connectivity (923) is whether
 * a validated network exists;
 * network local network (960) is
 * a local-network-only scope;
 * the capability words
 * (948–959) are their own
 * affirmations. The shell never
 * changes network settings,
 * never asks the platform to
 * reroute anything, and never
 * refuses a login over this
 * word. No receiver: the
 * family's only public
 * broadcast, CONNECTIVITY_ACTION,
 * is deprecated and is not an
 * ethernet signal, so the read
 * lands at create and on
 * resume, like network local
 * network (960). Reading rides
 * the ACCESS_NETWORK_STATE
 * permission step 923 already
 * declared, so the manifest is
 * untouched. The constant is a
 * compile-time int (3 in the
 * android-34 jar, confirmed via
 * javap beside
 * NetworkCapabilities
 * .hasTransport(int)), so asking
 * an older runtime is safe: it
 * simply answers absent.
 *
 * An unread state (a refused
 * read, no active network, or no
 * capabilities to classify) reads
 * unknown and never alarms.
 * Unknown is not ethernet.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The active network's ethernet-transport affirmation, as classified. */
enum class NetworkEthernetState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** hasTransport(TRANSPORT_ETHERNET): the link rides ethernet. */
    ETHERNET,

    /**
     * TRANSPORT_ETHERNET absent: the
     * ordinary state. It proves nothing wrong with
     * the link; it is the normal
     * Wi-Fi state.
     */
    NOT_ETHERNET,
}

/**
 * Classify one platform read of
 * the active network's
 * capabilities. The raw answer
 * is the ETHERNET transport
 * itself: true is ETHERNET,
 * false is NOT_ETHERNET (the
 * normal Wi-Fi state, never a
 * fault verdict). It arrives as
 * a Boolean so this half stays
 * pure; null for a refused
 * read, no active network, or
 * missing capabilities — none
 * of which can name a verdict —
 * is UNKNOWN, never guessed at.
 * Confirmed in the android-34
 * jar via javap:
 * NetworkCapabilities
 * .hasTransport(int) and
 * TRANSPORT_ETHERNET = 3, and
 * ConnectivityManager
 * .getNetworkCapabilities(Network).
 */
fun networkEthernetState(
    rawEthernet: Boolean?,
): NetworkEthernetState = when (rawEthernet) {
    true -> NetworkEthernetState.ETHERNET
    false -> NetworkEthernetState.NOT_ETHERNET
    null -> NetworkEthernetState.UNKNOWN
}

/**
 * Whether the state earns the in-world word. This is a
 * positive note, not a warning: only the transport's
 * presence speaks; its absence is ordinary and silent.
 */
fun networkEthernetIsNoted(
    state: NetworkEthernetState,
): Boolean =
    state == NetworkEthernetState.ETHERNET

/**
 * The flat status line's
 * network-ethernet word, always shown.
 */
fun networkEthernetStatusWord(
    state: NetworkEthernetState,
): String = when (state) {
    NetworkEthernetState.UNKNOWN -> "unknown"
    NetworkEthernetState.ETHERNET -> "ethernet"
    NetworkEthernetState.NOT_ETHERNET ->
        "not ethernet"
}

/**
 * The in-world status suffix:
 * only an ethernet-riding link
 * speaks, as a positive note.
 * NOT_ETHERNET and UNKNOWN say
 * nothing — absence is the
 * normal Wi-Fi state and proves
 * nothing about the link.
 */
fun networkEthernetLoopLine(
    state: NetworkEthernetState,
): String = when (state) {
    NetworkEthernetState.ETHERNET ->
        " — NETWORK ETHERNET"
    NetworkEthernetState.UNKNOWN,
    NetworkEthernetState.NOT_ETHERNET -> ""
}
