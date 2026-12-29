package app.linkpoint.quest.network

/**
 * M6 step 977 — the network
 * domains state contract,
 * pure decision half
 * (docs/M6-NETWORK-DOMAINS-STATE.md).
 *
 * Steps 968-976 read
 * LinkProperties field by
 * field; whether the link
 * carries DNS search domains
 * was still unread — nothing
 * read domains (grep
 * confirmed, case-insensitive).
 * It matters beside the
 * interface name word: search
 * domains say the network
 * handed out DHCP-provided
 * suffixes for short-name
 * resolution, while their
 * absence is the ordinary
 * case on most home links —
 * either way it explains how
 * name resolution on the link
 * a login is riding is set up
 * when it behaves oddly.
 *
 * Honest shape, mirroring the
 * interface name step: only
 * presence is read, never the
 * domains string itself
 * (reduced to a boolean at the
 * read site; the domains are
 * never stored, shown or
 * logged). Presence is
 * non-null alone, as in the
 * prior steps — a blank
 * string, if the platform ever
 * reported one, still counts
 * present, since
 * second-guessing the string
 * would mean reading it.
 * Neither state is distinctive
 * enough to speak in-world:
 * present is ordinary
 * DHCP-provided search domains
 * and absent is ordinary none
 * — neither is a fault, so
 * both stay silent and only
 * the flat status names the
 * state, beside network
 * interface. No read is
 * unknown, never read as
 * absent. The shell never
 * changes domains and never
 * refuses a login over this
 * word. No receiver: the read
 * lands at create and on
 * resume. Reading rides step
 * 923's ACCESS_NETWORK_STATE;
 * the manifest is untouched.
 * The method is confirmed via
 * javap in android-34 (String,
 * nullable).
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** The link's search domains, as classified. */
enum class NetworkDomainsState {
    /** No read has landed, or it carried no answer. */
    UNKNOWN,

    /** Search domains present: ordinary, silent. */
    PRESENT,

    /** No search domains: ordinary none, silent. */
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
fun networkDomainsState(
    rawPresent: Boolean?,
): NetworkDomainsState = when (rawPresent) {
    true -> NetworkDomainsState.PRESENT
    false -> NetworkDomainsState.ABSENT
    null -> NetworkDomainsState.UNKNOWN
}

/**
 * Whether the state earns the
 * in-world word: never — both
 * present (ordinary
 * DHCP-provided search
 * domains) and absent
 * (ordinary none) are
 * unremarkable, and unknown
 * must not guess.
 */
fun networkDomainsIsNoted(
    state: NetworkDomainsState,
): Boolean = false

/** The flat status word, always shown. */
fun networkDomainsStatusWord(
    state: NetworkDomainsState,
): String = when (state) {
    NetworkDomainsState.UNKNOWN -> "unknown"
    NetworkDomainsState.PRESENT -> "domains present"
    NetworkDomainsState.ABSENT -> "no domains"
}

/**
 * The in-world suffix: no state
 * speaks — both are ordinary.
 */
fun networkDomainsLoopLine(
    state: NetworkDomainsState,
): String = when (state) {
    NetworkDomainsState.UNKNOWN,
    NetworkDomainsState.PRESENT,
    NetworkDomainsState.ABSENT -> ""
}
