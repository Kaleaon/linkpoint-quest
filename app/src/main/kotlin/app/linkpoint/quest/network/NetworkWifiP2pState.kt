package app.linkpoint.quest.network

/**
 * M6 step 957 — the network
 * Wi-Fi P2P state contract,
 * pure decision half
 * (docs/M6-NETWORK-WIFI-P2P-STATE.md).
 *
 * Steps 921–956 claimed the system
 * contracts around the session —
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction, app standby bucket,
 * interactive screen, keyguard,
 * do-not-disturb, ringer mode,
 * Wi-Fi radio, microphone mute,
 * audio mode, Bluetooth SCO,
 * speakerphone, Bluetooth A2DP,
 * stream mute, metered network,
 * VPN, captive portal,
 * network suspended, network
 * congested, network restricted,
 * network trusted, network
 * foreground, network internet,
 * network not-VPN, network
 * not-metered, network
 * temporarily-not-metered.
 * Whether the platform says
 * the active network is a
 * Wi-Fi peer-to-peer link was
 * still unclaimed: nothing
 * read the active network's
 * capabilities for
 * NET_CAPABILITY_WIFI_P2P
 * (surveyed by grep; no
 * WIFI_P2P, WifiP2p or
 * wifi-p2p anywhere in the
 * shell, tools or docs; the
 * hidden PARTIAL_CONNECTIVITY
 * capability was passed over
 * — it is not in the public
 * android-34 jar). The
 * capability marks a direct
 * peer-to-peer Wi-Fi link
 * rather than an infrastructure
 * access point, and the shell
 * had no word for it.
 *
 * The honest shape matches
 * step 956's, and the
 * difference from the warning
 * steps is the point: absence
 * of this capability is the
 * NORMAL state of almost
 * every network — an ordinary
 * infrastructure Wi-Fi link is
 * not peer-to-peer — and it
 * does NOT prove anything is
 * wrong with the link. So
 * absence earns no warning
 * here, ever. The flat status
 * line always names the state
 * beside network temporarily
 * not metered, and the
 * in-world line speaks only
 * while the capability is
 * PRESENT, as a positive note
 * (NETWORK WIFI P2P) — the one
 * moment this signal says the
 * link is a direct peer link,
 * which matters when a grid
 * login behaves oddly over it.
 * It is distinct from its
 * neighbours: Wi-Fi state is
 * the radio itself; network
 * temporarily-not-metered
 * (956) and not-metered (955)
 * are the metering words;
 * connectivity (923) is whether
 * a validated network exists at
 * all; VPN (946) and network
 * not-VPN (954) are the tunnel
 * words; captive portal (947)
 * is a sign-in page; network
 * suspended (948), congested
 * (949), restricted (950),
 * trusted (951), foreground
 * (952) and internet (953) are
 * their own capability words;
 * data saver (931) is restraint
 * policy. The shell never
 * changes network settings,
 * never starts or stops a P2P
 * group, and never refuses a
 * login over this word. No
 * receiver: the family's only
 * public broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and is not a
 * Wi-Fi-P2P signal, so the
 * read lands at create and on
 * resume, like network
 * temporarily-not-metered
 * (956). Reading rides the
 * ACCESS_NETWORK_STATE
 * permission step 923 already
 * declared, so the manifest is
 * untouched.
 *
 * An unread state (a refused
 * read, no active network, or no
 * capabilities to classify) reads
 * unknown and never alarms.
 * Unknown is not Wi-Fi P2P.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The active network's Wi-Fi P2P affirmation, as the shell classifies it. */
enum class NetworkWifiP2pState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** hasCapability(NET_CAPABILITY_WIFI_P2P): a Wi-Fi peer-to-peer link. */
    WIFI_P2P,

    /**
     * NET_CAPABILITY_WIFI_P2P absent: the ordinary
     * infrastructure-link state. It proves nothing
     * wrong with the link.
     */
    NOT_WIFI_P2P,
}

/**
 * Classify one platform read of
 * the active network's
 * capabilities. The raw answer
 * is the WIFI_P2P capability
 * itself: true is WIFI_P2P,
 * false is NOT_WIFI_P2P (the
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
 * NET_CAPABILITY_WIFI_P2P = 6,
 * and ConnectivityManager
 * .getNetworkCapabilities(Network).
 */
fun networkWifiP2pState(
    rawWifiP2p: Boolean?,
): NetworkWifiP2pState = when (rawWifiP2p) {
    true -> NetworkWifiP2pState.WIFI_P2P
    false -> NetworkWifiP2pState.NOT_WIFI_P2P
    null -> NetworkWifiP2pState.UNKNOWN
}

/**
 * Whether the state earns the in-world word. This is a
 * positive note, not a warning: only the capability's
 * presence speaks; its absence is ordinary and silent.
 */
fun networkWifiP2pIsNoted(
    state: NetworkWifiP2pState,
): Boolean =
    state == NetworkWifiP2pState.WIFI_P2P

/**
 * The flat status line's
 * network-Wi-Fi-P2P word, always shown.
 */
fun networkWifiP2pStatusWord(
    state: NetworkWifiP2pState,
): String = when (state) {
    NetworkWifiP2pState.UNKNOWN -> "unknown"
    NetworkWifiP2pState.WIFI_P2P ->
        "wifi p2p"
    NetworkWifiP2pState.NOT_WIFI_P2P ->
        "not wifi p2p"
}

/**
 * The in-world status suffix:
 * only a Wi-Fi-P2P network
 * speaks, as a positive note.
 * NOT_WIFI_P2P and UNKNOWN say
 * nothing — absence is the
 * normal state and proves
 * nothing about the link.
 */
fun networkWifiP2pLoopLine(
    state: NetworkWifiP2pState,
): String = when (state) {
    NetworkWifiP2pState.WIFI_P2P ->
        " — NETWORK WIFI P2P"
    NetworkWifiP2pState.UNKNOWN,
    NetworkWifiP2pState.NOT_WIFI_P2P -> ""
}
