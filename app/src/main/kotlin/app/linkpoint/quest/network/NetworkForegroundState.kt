package app.linkpoint.quest.network

/**
 * M6 step 952 — the network
 * foreground state contract, pure
 * decision half
 * (docs/M6-NETWORK-FOREGROUND-STATE.md).
 *
 * Steps 921–951 claimed the system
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
 * network trusted.
 * Whether the active network is
 * available for foreground use
 * was still unclaimed: nothing
 * read the active network's
 * capabilities for
 * NET_CAPABILITY_FOREGROUND
 * (surveyed by grep; the media
 * WebView foreground hits are a
 * drawable, not this).
 * A network without the
 * foreground capability is not
 * available for foreground use —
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
 * for the link;
 * Wi-Fi state is the radio; data
 * saver (931) is restraint policy.
 *
 * The state surfaces, never
 * gates: the flat status line
 * always names it beside network
 * trusted, and the in-world
 * line speaks only while the
 * network is not foreground. The
 * shell never changes network
 * settings and never refuses a
 * login over this word. No
 * receiver: the family's only
 * public broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and is not a
 * foreground-network signal, so
 * the read lands at create and
 * on resume, like network
 * trusted (951). Reading rides
 * the ACCESS_NETWORK_STATE
 * permission step 923 already
 * declared, so the manifest is
 * untouched.
 *
 * An unread state (a refused
 * read, no active network, or no
 * capabilities to classify) reads
 * unknown and never alarms.
 * Unknown is not foreground.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The active network's foreground availability, as the shell classifies it. */
enum class NetworkForegroundState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** hasCapability(NET_CAPABILITY_FOREGROUND): available for foreground use. */
    FOREGROUND,

    /** hasCapability(NET_CAPABILITY_FOREGROUND) is false: not foreground. */
    NOT_FOREGROUND,
}

/**
 * Classify one platform read of
 * the active network's
 * capabilities. The raw answer
 * is the FOREGROUND capability
 * itself: true is FOREGROUND,
 * false is NOT_FOREGROUND. It
 * arrives as a Boolean so this
 * half stays pure; null for a
 * refused read, no active
 * network, or missing
 * capabilities — none of which
 * can name a foreground verdict
 * — is
 * UNKNOWN, never guessed at.
 * Confirmed in the android-34
 * jar via javap:
 * NetworkCapabilities
 * .hasCapability(int) and
 * NET_CAPABILITY_FOREGROUND = 19,
 * and ConnectivityManager
 * .getNetworkCapabilities(Network).
 */
fun networkForegroundState(
    rawForeground: Boolean?,
): NetworkForegroundState = when (rawForeground) {
    true -> NetworkForegroundState.FOREGROUND
    false -> NetworkForegroundState.NOT_FOREGROUND
    null -> NetworkForegroundState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun networkForegroundIsWarning(
    state: NetworkForegroundState,
): Boolean =
    state == NetworkForegroundState.NOT_FOREGROUND

/**
 * The flat status line's
 * network-foreground word, always shown.
 */
fun networkForegroundStatusWord(
    state: NetworkForegroundState,
): String = when (state) {
    NetworkForegroundState.UNKNOWN -> "unknown"
    NetworkForegroundState.FOREGROUND -> "foreground"
    NetworkForegroundState.NOT_FOREGROUND -> "not foreground"
}

/**
 * The in-world status suffix:
 * only a not-foreground network
 * speaks. FOREGROUND and UNKNOWN
 * say nothing.
 */
fun networkForegroundLoopLine(
    state: NetworkForegroundState,
): String = when (state) {
    NetworkForegroundState.NOT_FOREGROUND ->
        " — NETWORK NOT FOREGROUND"
    NetworkForegroundState.UNKNOWN,
    NetworkForegroundState.FOREGROUND -> ""
}
