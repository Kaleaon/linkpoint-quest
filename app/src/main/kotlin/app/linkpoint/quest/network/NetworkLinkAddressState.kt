package app.linkpoint.quest.network

/**
 * M6 step 973 — the network
 * link-address state contract,
 * pure decision half
 * (docs/M6-NETWORK-LINK-ADDRESS-STATE.md).
 *
 * Step 972 claimed the default
 * route off LinkProperties;
 * whether the link carries any
 * address at all was still
 * unread — nothing called
 * getLinkAddresses (grep
 * confirmed). It matters beside
 * steps 969-972: a link with
 * DNS, a default route and an
 * internet capability but no
 * assigned address cannot send
 * login or caps traffic at all.
 *
 * Honest shape, mirroring the
 * warning steps: only the count
 * of addresses is read, never
 * any address itself (the list
 * is reduced to its size at the
 * read site and never kept).
 * No address warns in-world;
 * having one is ordinary and
 * silent. No read is unknown,
 * never read as missing. The
 * flat status always names the
 * state beside network default
 * route. The shell never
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

/** The active network's link addresses, as classified. */
enum class NetworkLinkAddressState {
    /** No read has landed, or it carried no answer. */
    UNKNOWN,

    /** At least one address assigned: ordinary, silent. */
    HAS_ADDRESS,

    /** No address assigned on the link: warns. */
    NO_ADDRESS,
}

/**
 * Classify one platform read.
 * A positive count is
 * HAS_ADDRESS, zero NO_ADDRESS;
 * null (refused read, no active
 * network, no link properties)
 * or a negative count is
 * UNKNOWN, never guessed at.
 */
fun networkLinkAddressState(
    rawAddressCount: Int?,
): NetworkLinkAddressState = when {
    rawAddressCount == null -> NetworkLinkAddressState.UNKNOWN
    rawAddressCount > 0 -> NetworkLinkAddressState.HAS_ADDRESS
    rawAddressCount == 0 -> NetworkLinkAddressState.NO_ADDRESS
    else -> NetworkLinkAddressState.UNKNOWN
}

/**
 * Whether the state earns the
 * in-world word: a warning —
 * only a missing address
 * speaks; present and unknown
 * are silent.
 */
fun networkLinkAddressIsWarning(
    state: NetworkLinkAddressState,
): Boolean =
    state == NetworkLinkAddressState.NO_ADDRESS

/** The flat status word, always shown. */
fun networkLinkAddressStatusWord(
    state: NetworkLinkAddressState,
): String = when (state) {
    NetworkLinkAddressState.UNKNOWN -> "unknown"
    NetworkLinkAddressState.HAS_ADDRESS ->
        "address assigned"
    NetworkLinkAddressState.NO_ADDRESS ->
        "no address assigned"
}

/**
 * The in-world suffix: only a
 * missing address speaks, as a
 * warning.
 */
fun networkLinkAddressLoopLine(
    state: NetworkLinkAddressState,
): String = when (state) {
    NetworkLinkAddressState.NO_ADDRESS ->
        " — NETWORK NO ADDRESS"
    NetworkLinkAddressState.UNKNOWN,
    NetworkLinkAddressState.HAS_ADDRESS -> ""
}
