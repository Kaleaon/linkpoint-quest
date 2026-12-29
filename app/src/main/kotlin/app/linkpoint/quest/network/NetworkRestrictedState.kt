package app.linkpoint.quest.network

/**
 * M6 step 950 — the network
 * restricted state contract, pure
 * decision half
 * (docs/M6-NETWORK-RESTRICTED-STATE.md).
 *
 * Steps 921–949 claimed the system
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
 * congested. Whether
 * the active network is restricted
 * was still unclaimed: nothing
 * read the active network's
 * capabilities for
 * NET_CAPABILITY_NOT_RESTRICTED
 * (surveyed by grep). A restricted
 * network is not available for
 * general use — apps should not
 * expect ordinary traffic on it —
 * despite a joined, validated
 * network, and the shell had no
 * word for that refusal. It is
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
 * Wi-Fi
 * state is the radio; data saver
 * (931) is restraint policy.
 *
 * The state surfaces, never
 * gates: the flat status line
 * always names it beside network
 * congested, and the in-world line
 * speaks only while the network
 * is restricted. The shell never
 * changes network settings and
 * never refuses a login over this
 * word. No receiver: the family's
 * only public broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and is not a
 * restricted-network signal, so
 * the read lands at create and on
 * resume, like network
 * congested (949). Reading rides the
 * ACCESS_NETWORK_STATE permission
 * step 923 already declared, so
 * the manifest is untouched.
 *
 * An unread state (a refused
 * read, no active network, or no
 * capabilities to classify) reads
 * unknown and never alarms.
 * Unknown is not not-restricted.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The active network's restriction, as the shell classifies it. */
enum class NetworkRestrictedState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** hasCapability(NET_CAPABILITY_NOT_RESTRICTED) is false: not for general use. */
    RESTRICTED,

    /** hasCapability(NET_CAPABILITY_NOT_RESTRICTED): the network is not restricted. */
    NOT_RESTRICTED,
}

/**
 * Classify one platform read of
 * the active network's
 * capabilities. The raw answer
 * is the NOT_RESTRICTED
 * capability itself, inverted
 * here so the restricted case
 * names itself: true is
 * NOT_RESTRICTED, false is
 * RESTRICTED. It arrives as a
 * Boolean so this half stays
 * pure; null for a refused read,
 * no active network, or missing
 * capabilities — none of which
 * can name a restriction — is
 * UNKNOWN, never guessed at.
 * Confirmed in the android-34
 * jar via javap:
 * NetworkCapabilities
 * .hasCapability(int) and
 * NET_CAPABILITY_NOT_RESTRICTED,
 * and ConnectivityManager
 * .getNetworkCapabilities(Network).
 */
fun networkRestrictedState(
    rawNotRestricted: Boolean?,
): NetworkRestrictedState = when (rawNotRestricted) {
    true -> NetworkRestrictedState.NOT_RESTRICTED
    false -> NetworkRestrictedState.RESTRICTED
    null -> NetworkRestrictedState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun networkRestrictedIsWarning(
    state: NetworkRestrictedState,
): Boolean =
    state == NetworkRestrictedState.RESTRICTED

/**
 * The flat status line's
 * network-restricted word, always shown.
 */
fun networkRestrictedStatusWord(
    state: NetworkRestrictedState,
): String = when (state) {
    NetworkRestrictedState.UNKNOWN -> "unknown"
    NetworkRestrictedState.RESTRICTED -> "restricted"
    NetworkRestrictedState.NOT_RESTRICTED -> "not restricted"
}

/**
 * The in-world status suffix:
 * only a restricted network
 * speaks. NOT_RESTRICTED and
 * UNKNOWN say nothing.
 */
fun networkRestrictedLoopLine(
    state: NetworkRestrictedState,
): String = when (state) {
    NetworkRestrictedState.RESTRICTED ->
        " — NETWORK RESTRICTED"
    NetworkRestrictedState.UNKNOWN,
    NetworkRestrictedState.NOT_RESTRICTED -> ""
}
