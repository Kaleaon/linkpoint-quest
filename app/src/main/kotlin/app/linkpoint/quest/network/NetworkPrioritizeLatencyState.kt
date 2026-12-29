package app.linkpoint.quest.network

/**
 * M6 step 958 — the network
 * prioritize-latency state
 * contract, pure decision half
 * (docs/M6-NETWORK-PRIORITIZE-LATENCY-STATE.md).
 *
 * Steps 921–957 claimed the system
 * contracts around the session —
 * memory trim through network
 * Wi-Fi P2P (957). Whether the
 * platform says the active
 * network prioritizes latency
 * was still unclaimed: nothing
 * read the active network's
 * capabilities for
 * NET_CAPABILITY_PRIORITIZE_LATENCY
 * (surveyed by grep; no
 * PRIORITIZE_LATENCY or
 * PrioritizeLatency anywhere in
 * the shell, tools or docs).
 * The capability marks a network
 * the platform treats as
 * latency-first rather than
 * bandwidth-first — the trade a
 * VR grid session cares about,
 * since pose and voice traffic
 * is small and time-sensitive —
 * and the shell had no word
 * for it. Its sibling
 * PRIORITIZE_BANDWIDTH is a
 * different affirmation and is
 * not claimed here.
 *
 * The honest shape matches
 * steps 956–957: absence of
 * this capability is the NORMAL
 * state of almost every network
 * and does NOT prove the link
 * is slow or faulty. So absence
 * earns no warning here, ever.
 * The flat status line always
 * names the state beside
 * network wifi p2p, and the
 * in-world line speaks only
 * while the capability is
 * PRESENT, as a positive note
 * (NETWORK PRIORITIZE LATENCY).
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
 * temporarily-not-metered (956)
 * and Wi-Fi P2P (957) are their
 * own capability words; data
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
 * prioritize-latency signal, so
 * the read lands at create and
 * on resume, like network
 * Wi-Fi P2P (957). Reading
 * rides the ACCESS_NETWORK_STATE
 * permission step 923 already
 * declared, so the manifest is
 * untouched. The constant is a
 * compile-time int (34 in the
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
 * prioritize-latency.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The active network's prioritize-latency affirmation, as classified. */
enum class NetworkPrioritizeLatencyState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** hasCapability(NET_CAPABILITY_PRIORITIZE_LATENCY): latency-first. */
    PRIORITIZE_LATENCY,

    /**
     * NET_CAPABILITY_PRIORITIZE_LATENCY absent: the
     * ordinary state. It proves nothing wrong with
     * the link and nothing about its speed.
     */
    NOT_PRIORITIZE_LATENCY,
}

/**
 * Classify one platform read of
 * the active network's
 * capabilities. The raw answer
 * is the PRIORITIZE_LATENCY
 * capability itself: true is
 * PRIORITIZE_LATENCY, false is
 * NOT_PRIORITIZE_LATENCY (the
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
 * NET_CAPABILITY_PRIORITIZE_LATENCY
 * = 34, and ConnectivityManager
 * .getNetworkCapabilities(Network).
 */
fun networkPrioritizeLatencyState(
    rawPrioritizeLatency: Boolean?,
): NetworkPrioritizeLatencyState = when (rawPrioritizeLatency) {
    true ->
        NetworkPrioritizeLatencyState.PRIORITIZE_LATENCY
    false ->
        NetworkPrioritizeLatencyState.NOT_PRIORITIZE_LATENCY
    null -> NetworkPrioritizeLatencyState.UNKNOWN
}

/**
 * Whether the state earns the in-world word. This is a
 * positive note, not a warning: only the capability's
 * presence speaks; its absence is ordinary and silent.
 */
fun networkPrioritizeLatencyIsNoted(
    state: NetworkPrioritizeLatencyState,
): Boolean =
    state ==
        NetworkPrioritizeLatencyState.PRIORITIZE_LATENCY

/**
 * The flat status line's
 * network-prioritize-latency word, always shown.
 */
fun networkPrioritizeLatencyStatusWord(
    state: NetworkPrioritizeLatencyState,
): String = when (state) {
    NetworkPrioritizeLatencyState.UNKNOWN -> "unknown"
    NetworkPrioritizeLatencyState.PRIORITIZE_LATENCY ->
        "prioritize latency"
    NetworkPrioritizeLatencyState.NOT_PRIORITIZE_LATENCY ->
        "not prioritize latency"
}

/**
 * The in-world status suffix:
 * only a latency-prioritizing
 * network speaks, as a positive
 * note. NOT_PRIORITIZE_LATENCY
 * and UNKNOWN say nothing —
 * absence is the normal state
 * and proves nothing about the
 * link.
 */
fun networkPrioritizeLatencyLoopLine(
    state: NetworkPrioritizeLatencyState,
): String = when (state) {
    NetworkPrioritizeLatencyState.PRIORITIZE_LATENCY ->
        " — NETWORK PRIORITIZE LATENCY"
    NetworkPrioritizeLatencyState.UNKNOWN,
    NetworkPrioritizeLatencyState.NOT_PRIORITIZE_LATENCY -> ""
}
