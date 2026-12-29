package app.linkpoint.quest.network

/**
 * M6 step 953 — the network
 * internet state contract, pure
 * decision half
 * (docs/M6-NETWORK-INTERNET-STATE.md).
 *
 * Steps 921–952 claimed the system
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
 * internet.
 * Whether the active network
 * offers internet access
 * was still unclaimed: nothing
 * read the active network's
 * capabilities for
 * NET_CAPABILITY_INTERNET
 * (surveyed by grep; the media
 * WebView internet hits are a
 * drawable, not this).
 * A network without the
 * internet capability is not
 * offers internet access —
 * a real caution for grid
 * traffic the login and circuit
 * ride — despite a joined,
 * validated network, and the
 * shell had no word for that
 * caution. It is distinct from its neighbours:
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
 * network trusted (951) is
 * whether the platform vouches
 * for the link; network
 * internet (952) is foreground
 * availability;
 * Wi-Fi state is the radio; data
 * saver (931) is restraint policy.
 *
 * The state surfaces, never
 * gates: the flat status line
 * always names it beside network
 * internet, and the in-world
 * line speaks only while the
 * network is no internet. The
 * shell never changes network
 * settings and never refuses a
 * login over this word. No
 * receiver: the family's only
 * public broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and is not a
 * internet-network signal, so
 * the read lands at create and
 * on resume, like network
 * internet (952). Reading rides
 * the ACCESS_NETWORK_STATE
 * permission step 923 already
 * declared, so the manifest is
 * untouched.
 *
 * An unread state (a refused
 * read, no active network, or no
 * capabilities to classify) reads
 * unknown and never alarms.
 * Unknown is no internet.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The active network's internet availability, as the shell classifies it. */
enum class NetworkInternetState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** hasCapability(NET_CAPABILITY_INTERNET): offers internet access. */
    HAS_INTERNET,

    /** hasCapability(NET_CAPABILITY_INTERNET) is false: no internet. */
    NO_INTERNET,
}

/**
 * Classify one platform read of
 * the active network's
 * capabilities. The raw answer
 * is the HAS_INTERNET capability
 * itself: true is HAS_INTERNET,
 * false is NO_INTERNET. It
 * arrives as a Boolean so this
 * half stays pure; null for a
 * refused read, no active
 * network, or missing
 * capabilities — none of which
 * can name an internet verdict
 * — is
 * UNKNOWN, never guessed at.
 * Confirmed in the android-34
 * jar via javap:
 * NetworkCapabilities
 * .hasCapability(int) and
 * NET_CAPABILITY_INTERNET = 12,
 * and ConnectivityManager
 * .getNetworkCapabilities(Network).
 */
fun networkInternetState(
    rawInternet: Boolean?,
): NetworkInternetState = when (rawInternet) {
    true -> NetworkInternetState.HAS_INTERNET
    false -> NetworkInternetState.NO_INTERNET
    null -> NetworkInternetState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun networkInternetIsWarning(
    state: NetworkInternetState,
): Boolean =
    state == NetworkInternetState.NO_INTERNET

/**
 * The flat status line's
 * network-internet word, always shown.
 */
fun networkInternetStatusWord(
    state: NetworkInternetState,
): String = when (state) {
    NetworkInternetState.UNKNOWN -> "unknown"
    NetworkInternetState.HAS_INTERNET -> "has internet"
    NetworkInternetState.NO_INTERNET -> "no internet"
}

/**
 * The in-world status suffix:
 * only a no-internet network
 * speaks. HAS_INTERNET and UNKNOWN
 * say nothing.
 */
fun networkInternetLoopLine(
    state: NetworkInternetState,
): String = when (state) {
    NetworkInternetState.NO_INTERNET ->
        " — NETWORK NO INTERNET"
    NetworkInternetState.UNKNOWN,
    NetworkInternetState.HAS_INTERNET -> ""
}
