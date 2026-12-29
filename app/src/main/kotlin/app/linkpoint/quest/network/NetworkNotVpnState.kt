package app.linkpoint.quest.network

/**
 * M6 step 954 — the network
 * not-VPN state contract, pure
 * decision half
 * (docs/M6-NETWORK-NOT-VPN-STATE.md).
 *
 * Steps 921–953 claimed the system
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
 * foreground, network internet.
 * Whether the platform affirms
 * the active network is not a
 * VPN was still unclaimed:
 * nothing read the active
 * network's capabilities for
 * NET_CAPABILITY_NOT_VPN
 * (surveyed by grep; no NOT_VPN,
 * NotVpn or not-vpn anywhere in
 * the shell, tools or docs).
 * The capability's absence is
 * the platform saying this
 * network is a VPN — a real
 * caution for grid traffic the
 * login and circuit ride, since
 * a tunnel reroutes it — and
 * the shell had no word for
 * that caution on this signal.
 * It is distinct from its neighbours:
 * VPN (946) is the TRANSPORT_VPN
 * transport type, a different
 * platform signal from this
 * capability affirmation, and
 * the two can be read side by
 * side; connectivity (923) is
 * whether a validated network
 * exists at all; metered
 * network (945) is what the link
 * costs; captive portal (947)
 * is a sign-in page intercepting
 * traffic; network suspended
 * (948) is traffic stalled
 * outright; network congested
 * (949) is traffic delayed by
 * congestion; network restricted
 * (950) is a network not for
 * general use; network trusted
 * (951) is whether the platform
 * vouches for the link; network
 * foreground (952) is foreground
 * availability; network internet
 * (953) is internet access;
 * Wi-Fi state is the radio; data
 * saver (931) is restraint policy.
 *
 * The state surfaces, never
 * gates: the flat status line
 * always names it beside network
 * internet, and the in-world
 * line speaks only while the
 * network is a VPN. The shell
 * never changes network
 * settings, never starts, stops
 * or reconfigures a VPN, and
 * never refuses a login over
 * this word. No receiver: the
 * family's only public broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and is not a
 * not-VPN signal, so the read
 * lands at create and on resume,
 * like network internet (953).
 * Reading rides the
 * ACCESS_NETWORK_STATE
 * permission step 923 already
 * declared, so the manifest is
 * untouched.
 *
 * An unread state (a refused
 * read, no active network, or no
 * capabilities to classify) reads
 * unknown and never alarms.
 * Unknown is not not-VPN.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The active network's not-VPN affirmation, as the shell classifies it. */
enum class NetworkNotVpnState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** hasCapability(NET_CAPABILITY_NOT_VPN): affirmed not a VPN. */
    NOT_VPN,

    /** NET_CAPABILITY_NOT_VPN absent: the network is a VPN. */
    VPN,
}

/**
 * Classify one platform read of
 * the active network's
 * capabilities. The raw answer
 * is the NOT_VPN capability
 * itself: true is NOT_VPN,
 * false is VPN. It arrives as
 * a Boolean so this half stays
 * pure; null for a refused
 * read, no active network, or
 * missing capabilities — none
 * of which can name a VPN
 * verdict — is UNKNOWN, never
 * guessed at. Confirmed in the
 * android-34 jar via javap:
 * NetworkCapabilities
 * .hasCapability(int) and
 * NET_CAPABILITY_NOT_VPN = 15,
 * and ConnectivityManager
 * .getNetworkCapabilities(Network).
 */
fun networkNotVpnState(
    rawNotVpn: Boolean?,
): NetworkNotVpnState = when (rawNotVpn) {
    true -> NetworkNotVpnState.NOT_VPN
    false -> NetworkNotVpnState.VPN
    null -> NetworkNotVpnState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun networkNotVpnIsWarning(
    state: NetworkNotVpnState,
): Boolean =
    state == NetworkNotVpnState.VPN

/**
 * The flat status line's
 * network-not-VPN word, always shown.
 */
fun networkNotVpnStatusWord(
    state: NetworkNotVpnState,
): String = when (state) {
    NetworkNotVpnState.UNKNOWN -> "unknown"
    NetworkNotVpnState.NOT_VPN -> "not VPN"
    NetworkNotVpnState.VPN -> "VPN"
}

/**
 * The in-world status suffix:
 * only a VPN network speaks.
 * NOT_VPN and UNKNOWN say
 * nothing.
 */
fun networkNotVpnLoopLine(
    state: NetworkNotVpnState,
): String = when (state) {
    NetworkNotVpnState.VPN ->
        " — NETWORK VPN"
    NetworkNotVpnState.UNKNOWN,
    NetworkNotVpnState.NOT_VPN -> ""
}
