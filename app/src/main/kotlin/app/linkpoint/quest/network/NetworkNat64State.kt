package app.linkpoint.quest.network

/**
 * M6 step 974 — the network
 * NAT64 state contract, pure
 * decision half
 * (docs/M6-NETWORK-NAT64-STATE.md).
 *
 * Steps 968-973 read
 * LinkProperties field by
 * field; whether the link
 * advertises a NAT64 prefix
 * was still unread — nothing
 * called getNat64Prefix (grep
 * confirmed; the only NAT64
 * mentions were this VM's
 * egress). It matters beside
 * the link-address word: on an
 * IPv6-only network the NAT64
 * prefix is how IPv4-only grid
 * endpoints stay reachable at
 * all, so its presence explains
 * a working login on a link
 * with no IPv4 address.
 *
 * Honest shape, mirroring the
 * private-DNS step: only
 * presence is read, never the
 * prefix itself (reduced to a
 * boolean at the read site).
 * Present earns a positive
 * in-world note; absent is
 * ordinary on IPv4 networks
 * and silent — absence is not
 * a fault. No read is unknown,
 * never read as absent. The
 * flat status always names the
 * state beside network link
 * address. The shell never
 * changes addressing and never
 * refuses a login over this
 * word. No receiver: the read
 * lands at create and on
 * resume. Reading rides step
 * 923's ACCESS_NETWORK_STATE;
 * the manifest is untouched.
 * The method is confirmed via
 * javap in android-34.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** The link's NAT64 prefix, as classified. */
enum class NetworkNat64State {
    /** No read has landed, or it carried no answer. */
    UNKNOWN,

    /** A NAT64 prefix is advertised: noted, not a fault. */
    PRESENT,

    /** No NAT64 prefix: ordinary on IPv4 links, silent. */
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
fun networkNat64State(
    rawPresent: Boolean?,
): NetworkNat64State = when (rawPresent) {
    true -> NetworkNat64State.PRESENT
    false -> NetworkNat64State.ABSENT
    null -> NetworkNat64State.UNKNOWN
}

/**
 * Whether the state earns the
 * in-world word: a note —
 * only a present prefix
 * speaks; absent and unknown
 * are silent.
 */
fun networkNat64IsNoted(
    state: NetworkNat64State,
): Boolean =
    state == NetworkNat64State.PRESENT

/** The flat status word, always shown. */
fun networkNat64StatusWord(
    state: NetworkNat64State,
): String = when (state) {
    NetworkNat64State.UNKNOWN -> "unknown"
    NetworkNat64State.PRESENT -> "nat64 prefix present"
    NetworkNat64State.ABSENT -> "no nat64 prefix"
}

/**
 * The in-world suffix: only a
 * present prefix speaks, as a
 * note.
 */
fun networkNat64LoopLine(
    state: NetworkNat64State,
): String = when (state) {
    NetworkNat64State.PRESENT ->
        " — NETWORK NAT64"
    NetworkNat64State.UNKNOWN,
    NetworkNat64State.ABSENT -> ""
}
