package app.linkpoint.quest.network

/**
 * M6 step 949 — the network
 * congested state contract, pure
 * decision half
 * (docs/M6-NETWORK-CONGESTED-STATE.md).
 *
 * Steps 921–948 claimed the system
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
network suspended. Whether
 * the active network is congested
 * was still unclaimed: nothing
 * read the active network's
 * capabilities for
 * NET_CAPABILITY_NOT_CONGESTED
 * (surveyed by grep). A congested
 * network delays grid traffic
 * despite a joined, validated
 * network, and the shell had no
 * word for the lag. It is
 * distinct from its neighbours:
 * connectivity (923) is whether a
 * validated network exists at all;
 * metered network (945) is what
 * the link costs; VPN (946) is a
 * tunnel over the link; captive
 * portal (947) is a sign-in page
 * intercepting traffic;
 * network suspended (948) is
 * traffic stalled outright; Wi-Fi
 * state is the radio; data saver
 * (931) is restraint policy.
 *
 * The state surfaces, never
 * gates: the flat status line
 * always names it beside network
 * suspended, and the in-world line
 * speaks only while the network
 * is congested. The shell never
 * changes network settings and
 * never refuses a login over this
 * word. No receiver: the family's
 * only public broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and is not a
 * congested-network signal, so
 * the read lands at create and on
 * resume, like network
 * suspended (948). Reading rides the
 * ACCESS_NETWORK_STATE permission
 * step 923 already declared, so
 * the manifest is untouched.
 *
 * An unread state (a refused
 * read, no active network, or no
 * capabilities to classify) reads
 * unknown and never alarms.
 * Unknown is not not-congested.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The active network's congestion, as the shell classifies it. */
enum class NetworkCongestedState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** hasCapability(NET_CAPABILITY_NOT_CONGESTED) is false: traffic is delayed. */
    CONGESTED,

    /** hasCapability(NET_CAPABILITY_NOT_CONGESTED): the network is not congested. */
    NOT_CONGESTED,
}

/**
 * Classify one platform read of
 * the active network's
 * capabilities. The raw answer
 * is the NOT_CONGESTED
 * capability itself, inverted
 * here so the congested case
 * names itself: true is
 * NOT_CONGESTED, false is
 * CONGESTED. It arrives as a
 * Boolean so this half stays
 * pure; null for a refused read,
 * no active network, or missing
 * capabilities — none of which
 * can name a congestion — is
 * UNKNOWN, never guessed at.
 * Confirmed in the android-34
 * jar via javap:
 * NetworkCapabilities
 * .hasCapability(int) and
 * NET_CAPABILITY_NOT_CONGESTED,
 * and ConnectivityManager
 * .getNetworkCapabilities(Network).
 */
fun networkCongestedState(
    rawNotCongested: Boolean?,
): NetworkCongestedState = when (rawNotCongested) {
    true -> NetworkCongestedState.NOT_CONGESTED
    false -> NetworkCongestedState.CONGESTED
    null -> NetworkCongestedState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun networkCongestedIsWarning(
    state: NetworkCongestedState,
): Boolean =
    state == NetworkCongestedState.CONGESTED

/**
 * The flat status line's
 * network-congested word, always shown.
 */
fun networkCongestedStatusWord(
    state: NetworkCongestedState,
): String = when (state) {
    NetworkCongestedState.UNKNOWN -> "unknown"
    NetworkCongestedState.CONGESTED -> "congested"
    NetworkCongestedState.NOT_CONGESTED -> "not congested"
}

/**
 * The in-world status suffix:
 * only a congested network
 * speaks. NOT_CONGESTED and
 * UNKNOWN say nothing.
 */
fun networkCongestedLoopLine(
    state: NetworkCongestedState,
): String = when (state) {
    NetworkCongestedState.CONGESTED ->
        " — NETWORK CONGESTED"
    NetworkCongestedState.UNKNOWN,
    NetworkCongestedState.NOT_CONGESTED -> ""
}
