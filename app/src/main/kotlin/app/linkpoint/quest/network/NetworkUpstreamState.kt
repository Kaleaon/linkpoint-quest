package app.linkpoint.quest.network

/**
 * M6 step 966 — the network
 * upstream-bandwidth state
 * contract, pure decision half
 * (docs/M6-NETWORK-UPSTREAM-STATE.md).
 *
 * Step 965 claimed the estimated
 * first-hop downstream bandwidth;
 * its upstream sibling was still
 * unread — nothing called
 * getLinkUpstreamBandwidthKbps
 * (grep confirmed). Downstream
 * names why the world streams in
 * slowly; upstream names why the
 * wearer reaches the grid slowly:
 * voice, pose/LookAt egress,
 * chat and uploads all ride the
 * thin direction of an asymmetric
 * link, and a healthy downstream
 * word beside a starved upstream
 * is exactly the half-picture
 * that misleads.
 *
 * Honest shape, mirroring 965:
 * the figure is a platform
 * estimate of the first hop, not
 * measured grid throughput, so it
 * is never shown as a speed and
 * never gates a send. Only a
 * plainly low estimate warns
 * in-world; adequate is ordinary
 * and silent; a non-positive or
 * missing estimate carries no
 * usable figure and reads
 * unknown, never low. The flat
 * status always names the state
 * beside network downstream.
 * Distinct from downstream (965,
 * the other direction),
 * congested (949, observed) and
 * prioritize bandwidth (959, a
 * capability word). The shell
 * never changes network settings,
 * never reroutes, never refuses
 * a login over this word. No
 * receiver: CONNECTIVITY_ACTION
 * is deprecated and is not a
 * bandwidth signal, so the read
 * lands at create and on resume.
 * Reading rides step 923's
 * ACCESS_NETWORK_STATE; the
 * manifest is untouched. The
 * method is confirmed via javap
 * in android-34 beside
 * getLinkDownstreamBandwidthKbps.
 * Unknown is not low and never
 * alarms.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/**
 * The shell's own low line, in
 * kbps of estimated first-hop
 * upstream bandwidth: below it,
 * voice and pose egress are
 * likely to stutter. Lower than
 * the downstream line because
 * what the wearer sends is far
 * thinner than what the world
 * sends back. Not a platform
 * constant and not a promise
 * about the grid path.
 */
const val NETWORK_UPSTREAM_LOW_KBPS = 1000

/** The active network's upstream estimate, as classified. */
enum class NetworkUpstreamState {
    /** No read has landed, or it carried no usable figure. */
    UNKNOWN,

    /** Estimate below the low line: egress likely stutters. */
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
fun networkUpstreamState(
    rawUpstreamKbps: Int?,
): NetworkUpstreamState = when {
    rawUpstreamKbps == null ||
        rawUpstreamKbps <= 0 ->
        NetworkUpstreamState.UNKNOWN
    rawUpstreamKbps <
        NETWORK_UPSTREAM_LOW_KBPS ->
        NetworkUpstreamState.LOW
    else -> NetworkUpstreamState.NOT_LOW
}

/**
 * Whether the state earns the
 * in-world word: only a plainly
 * low estimate speaks; adequate
 * and unknown are silent.
 */
fun networkUpstreamIsWarning(
    state: NetworkUpstreamState,
): Boolean =
    state == NetworkUpstreamState.LOW

/** The flat status word, always shown. */
fun networkUpstreamStatusWord(
    state: NetworkUpstreamState,
): String = when (state) {
    NetworkUpstreamState.UNKNOWN -> "unknown"
    NetworkUpstreamState.LOW -> "low upstream"
    NetworkUpstreamState.NOT_LOW ->
        "upstream ok"
}

/**
 * The in-world suffix: only a
 * low upstream estimate speaks.
 */
fun networkUpstreamLoopLine(
    state: NetworkUpstreamState,
): String = when (state) {
    NetworkUpstreamState.LOW ->
        " — NETWORK LOW UPSTREAM"
    NetworkUpstreamState.UNKNOWN,
    NetworkUpstreamState.NOT_LOW -> ""
}
