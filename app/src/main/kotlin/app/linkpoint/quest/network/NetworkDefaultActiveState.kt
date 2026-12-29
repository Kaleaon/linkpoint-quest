package app.linkpoint.quest.network

/**
 * M6 step 979 — the network
 * default-active state
 * contract, pure decision
 * half
 * (docs/M6-NETWORK-DEFAULT-ACTIVE-STATE.md).
 *
 * Steps 968-978 read
 * LinkProperties field by
 * field; whether the default
 * network itself is active
 * was still unread — nothing
 * read isDefaultNetworkActive
 * (grep confirmed,
 * case-insensitive). It
 * matters beside the
 * wake-on-LAN word: a default
 * network that exists but is
 * not active explains a login
 * that stalls despite a
 * present link, while active
 * is the ordinary case on a
 * working Wi-Fi link — either
 * way it explains how the
 * link a login is riding is
 * behaving right now.
 *
 * Honest shape, mirroring the
 * wake-on-LAN step: only the
 * boolean is read. The method
 * arrived in API 21, below
 * the shell's minSdk 29, so
 * no guard is needed.
 * Neither state is distinctive
 * enough to speak in-world:
 * active is an ordinary
 * working link and inactive
 * can be ordinary platform
 * power management — neither
 * is a fault on its own, so
 * both stay silent and only
 * the flat status names the
 * state, beside network wake
 * on lan. No read is unknown,
 * never read as inactive. The
 * shell never changes network
 * behaviour and never refuses
 * a login over this word. No
 * receiver or listener: the
 * read lands at create and on
 * resume. Reading rides step
 * 923's
 * ACCESS_NETWORK_STATE; the
 * manifest is untouched. The
 * method is confirmed via
 * javap in android-34
 * (boolean, since API 21 per
 * api-versions.xml).
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** The default network's activity, as classified. */
enum class NetworkDefaultActiveState {
    /** No read has landed, or it carried no answer. */
    UNKNOWN,

    /** Default network active: ordinary, silent. */
    ACTIVE,

    /** Default network inactive: ordinary, silent. */
    INACTIVE,
}

/**
 * Classify one platform read.
 * True is ACTIVE, false
 * INACTIVE; null (refused
 * read, no connectivity
 * service) is UNKNOWN, never
 * guessed at.
 */
fun networkDefaultActiveState(
    rawActive: Boolean?,
): NetworkDefaultActiveState = when (rawActive) {
    true -> NetworkDefaultActiveState.ACTIVE
    false -> NetworkDefaultActiveState.INACTIVE
    null -> NetworkDefaultActiveState.UNKNOWN
}

/**
 * Whether the state earns the
 * in-world word: never — both
 * active (ordinary working
 * link) and inactive
 * (ordinary platform power
 * management) are
 * unremarkable, and unknown
 * must not guess.
 */
fun networkDefaultActiveIsNoted(
    state: NetworkDefaultActiveState,
): Boolean = false

/** The flat status word, always shown. */
fun networkDefaultActiveStatusWord(
    state: NetworkDefaultActiveState,
): String = when (state) {
    NetworkDefaultActiveState.UNKNOWN -> "unknown"
    NetworkDefaultActiveState.ACTIVE -> "default active"
    NetworkDefaultActiveState.INACTIVE -> "default inactive"
}

/**
 * The in-world suffix: no state
 * speaks — both are ordinary.
 */
fun networkDefaultActiveLoopLine(
    state: NetworkDefaultActiveState,
): String = when (state) {
    NetworkDefaultActiveState.UNKNOWN,
    NetworkDefaultActiveState.ACTIVE,
    NetworkDefaultActiveState.INACTIVE -> ""
}
