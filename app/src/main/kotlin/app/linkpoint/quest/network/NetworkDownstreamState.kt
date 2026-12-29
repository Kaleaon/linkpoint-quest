package app.linkpoint.quest.network

/**
 * M6 step 965 — the network
 * downstream-bandwidth state
 * contract, pure decision half
 * (docs/M6-NETWORK-DOWNSTREAM-STATE.md).
 *
 * Steps 921–964 claimed the system
 * contracts around the session,
 * through the transport words
 * (VPN 946, ethernet 961, USB
 * 962, Bluetooth 963, Wi-Fi
 * Aware 964). Beyond transports,
 * the active network's estimated
 * first-hop downstream bandwidth
 * was still unclaimed: nothing
 * read getLinkDownstreamBandwidthKbps
 * (grep confirmed; downstream
 * mentions were unrelated prose).
 * That estimate is the closest
 * platform word for why texture
 * and mesh streaming crawl on a
 * link that is up, validated and
 * on the right transport — the
 * shell had no word naming a
 * thin pipe.
 *
 * Honest shape: the figure is a
 * platform estimate of the first
 * hop, not a measured grid
 * throughput, so it is never
 * shown as a speed and never
 * gates a fetch. Only a plainly
 * low estimate warns in-world;
 * an adequate estimate is the
 * ordinary state and silent, and
 * a non-positive or missing
 * estimate carries no usable
 * figure, so it reads unknown,
 * never low. The flat status
 * always names the state beside
 * network Wi-Fi Aware. Distinct
 * from connectivity (923),
 * congested (949, an observed
 * condition), prioritize
 * bandwidth (959, a capability
 * word) and the transport words.
 * The shell never changes network
 * settings, never reroutes, and
 * never refuses a login over
 * this word. No receiver:
 * CONNECTIVITY_ACTION is
 * deprecated and is not a
 * bandwidth signal, so the read
 * lands at create and on resume.
 * Reading rides step 923's
 * ACCESS_NETWORK_STATE; the
 * manifest is untouched. The
 * method is confirmed via javap
 * in android-34 beside
 * hasTransport(int). Unknown is
 * not low and never alarms.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/**
 * The shell's own low line, in
 * kbps of estimated first-hop
 * downstream bandwidth: below
 * it, world streaming is likely
 * to crawl. Not a platform
 * constant and not a promise
 * about the grid path.
 */
const val NETWORK_DOWNSTREAM_LOW_KBPS = 5000

/** The active network's downstream estimate, as classified. */
enum class NetworkDownstreamState {
    /** No read has landed, or it carried no usable figure. */
    UNKNOWN,

    /** Estimate below the low line: streaming likely crawls. */
    LOW,

    /** Estimate at or above the low line: ordinary, silent. */
    NOT_LOW,
}

/**
 * Classify one platform read.
 * A positive estimate below the
 * low line is LOW, at or above
 * it NOT_LOW; null (refused
 * read, no active network, no
 * capabilities) and any
 * non-positive figure are
 * UNKNOWN, never guessed at.
 */
fun networkDownstreamState(
    rawDownstreamKbps: Int?,
): NetworkDownstreamState = when {
    rawDownstreamKbps == null ||
        rawDownstreamKbps <= 0 ->
        NetworkDownstreamState.UNKNOWN
    rawDownstreamKbps <
        NETWORK_DOWNSTREAM_LOW_KBPS ->
        NetworkDownstreamState.LOW
    else -> NetworkDownstreamState.NOT_LOW
}

/**
 * Whether the state earns the
 * in-world word: only a plainly
 * low estimate speaks; adequate
 * and unknown are silent.
 */
fun networkDownstreamIsWarning(
    state: NetworkDownstreamState,
): Boolean =
    state == NetworkDownstreamState.LOW

/** The flat status word, always shown. */
fun networkDownstreamStatusWord(
    state: NetworkDownstreamState,
): String = when (state) {
    NetworkDownstreamState.UNKNOWN -> "unknown"
    NetworkDownstreamState.LOW -> "low downstream"
    NetworkDownstreamState.NOT_LOW ->
        "downstream ok"
}

/**
 * The in-world suffix: only a
 * low downstream estimate
 * speaks.
 */
fun networkDownstreamLoopLine(
    state: NetworkDownstreamState,
): String = when (state) {
    NetworkDownstreamState.LOW ->
        " — NETWORK LOW DOWNSTREAM"
    NetworkDownstreamState.UNKNOWN,
    NetworkDownstreamState.NOT_LOW -> ""
}
