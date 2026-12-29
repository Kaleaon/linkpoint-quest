package app.linkpoint.quest.network

/**
 * M6 step 975 — the network
 * DHCP server state contract,
 * pure decision half
 * (docs/M6-NETWORK-DHCP-SERVER-STATE.md).
 *
 * Steps 968-974 read
 * LinkProperties field by
 * field; whether the link
 * names a DHCP server was
 * still unread — nothing read
 * dhcpServerAddress (grep
 * confirmed, case-insensitive).
 * It matters beside the NAT64
 * word: a named DHCP server
 * says the IPv4 addressing was
 * assigned dynamically, while
 * its absence beside a working
 * IPv4 address points at
 * static addressing — either
 * way it explains how the
 * link got its address when a
 * login behaves oddly.
 *
 * Honest shape, mirroring the
 * NAT64 step: only presence is
 * read, never the server
 * address itself (reduced to
 * a boolean at the read site;
 * the address is never stored,
 * shown or logged). Unlike
 * NAT64 or private DNS,
 * neither state is distinctive
 * enough to speak in-world:
 * present is the ordinary
 * home-Wi-Fi default and
 * absent is ordinary static
 * addressing (or an IPv6-only
 * link) — neither is a fault,
 * so both stay silent and only
 * the flat status names the
 * state, beside network nat64.
 * No read is unknown, never
 * read as absent. The shell
 * never changes addressing and
 * never refuses a login over
 * this word. No receiver: the
 * read lands at create and on
 * resume. Reading rides step
 * 923's ACCESS_NETWORK_STATE;
 * the manifest is untouched.
 * The method is confirmed via
 * javap in android-34
 * (Inet4Address, nullable).
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** The link's DHCP server, as classified. */
enum class NetworkDhcpServerState {
    /** No read has landed, or it carried no answer. */
    UNKNOWN,

    /** A DHCP server is named: ordinary, silent. */
    PRESENT,

    /** No DHCP server: ordinary static addressing, silent. */
    ABSENT,
}

/**
 * Classify one platform read.
 * True is PRESENT, false
 * ABSENT; null (refused read,
 * no active network, no link
 * properties) is UNKNOWN,
 * never guessed at.
 */
fun networkDhcpServerState(
    rawPresent: Boolean?,
): NetworkDhcpServerState = when (rawPresent) {
    true -> NetworkDhcpServerState.PRESENT
    false -> NetworkDhcpServerState.ABSENT
    null -> NetworkDhcpServerState.UNKNOWN
}

/**
 * Whether the state earns the
 * in-world word: never — both
 * present (ordinary DHCP) and
 * absent (ordinary static
 * addressing) are unremarkable,
 * and unknown must not guess.
 */
fun networkDhcpServerIsNoted(
    state: NetworkDhcpServerState,
): Boolean = false

/** The flat status word, always shown. */
fun networkDhcpServerStatusWord(
    state: NetworkDhcpServerState,
): String = when (state) {
    NetworkDhcpServerState.UNKNOWN -> "unknown"
    NetworkDhcpServerState.PRESENT -> "dhcp server present"
    NetworkDhcpServerState.ABSENT -> "no dhcp server"
}

/**
 * The in-world suffix: no state
 * speaks — both are ordinary.
 */
fun networkDhcpServerLoopLine(
    state: NetworkDhcpServerState,
): String = when (state) {
    NetworkDhcpServerState.UNKNOWN,
    NetworkDhcpServerState.PRESENT,
    NetworkDhcpServerState.ABSENT -> ""
}
