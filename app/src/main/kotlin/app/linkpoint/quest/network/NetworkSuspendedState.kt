package app.linkpoint.quest.network

/**
 * M6 step 948 — the network
 * suspended state contract, pure
 * decision half
 * (docs/M6-NETWORK-SUSPENDED-STATE.md).
 *
 * Steps 921–947 claimed the system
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
 * VPN, captive portal. Whether
 * the active network is suspended
 * was still unclaimed: nothing
 * read the active network's
 * capabilities for
 * NET_CAPABILITY_NOT_SUSPENDED
 * (surveyed by grep). A suspended
 * network stalls grid traffic
 * despite a joined, validated
 * network, and the shell had no
 * word for the stall. It is
 * distinct from its neighbours:
 * connectivity (923) is whether a
 * validated network exists at all;
 * metered network (945) is what
 * the link costs; VPN (946) is a
 * tunnel over the link; captive
 * portal (947) is a sign-in page
 * intercepting traffic; Wi-Fi
 * state is the radio; data saver
 * (931) is restraint policy.
 *
 * The state surfaces, never
 * gates: the flat status line
 * always names it beside captive
 * portal, and the in-world line
 * speaks only while the network
 * is suspended. The shell never
 * changes network settings and
 * never refuses a login over this
 * word. No receiver: the family's
 * only public broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and is not a
 * suspended-network signal, so
 * the read lands at create and on
 * resume, like captive portal
 * (947). Reading rides the
 * ACCESS_NETWORK_STATE permission
 * step 923 already declared, so
 * the manifest is untouched.
 *
 * An unread state (a refused
 * read, no active network, or no
 * capabilities to classify) reads
 * unknown and never alarms.
 * Unknown is not not-suspended.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The active network's suspension, as the shell classifies it. */
enum class NetworkSuspendedState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** hasCapability(NET_CAPABILITY_NOT_SUSPENDED) is false: traffic stalls. */
    SUSPENDED,

    /** hasCapability(NET_CAPABILITY_NOT_SUSPENDED): the network is not suspended. */
    NOT_SUSPENDED,
}

/**
 * Classify one platform read of
 * the active network's
 * capabilities. The raw answer
 * is the NOT_SUSPENDED
 * capability itself, inverted
 * here so the suspended case
 * names itself: true is
 * NOT_SUSPENDED, false is
 * SUSPENDED. It arrives as a
 * Boolean so this half stays
 * pure; null for a refused read,
 * no active network, or missing
 * capabilities — none of which
 * can name a suspension — is
 * UNKNOWN, never guessed at.
 * Confirmed in the android-34
 * jar via javap:
 * NetworkCapabilities
 * .hasCapability(int) and
 * NET_CAPABILITY_NOT_SUSPENDED,
 * and ConnectivityManager
 * .getNetworkCapabilities(Network).
 */
fun networkSuspendedState(
    rawNotSuspended: Boolean?,
): NetworkSuspendedState = when (rawNotSuspended) {
    true -> NetworkSuspendedState.NOT_SUSPENDED
    false -> NetworkSuspendedState.SUSPENDED
    null -> NetworkSuspendedState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun networkSuspendedIsWarning(
    state: NetworkSuspendedState,
): Boolean =
    state == NetworkSuspendedState.SUSPENDED

/**
 * The flat status line's
 * network-suspended word, always shown.
 */
fun networkSuspendedStatusWord(
    state: NetworkSuspendedState,
): String = when (state) {
    NetworkSuspendedState.UNKNOWN -> "unknown"
    NetworkSuspendedState.SUSPENDED -> "suspended"
    NetworkSuspendedState.NOT_SUSPENDED -> "not suspended"
}

/**
 * The in-world status suffix:
 * only a suspended network
 * speaks. NOT_SUSPENDED and
 * UNKNOWN say nothing.
 */
fun networkSuspendedLoopLine(
    state: NetworkSuspendedState,
): String = when (state) {
    NetworkSuspendedState.SUSPENDED ->
        " — NETWORK SUSPENDED"
    NetworkSuspendedState.UNKNOWN,
    NetworkSuspendedState.NOT_SUSPENDED -> ""
}
