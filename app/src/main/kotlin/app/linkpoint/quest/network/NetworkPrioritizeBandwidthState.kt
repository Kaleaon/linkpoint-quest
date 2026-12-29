package app.linkpoint.quest.network

/**
 * M6 step 959 — the network
 * prioritize-bandwidth state
 * contract, pure decision half
 * (docs/M6-NETWORK-PRIORITIZE-BANDWIDTH-STATE.md).
 *
 * Steps 921–958 claimed the system
 * contracts around the session —
 * memory trim through network
 * Wi-Fi P2P (957) and network
 * prioritize latency (958).
 * Whether the platform says
 * the active network
 * prioritizes bandwidth
 * was still unclaimed: nothing
 * read the active network's
 * capabilities for
 * NET_CAPABILITY_PRIORITIZE_BANDWIDTH
 * (surveyed by grep; no
 * PRIORITIZE_BANDWIDTH or
 * PrioritizeBandwidth anywhere in
 * the shell, tools or docs).
 * The capability marks a network
 * the platform treats as
 * bandwidth-first rather than
 * latency-first — the trade a
 * VR grid session cares about,
 * since region asset, texture
 * and mesh downloads are large —
 * and the shell had no word
 * for it. Its sibling
 * PRIORITIZE_LATENCY is a
 * different affirmation,
 * claimed by step 958.
 *
 * The honest shape matches
 * steps 956–958: absence of
 * this capability is the NORMAL
 * state of almost every network
 * and does NOT prove the link
 * is slow, narrow or faulty.
 * So absence
 * earns no warning here, ever.
 * The flat status line always
 * names the state beside
 * network prioritize latency,
 * and the
 * in-world line speaks only
 * while the capability is
 * PRESENT, as a positive note
 * (NETWORK PRIORITIZE BANDWIDTH).
 * It is distinct from its
 * neighbours: connectivity
 * (923) is whether a validated
 * network exists; network
 * congested (949) is traffic
 * delayed by congestion, an
 * observed condition, not a
 * priority policy; network
 * internet (953), trusted (951),
 * foreground (952), not-VPN
 * (954), not-metered (955),
 * temporarily-not-metered (956),
 * Wi-Fi P2P (957) and
 * prioritize latency (958) are
 * their own capability words; data
 * saver (931) is restraint
 * policy. The shell never
 * changes network settings,
 * never asks the platform to
 * prioritize anything, and never
 * refuses a login over this
 * word. No receiver: the
 * family's only public
 * broadcast, CONNECTIVITY_ACTION,
 * is deprecated and is not a
 * prioritize-bandwidth signal, so
 * the read lands at create and
 * on resume, like network
 * prioritize latency (958). Reading
 * rides the ACCESS_NETWORK_STATE
 * permission step 923 already
 * declared, so the manifest is
 * untouched. The constant is a
 * compile-time int (35 in the
 * android-34 jar, confirmed via
 * javap beside
 * NetworkCapabilities
 * .hasCapability(int)), so
 * asking an older runtime is
 * safe: it simply answers
 * absent.
 *
 * An unread state (a refused
 * read, no active network, or no
 * capabilities to classify) reads
 * unknown and never alarms.
 * Unknown is not
 * prioritize-bandwidth.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The active network's prioritize-bandwidth affirmation, as classified. */
enum class NetworkPrioritizeBandwidthState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** hasCapability(NET_CAPABILITY_PRIORITIZE_BANDWIDTH): bandwidth-first. */
    PRIORITIZE_BANDWIDTH,

    /**
     * NET_CAPABILITY_PRIORITIZE_BANDWIDTH absent: the
     * ordinary state. It proves nothing wrong with
     * the link and nothing about
 * its speed or capacity.
     */
    NOT_PRIORITIZE_BANDWIDTH,
}

/**
 * Classify one platform read of
 * the active network's
 * capabilities. The raw answer
 * is the PRIORITIZE_BANDWIDTH
 * capability itself: true is
 * PRIORITIZE_BANDWIDTH, false is
 * NOT_PRIORITIZE_BANDWIDTH (the
 * normal state, never a fault
 * verdict). It arrives as a
 * Boolean so this half stays
 * pure; null for a refused
 * read, no active network, or
 * missing capabilities — none
 * of which can name a verdict —
 * is UNKNOWN, never guessed at.
 * Confirmed in the android-34
 * jar via javap:
 * NetworkCapabilities
 * .hasCapability(int) and
 * NET_CAPABILITY_PRIORITIZE_BANDWIDTH
 * = 35, and ConnectivityManager
 * .getNetworkCapabilities(Network).
 */
fun networkPrioritizeBandwidthState(
    rawPrioritizeBandwidth: Boolean?,
): NetworkPrioritizeBandwidthState = when (rawPrioritizeBandwidth) {
    true ->
        NetworkPrioritizeBandwidthState.PRIORITIZE_BANDWIDTH
    false ->
        NetworkPrioritizeBandwidthState.NOT_PRIORITIZE_BANDWIDTH
    null -> NetworkPrioritizeBandwidthState.UNKNOWN
}

/**
 * Whether the state earns the in-world word. This is a
 * positive note, not a warning: only the capability's
 * presence speaks; its absence is ordinary and silent.
 */
fun networkPrioritizeBandwidthIsNoted(
    state: NetworkPrioritizeBandwidthState,
): Boolean =
    state ==
        NetworkPrioritizeBandwidthState.PRIORITIZE_BANDWIDTH

/**
 * The flat status line's
 * network-prioritize-bandwidth word, always shown.
 */
fun networkPrioritizeBandwidthStatusWord(
    state: NetworkPrioritizeBandwidthState,
): String = when (state) {
    NetworkPrioritizeBandwidthState.UNKNOWN -> "unknown"
    NetworkPrioritizeBandwidthState.PRIORITIZE_BANDWIDTH ->
        "prioritize bandwidth"
    NetworkPrioritizeBandwidthState.NOT_PRIORITIZE_BANDWIDTH ->
        "not prioritize bandwidth"
}

/**
 * The in-world status suffix:
 * only a bandwidth-prioritizing
 * network speaks, as a positive
 * note. NOT_PRIORITIZE_BANDWIDTH
 * and UNKNOWN say nothing —
 * absence is the normal state
 * and proves nothing about the
 * link.
 */
fun networkPrioritizeBandwidthLoopLine(
    state: NetworkPrioritizeBandwidthState,
): String = when (state) {
    NetworkPrioritizeBandwidthState.PRIORITIZE_BANDWIDTH ->
        " — NETWORK PRIORITIZE BANDWIDTH"
    NetworkPrioritizeBandwidthState.UNKNOWN,
    NetworkPrioritizeBandwidthState.NOT_PRIORITIZE_BANDWIDTH -> ""
}
