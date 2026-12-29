package app.linkpoint.quest.network

/**
 * M6 step 955 — the network
 * not-metered state contract,
 * pure decision half
 * (docs/M6-NETWORK-NOT-METERED-STATE.md).
 *
 * Steps 921–954 claimed the system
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
 * network not-VPN. Whether the
 * platform affirms the active
 * network is not metered was
 * still unclaimed: nothing read
 * the active network's
 * capabilities for
 * NET_CAPABILITY_NOT_METERED
 * (surveyed by grep; no
 * NOT_METERED, NotMetered or
 * not-metered anywhere in the
 * shell, tools or docs). The
 * capability's absence is the
 * platform saying this network
 * is metered — a real caution
 * for the grid traffic the login
 * and circuit ride, since a
 * metered link may charge for
 * it — and the shell had no
 * word for that caution on this
 * signal. It is distinct from
 * its neighbours: metered
 * network (945) is the
 * isActiveNetworkMetered read,
 * a different platform signal
 * from this capability
 * affirmation, and the two can
 * be read side by side (the
 * not-VPN step 954 set that
 * precedent against the VPN
 * transport); connectivity
 * (923) is whether a validated
 * network exists at all; VPN
 * (946) and network not-VPN
 * (954) are the tunnel words;
 * captive portal (947) is a
 * sign-in page intercepting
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
 * not VPN, and the in-world
 * line speaks only while the
 * network is metered on this
 * signal. Its in-world word,
 * NETWORK METERED, is worded
 * apart from step 945's METERED
 * NETWORK so the two signals
 * never read as one. The shell
 * never changes network
 * settings and never refuses a
 * login over this word. No
 * receiver: the family's only
 * public broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and is not a
 * not-metered signal, so the
 * read lands at create and on
 * resume, like network not-VPN
 * (954). Reading rides the
 * ACCESS_NETWORK_STATE
 * permission step 923 already
 * declared, so the manifest is
 * untouched.
 *
 * An unread state (a refused
 * read, no active network, or no
 * capabilities to classify) reads
 * unknown and never alarms.
 * Unknown is not not-metered.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The active network's not-metered affirmation, as the shell classifies it. */
enum class NetworkNotMeteredState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** hasCapability(NET_CAPABILITY_NOT_METERED): affirmed not metered. */
    NOT_METERED,

    /** NET_CAPABILITY_NOT_METERED absent: the network is metered. */
    METERED,
}

/**
 * Classify one platform read of
 * the active network's
 * capabilities. The raw answer
 * is the NOT_METERED capability
 * itself: true is NOT_METERED,
 * false is METERED. It arrives
 * as a Boolean so this half
 * stays pure; null for a refused
 * read, no active network, or
 * missing capabilities — none
 * of which can name a metered
 * verdict — is UNKNOWN, never
 * guessed at. Confirmed in the
 * android-34 jar via javap:
 * NetworkCapabilities
 * .hasCapability(int) and
 * NET_CAPABILITY_NOT_METERED
 * = 11, and ConnectivityManager
 * .getNetworkCapabilities(Network).
 */
fun networkNotMeteredState(
    rawNotMetered: Boolean?,
): NetworkNotMeteredState = when (rawNotMetered) {
    true -> NetworkNotMeteredState.NOT_METERED
    false -> NetworkNotMeteredState.METERED
    null -> NetworkNotMeteredState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun networkNotMeteredIsWarning(
    state: NetworkNotMeteredState,
): Boolean =
    state == NetworkNotMeteredState.METERED

/**
 * The flat status line's
 * network-not-metered word, always shown.
 */
fun networkNotMeteredStatusWord(
    state: NetworkNotMeteredState,
): String = when (state) {
    NetworkNotMeteredState.UNKNOWN -> "unknown"
    NetworkNotMeteredState.NOT_METERED -> "not metered"
    NetworkNotMeteredState.METERED -> "metered"
}

/**
 * The in-world status suffix:
 * only a metered network speaks,
 * worded NETWORK METERED apart
 * from step 945's METERED
 * NETWORK. NOT_METERED and
 * UNKNOWN say nothing.
 */
fun networkNotMeteredLoopLine(
    state: NetworkNotMeteredState,
): String = when (state) {
    NetworkNotMeteredState.METERED ->
        " — NETWORK METERED"
    NetworkNotMeteredState.UNKNOWN,
    NetworkNotMeteredState.NOT_METERED -> ""
}
