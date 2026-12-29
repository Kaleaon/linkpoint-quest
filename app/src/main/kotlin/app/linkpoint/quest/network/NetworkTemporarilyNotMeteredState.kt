package app.linkpoint.quest.network

/**
 * M6 step 956 — the network
 * temporarily-not-metered state
 * contract, pure decision half
 * (docs/M6-NETWORK-TEMPORARILY-
 * NOT-METERED-STATE.md).
 *
 * Steps 921–955 claimed the system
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
 * not-metered. Whether the
 * platform says the active
 * network is temporarily not
 * metered was still unclaimed:
 * nothing read the active
 * network's capabilities for
 * NET_CAPABILITY_TEMPORARILY_
 * NOT_METERED (surveyed by grep;
 * no TEMPORARILY_NOT_METERED,
 * TemporarilyNotMetered or
 * temporarily-not-metered
 * anywhere in the shell, tools
 * or docs). The capability marks
 * a network that is normally
 * metered but is, for now, not
 * charging against a meter — a
 * grace window the platform
 * affirms — and the shell had
 * no word for it.
 *
 * The honest shape differs from
 * its neighbours, and the
 * difference is the point:
 * absence of this capability is
 * the NORMAL state of almost
 * every network, and it does
 * NOT prove the network is
 * metered — that verdict is
 * NOT_METERED's job (955), a
 * different capability read side
 * by side. So absence earns no
 * warning here, ever: warning
 * on the ordinary state would
 * cry wolf on every plain home
 * network. The flat status line
 * always names the state beside
 * network not metered, and the
 * in-world line speaks only
 * while the capability is
 * PRESENT, as a positive note
 * (NETWORK TEMPORARILY NOT
 * METERED) — the one moment
 * this signal says something
 * unusual. It is distinct from
 * its neighbours: network
 * not-metered (955) is the
 * standing not-metered
 * affirmation whose absence
 * does mean metered; metered
 * network (945) is the
 * isActiveNetworkMetered read;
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
 * Wi-Fi state is the radio;
 * data saver (931) is restraint
 * policy. The shell never
 * changes network settings and
 * never refuses a login over
 * this word, and never spends
 * the grace window on its own
 * say-so. No receiver: the
 * family's only public
 * broadcast, CONNECTIVITY_
 * ACTION, is deprecated and is
 * not a temporarily-not-metered
 * signal, so the read lands at
 * create and on resume, like
 * network not-metered (955).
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
 * Unknown is not temporarily
 * not metered.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The active network's temporarily-not-metered affirmation, as the shell classifies it. */
enum class NetworkTemporarilyNotMeteredState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** hasCapability(NET_CAPABILITY_TEMPORARILY_NOT_METERED): temporarily not metered. */
    TEMPORARILY_NOT_METERED,

    /**
     * NET_CAPABILITY_TEMPORARILY_NOT_METERED absent: the
     * ordinary state. It does not prove the network is
     * metered; that is NOT_METERED's verdict (955).
     */
    NOT_TEMPORARILY_NOT_METERED,
}

/**
 * Classify one platform read of
 * the active network's
 * capabilities. The raw answer
 * is the TEMPORARILY_NOT_METERED
 * capability itself: true is
 * TEMPORARILY_NOT_METERED, false
 * is NOT_TEMPORARILY_NOT_METERED
 * (the normal state, never a
 * metered verdict). It arrives
 * as a Boolean so this half
 * stays pure; null for a refused
 * read, no active network, or
 * missing capabilities — none
 * of which can name a verdict —
 * is UNKNOWN, never guessed at.
 * Confirmed in the android-34
 * jar via javap:
 * NetworkCapabilities
 * .hasCapability(int) and
 * NET_CAPABILITY_TEMPORARILY_
 * NOT_METERED = 25, and
 * ConnectivityManager
 * .getNetworkCapabilities(Network).
 */
fun networkTemporarilyNotMeteredState(
    rawTemporarilyNotMetered: Boolean?,
): NetworkTemporarilyNotMeteredState = when (rawTemporarilyNotMetered) {
    true -> NetworkTemporarilyNotMeteredState.TEMPORARILY_NOT_METERED
    false -> NetworkTemporarilyNotMeteredState.NOT_TEMPORARILY_NOT_METERED
    null -> NetworkTemporarilyNotMeteredState.UNKNOWN
}

/**
 * Whether the state earns the in-world word. This is a
 * positive note, not a warning: only the capability's
 * presence speaks; its absence is ordinary and silent.
 */
fun networkTemporarilyNotMeteredIsNoted(
    state: NetworkTemporarilyNotMeteredState,
): Boolean =
    state == NetworkTemporarilyNotMeteredState.TEMPORARILY_NOT_METERED

/**
 * The flat status line's
 * network-temporarily-not-metered word, always shown.
 */
fun networkTemporarilyNotMeteredStatusWord(
    state: NetworkTemporarilyNotMeteredState,
): String = when (state) {
    NetworkTemporarilyNotMeteredState.UNKNOWN -> "unknown"
    NetworkTemporarilyNotMeteredState.TEMPORARILY_NOT_METERED ->
        "temporarily not metered"
    NetworkTemporarilyNotMeteredState.NOT_TEMPORARILY_NOT_METERED ->
        "not temporarily not metered"
}

/**
 * The in-world status suffix:
 * only a temporarily-not-metered
 * network speaks, as a positive
 * note. NOT_TEMPORARILY_NOT_
 * METERED and UNKNOWN say
 * nothing — absence is the
 * normal state and proves
 * nothing about metering.
 */
fun networkTemporarilyNotMeteredLoopLine(
    state: NetworkTemporarilyNotMeteredState,
): String = when (state) {
    NetworkTemporarilyNotMeteredState.TEMPORARILY_NOT_METERED ->
        " — NETWORK TEMPORARILY NOT METERED"
    NetworkTemporarilyNotMeteredState.UNKNOWN,
    NetworkTemporarilyNotMeteredState.NOT_TEMPORARILY_NOT_METERED -> ""
}
