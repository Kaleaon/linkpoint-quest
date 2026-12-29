package app.linkpoint.quest.network

/**
 * M6 step 978 — the network
 * wake-on-LAN state contract,
 * pure decision half
 * (docs/M6-NETWORK-WAKE-ON-LAN-STATE.md).
 *
 * Steps 968-977 read
 * LinkProperties field by
 * field; whether the link
 * supports wake-on-LAN was
 * still unread — nothing read
 * isWakeOnLanSupported (grep
 * confirmed, case-insensitive).
 * It matters beside the
 * domains word: a link that
 * can wake the headset for
 * network traffic explains a
 * device that stirs for
 * packets while the wearer
 * thought it asleep, while
 * unsupported is the ordinary
 * case on most Wi-Fi links —
 * either way it explains how
 * the link a login is riding
 * behaves while idle.
 *
 * Honest shape, mirroring the
 * domains step: only the
 * boolean is read. The method
 * arrived in API 30 and the
 * shell's minSdk is 29, so a
 * pre-30 runtime reads
 * unknown, never unsupported.
 * Neither state is distinctive
 * enough to speak in-world:
 * supported is an ordinary
 * capable link and
 * unsupported is ordinary
 * none — neither is a fault,
 * so both stay silent and
 * only the flat status names
 * the state, beside network
 * domains. No read is
 * unknown, never read as
 * unsupported. The shell
 * never changes wake
 * behaviour and never refuses
 * a login over this word. No
 * receiver: the read lands at
 * create and on resume.
 * Reading rides step 923's
 * ACCESS_NETWORK_STATE; the
 * manifest is untouched. The
 * method is confirmed via
 * javap in android-34
 * (boolean, since API 30 per
 * api-versions.xml).
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** The link's wake-on-LAN support, as classified. */
enum class NetworkWakeOnLanState {
    /** No read has landed, or it carried no answer. */
    UNKNOWN,

    /** Wake-on-LAN supported: ordinary, silent. */
    SUPPORTED,

    /** Wake-on-LAN unsupported: ordinary, silent. */
    UNSUPPORTED,
}

/**
 * Classify one platform read.
 * True is SUPPORTED, false
 * UNSUPPORTED; null (refused
 * read, no active network, no
 * link properties, pre-API-30
 * runtime) is UNKNOWN, never
 * guessed at.
 */
fun networkWakeOnLanState(
    rawSupported: Boolean?,
): NetworkWakeOnLanState = when (rawSupported) {
    true -> NetworkWakeOnLanState.SUPPORTED
    false -> NetworkWakeOnLanState.UNSUPPORTED
    null -> NetworkWakeOnLanState.UNKNOWN
}

/**
 * Whether the state earns the
 * in-world word: never — both
 * supported (ordinary capable
 * link) and unsupported
 * (ordinary none) are
 * unremarkable, and unknown
 * must not guess.
 */
fun networkWakeOnLanIsNoted(
    state: NetworkWakeOnLanState,
): Boolean = false

/** The flat status word, always shown. */
fun networkWakeOnLanStatusWord(
    state: NetworkWakeOnLanState,
): String = when (state) {
    NetworkWakeOnLanState.UNKNOWN -> "unknown"
    NetworkWakeOnLanState.SUPPORTED -> "wake supported"
    NetworkWakeOnLanState.UNSUPPORTED -> "wake unsupported"
}

/**
 * The in-world suffix: no state
 * speaks — both are ordinary.
 */
fun networkWakeOnLanLoopLine(
    state: NetworkWakeOnLanState,
): String = when (state) {
    NetworkWakeOnLanState.UNKNOWN,
    NetworkWakeOnLanState.SUPPORTED,
    NetworkWakeOnLanState.UNSUPPORTED -> ""
}
