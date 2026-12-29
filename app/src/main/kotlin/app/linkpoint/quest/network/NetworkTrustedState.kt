package app.linkpoint.quest.network

/**
 * M6 step 951 — the network
 * trusted state contract, pure
 * decision half
 * (docs/M6-NETWORK-TRUSTED-STATE.md).
 *
 * Steps 921–950 claimed the system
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
 * congested, network restricted.
 * Whether the active network is
 * trusted was still unclaimed:
 * nothing read the active
 * network's capabilities for
 * NET_CAPABILITY_TRUSTED
 * (surveyed by grep; the media
 * SSL UNTRUSTED word is a
 * certificate verdict, not this).
 * An untrusted network is a real
 * caution for grid traffic — the
 * platform does not vouch for the
 * link the login and circuit ride
 * — despite a joined, validated
 * network, and the shell had no
 * word for that caution. It is
 * distinct from its neighbours:
 * connectivity (923) is whether a
 * validated network exists at all;
 * metered network (945) is what
 * the link costs; VPN (946) is a
 * tunnel over the link; captive
 * portal (947) is a sign-in page
 * intercepting traffic;
 * network suspended (948) is
 * traffic stalled outright;
 * network congested (949) is
 * traffic delayed by congestion;
 * network restricted (950) is a
 * network not for general use;
 * Wi-Fi state is the radio; data
 * saver (931) is restraint policy.
 *
 * The state surfaces, never
 * gates: the flat status line
 * always names it beside network
 * restricted, and the in-world
 * line speaks only while the
 * network is not trusted. The
 * shell never changes network
 * settings and never refuses a
 * login over this word. No
 * receiver: the family's only
 * public broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and is not a
 * trusted-network signal, so the
 * read lands at create and on
 * resume, like network
 * restricted (950). Reading rides
 * the ACCESS_NETWORK_STATE
 * permission step 923 already
 * declared, so the manifest is
 * untouched.
 *
 * An unread state (a refused
 * read, no active network, or no
 * capabilities to classify) reads
 * unknown and never alarms.
 * Unknown is not trusted.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The active network's trust, as the shell classifies it. */
enum class NetworkTrustedState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** hasCapability(NET_CAPABILITY_TRUSTED): the platform trusts the network. */
    TRUSTED,

    /** hasCapability(NET_CAPABILITY_TRUSTED) is false: not vouched for. */
    NOT_TRUSTED,
}

/**
 * Classify one platform read of
 * the active network's
 * capabilities. The raw answer
 * is the TRUSTED capability
 * itself: true is TRUSTED,
 * false is NOT_TRUSTED. It
 * arrives as a Boolean so this
 * half stays pure; null for a
 * refused read, no active
 * network, or missing
 * capabilities — none of which
 * can name a trust verdict — is
 * UNKNOWN, never guessed at.
 * Confirmed in the android-34
 * jar via javap:
 * NetworkCapabilities
 * .hasCapability(int) and
 * NET_CAPABILITY_TRUSTED = 14,
 * and ConnectivityManager
 * .getNetworkCapabilities(Network).
 */
fun networkTrustedState(
    rawTrusted: Boolean?,
): NetworkTrustedState = when (rawTrusted) {
    true -> NetworkTrustedState.TRUSTED
    false -> NetworkTrustedState.NOT_TRUSTED
    null -> NetworkTrustedState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun networkTrustedIsWarning(
    state: NetworkTrustedState,
): Boolean =
    state == NetworkTrustedState.NOT_TRUSTED

/**
 * The flat status line's
 * network-trusted word, always shown.
 */
fun networkTrustedStatusWord(
    state: NetworkTrustedState,
): String = when (state) {
    NetworkTrustedState.UNKNOWN -> "unknown"
    NetworkTrustedState.TRUSTED -> "trusted"
    NetworkTrustedState.NOT_TRUSTED -> "not trusted"
}

/**
 * The in-world status suffix:
 * only a not-trusted network
 * speaks. TRUSTED and UNKNOWN
 * say nothing.
 */
fun networkTrustedLoopLine(
    state: NetworkTrustedState,
): String = when (state) {
    NetworkTrustedState.NOT_TRUSTED ->
        " — NETWORK NOT TRUSTED"
    NetworkTrustedState.UNKNOWN,
    NetworkTrustedState.TRUSTED -> ""
}
