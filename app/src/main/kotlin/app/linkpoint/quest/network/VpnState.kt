package app.linkpoint.quest.network

/**
 * M6 step 946 — the VPN network
 * state contract, pure decision
 * half (docs/M6-VPN-STATE.md).
 *
 * Steps 921–945 claimed the system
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
 * stream mute, metered network.
 * Whether the active network runs
 * over a VPN was still unclaimed:
 * nothing read the active
 * network's capabilities for
 * TRANSPORT_VPN (surveyed by
 * grep: no VPN, Vpn,
 * TRANSPORT_VPN or hasTransport
 * anywhere in the shell, tools or
 * docs). A VPN tunnel reroutes
 * every grid connection this shell
 * makes — extra latency, a far
 * exit node, a login that fails
 * from an unexpected address —
 * and the shell had no word for
 * the tunnel. It is distinct from
 * its neighbours: connectivity
 * (923) is whether a validated
 * network exists at all; metered
 * network (945) is what the link
 * costs, which a tunnel neither
 * implies nor removes; Wi-Fi
 * state is the radio under the
 * tunnel; data saver (931) is
 * restraint policy.
 *
 * The state surfaces, never
 * gates: the flat status line
 * always names it beside metered
 * network, and the in-world line
 * speaks only while a VPN is
 * active. The shell never starts,
 * stops or reconfigures a VPN and
 * never refuses a login over this
 * word — the tunnel is the
 * wearer's choice. No receiver:
 * the family's only public
 * broadcast, CONNECTIVITY_ACTION,
 * is deprecated and is not a VPN
 * signal, so the read lands at
 * create and on resume, like
 * metered network (945). Reading
 * rides the ACCESS_NETWORK_STATE
 * permission step 923 already
 * declared, so the manifest is
 * untouched.
 *
 * An unread state (a refused
 * read, no active network, or no
 * capabilities to classify) reads
 * unknown and never alarms.
 * Unknown is not inactive.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The active network's VPN transport, as the shell classifies it. */
enum class VpnState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** hasTransport(TRANSPORT_VPN): traffic rides a tunnel. */
    ACTIVE,

    /** The active network carries no VPN transport. */
    INACTIVE,
}

/**
 * Classify one platform read of
 * the active network's
 * capabilities. The raw answer
 * arrives as a Boolean so this
 * half stays pure; null for a
 * refused read, no active
 * network, or missing
 * capabilities — none of which
 * can name a tunnel — is
 * UNKNOWN, never guessed at.
 * Confirmed in the android-34
 * jar via javap:
 * NetworkCapabilities
 * .hasTransport(int) and
 * TRANSPORT_VPN, and
 * ConnectivityManager
 * .getNetworkCapabilities(Network).
 */
fun vpnState(
    rawVpn: Boolean?,
): VpnState = when (rawVpn) {
    true -> VpnState.ACTIVE
    false -> VpnState.INACTIVE
    null -> VpnState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun vpnIsWarning(
    state: VpnState,
): Boolean =
    state == VpnState.ACTIVE

/**
 * The flat status line's
 * VPN word, always shown.
 */
fun vpnStatusWord(
    state: VpnState,
): String = when (state) {
    VpnState.UNKNOWN -> "unknown"
    VpnState.ACTIVE -> "active"
    VpnState.INACTIVE -> "inactive"
}

/**
 * The in-world status suffix:
 * only an active VPN speaks.
 * INACTIVE and UNKNOWN say
 * nothing.
 */
fun vpnLoopLine(
    state: VpnState,
): String = when (state) {
    VpnState.ACTIVE ->
        " — VPN ACTIVE"
    VpnState.UNKNOWN,
    VpnState.INACTIVE -> ""
}
