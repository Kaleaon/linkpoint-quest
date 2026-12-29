package app.linkpoint.quest.network

/**
 * M6 step 968 — the network MTU
 * state contract, pure decision
 * half (docs/M6-NETWORK-MTU-STATE.md).
 *
 * Steps 965-967 claimed the
 * estimated bandwidths and the
 * radio strength; the link's MTU
 * was still unread — nothing
 * called getLinkProperties or
 * getMtu (grep confirmed). A
 * tunnelled or misconfigured
 * link can report a small MTU
 * while signal and estimates look
 * fine, and the grid's UDP
 * circuit then fragments or drops
 * the larger packets; a low MTU
 * names that directly.
 *
 * Honest shape, mirroring 967:
 * the figure is the platform's
 * link MTU for the active
 * network, not a measured path
 * MTU to the grid, so it is never
 * shown as a number and never
 * gates. Only a plainly low MTU
 * warns in-world; ordinary is
 * silent; the platform's unknown
 * zero and any implausible figure
 * read unknown, never low. The
 * flat status always names the
 * state beside network signal.
 * Distinct from downstream /
 * upstream (965/966, estimates),
 * signal (967, radio) and
 * congested (949, observed).
 * The shell never changes network
 * settings and never refuses a
 * login over this word. No
 * receiver: the read lands at
 * create and on resume. Reading
 * rides step 923's
 * ACCESS_NETWORK_STATE; the
 * manifest is untouched. The
 * methods are confirmed via
 * javap in android-34. Unknown
 * is not low and never alarms.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/**
 * The shell's own low line, in
 * bytes: below it, tunnel
 * overhead or misconfiguration is
 * likely and large UDP packets
 * fragment. Not a platform
 * constant and not a promise
 * about the grid path.
 */
const val NETWORK_MTU_LOW_BYTES = 1280

/** The active network's MTU, as classified. */
enum class NetworkMtuState {
    /** No read has landed, or it carried no usable figure. */
    UNKNOWN,

    /** MTU below the low line: fragmentation likely. */
    LOW,

    /** MTU at or above the low line: ordinary, silent. */
    NOT_LOW,
}

/**
 * Classify one platform read.
 * A plausible MTU below the low
 * line is LOW, at or above it
 * NOT_LOW; null (refused read,
 * no active network, no link
 * properties), zero (the
 * platform's unknown), any
 * figure below 576 and any
 * figure above 9000 are
 * UNKNOWN, never guessed at.
 */
fun networkMtuState(
    rawMtuBytes: Int?,
): NetworkMtuState = when {
    rawMtuBytes == null ||
        rawMtuBytes < 576 ||
        rawMtuBytes > 9000 ->
        NetworkMtuState.UNKNOWN
    rawMtuBytes <
        NETWORK_MTU_LOW_BYTES ->
        NetworkMtuState.LOW
    else -> NetworkMtuState.NOT_LOW
}

/**
 * Whether the state earns the
 * in-world word: only a plainly
 * low MTU speaks; ordinary and
 * unknown are silent.
 */
fun networkMtuIsWarning(
    state: NetworkMtuState,
): Boolean =
    state == NetworkMtuState.LOW

/** The flat status word, always shown. */
fun networkMtuStatusWord(
    state: NetworkMtuState,
): String = when (state) {
    NetworkMtuState.UNKNOWN -> "unknown"
    NetworkMtuState.LOW -> "low mtu"
    NetworkMtuState.NOT_LOW ->
        "mtu ok"
}

/**
 * The in-world suffix: only a
 * low MTU reading speaks.
 */
fun networkMtuLoopLine(
    state: NetworkMtuState,
): String = when (state) {
    NetworkMtuState.LOW ->
        " — NETWORK LOW MTU"
    NetworkMtuState.UNKNOWN,
    NetworkMtuState.NOT_LOW -> ""
}
