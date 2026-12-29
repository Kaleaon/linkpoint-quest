package app.linkpoint.quest.network

/**
 * M6 step 976 — the network
 * interface name state
 * contract, pure decision half
 * (docs/M6-NETWORK-INTERFACE-NAME-STATE.md).
 *
 * Steps 968-975 read
 * LinkProperties field by
 * field; whether the link
 * names its interface was
 * still unread — nothing read
 * interfaceName (grep
 * confirmed, case-insensitive).
 * It matters beside the DHCP
 * server word: a named
 * interface says the link is
 * bound to a real device
 * interface, while its absence
 * points at a virtual link
 * (VPN, tether or emulator
 * style) — either way it
 * explains what kind of link
 * a login is riding when it
 * behaves oddly.
 *
 * Honest shape, mirroring the
 * DHCP server step: only
 * presence is read, never the
 * interface name itself
 * (reduced to a boolean at the
 * read site; the name is never
 * stored, shown or logged).
 * Presence is non-null alone,
 * as in the prior steps — a
 * blank name, if the platform
 * ever reported one, still
 * counts present, since
 * second-guessing the string
 * would mean reading it.
 * Neither state is distinctive
 * enough to speak in-world:
 * present is the ordinary
 * device-interface default and
 * absent is ordinary for a
 * virtual link — neither is a
 * fault, so both stay silent
 * and only the flat status
 * names the state, beside
 * network dhcp server. No read
 * is unknown, never read as
 * absent. The shell never
 * changes interfaces and never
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

/** The link's interface name, as classified. */
enum class NetworkInterfaceNameState {
    /** No read has landed, or it carried no answer. */
    UNKNOWN,

    /** An interface is named: ordinary, silent. */
    PRESENT,

    /** No interface named: ordinary virtual link, silent. */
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
fun networkInterfaceNameState(
    rawPresent: Boolean?,
): NetworkInterfaceNameState = when (rawPresent) {
    true -> NetworkInterfaceNameState.PRESENT
    false -> NetworkInterfaceNameState.ABSENT
    null -> NetworkInterfaceNameState.UNKNOWN
}

/**
 * Whether the state earns the
 * in-world word: never — both
 * present (ordinary device
 * interface) and absent
 * (ordinary virtual link) are
 * unremarkable, and unknown
 * must not guess.
 */
fun networkInterfaceNameIsNoted(
    state: NetworkInterfaceNameState,
): Boolean = false

/** The flat status word, always shown. */
fun networkInterfaceNameStatusWord(
    state: NetworkInterfaceNameState,
): String = when (state) {
    NetworkInterfaceNameState.UNKNOWN -> "unknown"
    NetworkInterfaceNameState.PRESENT -> "interface present"
    NetworkInterfaceNameState.ABSENT -> "no interface"
}

/**
 * The in-world suffix: no state
 * speaks — both are ordinary.
 */
fun networkInterfaceNameLoopLine(
    state: NetworkInterfaceNameState,
): String = when (state) {
    NetworkInterfaceNameState.UNKNOWN,
    NetworkInterfaceNameState.PRESENT,
    NetworkInterfaceNameState.ABSENT -> ""
}
