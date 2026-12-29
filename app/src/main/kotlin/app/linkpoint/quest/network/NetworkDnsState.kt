package app.linkpoint.quest.network

/**
 * M6 step 969 — the network DNS
 * state contract, pure decision
 * half (docs/M6-NETWORK-DNS-STATE.md).
 *
 * Step 968 claimed the link MTU
 * off LinkProperties; its DNS
 * server list was still unread —
 * nothing called getDnsServers
 * (grep confirmed). A network
 * with no DNS servers can carry
 * traffic yet never resolve the
 * grid's hostnames, so login
 * fails for a reason signal,
 * estimates and MTU all miss;
 * an empty list names it.
 *
 * Honest shape, mirroring 968:
 * only the count is read, never
 * an address, and the count is
 * never shown. Presence is
 * ordinary and silent; only an
 * empty list warns in-world;
 * no read is unknown, never
 * no-DNS. The flat status always
 * names the state beside network
 * mtu. Distinct from captive
 * portal (947, a sign-in wall)
 * and internet (953, capability).
 * The shell never changes DNS
 * settings and never refuses a
 * login over this word. No
 * receiver: the read lands at
 * create and on resume. Reading
 * rides step 923's
 * ACCESS_NETWORK_STATE; the
 * manifest is untouched. The
 * method is confirmed via javap
 * in android-34. Unknown is not
 * no-DNS and never alarms.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** The active network's DNS, as classified. */
enum class NetworkDnsState {
    /** No read has landed, or it carried no list. */
    UNKNOWN,

    /** The list is empty: hostnames will not resolve. */
    NO_DNS,

    /** At least one server: ordinary, silent. */
    HAS_DNS,
}

/**
 * Classify one platform read by
 * server count alone. Zero is
 * NO_DNS, one or more HAS_DNS;
 * null (refused read, no active
 * network, no link properties)
 * and any negative count are
 * UNKNOWN, never guessed at.
 */
fun networkDnsState(
    rawDnsServerCount: Int?,
): NetworkDnsState = when {
    rawDnsServerCount == null ||
        rawDnsServerCount < 0 ->
        NetworkDnsState.UNKNOWN
    rawDnsServerCount == 0 ->
        NetworkDnsState.NO_DNS
    else -> NetworkDnsState.HAS_DNS
}

/**
 * Whether the state earns the
 * in-world word: only an empty
 * DNS list speaks; ordinary and
 * unknown are silent.
 */
fun networkDnsIsWarning(
    state: NetworkDnsState,
): Boolean =
    state == NetworkDnsState.NO_DNS

/** The flat status word, always shown. */
fun networkDnsStatusWord(
    state: NetworkDnsState,
): String = when (state) {
    NetworkDnsState.UNKNOWN -> "unknown"
    NetworkDnsState.NO_DNS -> "no dns"
    NetworkDnsState.HAS_DNS ->
        "dns ok"
}

/**
 * The in-world suffix: only an
 * empty DNS list speaks.
 */
fun networkDnsLoopLine(
    state: NetworkDnsState,
): String = when (state) {
    NetworkDnsState.NO_DNS ->
        " — NETWORK NO DNS"
    NetworkDnsState.UNKNOWN,
    NetworkDnsState.HAS_DNS -> ""
}
