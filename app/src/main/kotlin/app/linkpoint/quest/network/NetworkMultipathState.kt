package app.linkpoint.quest.network

/**
 * M6 step 983 — the network
 * multipath-preference state
 * contract, pure decision half
 * (docs/M6-NETWORK-MULTIPATH-STATE.md).
 *
 * Step 982 read whether a
 * default proxy is configured;
 * the active network's
 * multipath preference was
 * still unread — nothing read
 * getMultipathPreference (grep
 * confirmed, case-insensitive).
 * It matters beside the
 * default-proxy word: the
 * preference says whether the
 * platform would use another
 * network for handover,
 * reliability, or performance,
 * which explains behaviour a
 * single-network reading
 * would not show.
 *
 * Honest shape: the platform
 * bitmask is classified whole
 * — handover 1, reliability 2,
 * performance 4 (javap
 * -constants, android-34) —
 * combinations keep every bit,
 * zero is NONE, and any bit
 * outside the known three (or
 * a negative value) is
 * UNKNOWN, never guessed at.
 * No active network is also
 * UNKNOWN, never NONE: there
 * is nothing to ask about.
 * getMultipathPreference
 * arrived in API 26, below
 * minSdk 29, so no guard is
 * needed. No state speaks
 * in-world: every preference
 * is an ordinary platform
 * policy. The flat status
 * always names the state
 * beside network default
 * proxy. The shell never
 * changes networking and
 * never refuses a login over
 * this word. No receiver: the
 * read lands at create and on
 * resume. Reading rides step
 * 923's ACCESS_NETWORK_STATE;
 * the manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** The multipath preference, as classified from its bitmask. */
enum class NetworkMultipathState {
    /** No read, no active network, or unknown bits. */
    UNKNOWN,

    /** No multipath preference: ordinary, silent. */
    NONE,

    /** Handover only. */
    HANDOVER,

    /** Reliability only. */
    RELIABILITY,

    /** Handover and reliability. */
    HANDOVER_RELIABILITY,

    /** Performance only. */
    PERFORMANCE,

    /** Handover and performance. */
    HANDOVER_PERFORMANCE,

    /** Reliability and performance. */
    RELIABILITY_PERFORMANCE,

    /** Handover, reliability, and performance. */
    ALL,
}

/**
 * Classify one platform read.
 * Null (refused read, no
 * connectivity service, no
 * active network) is UNKNOWN,
 * never NONE. Values outside
 * the known three bits are
 * UNKNOWN, never guessed at.
 */
fun networkMultipathState(
    rawPreference: Int?,
): NetworkMultipathState = when (rawPreference) {
    null -> NetworkMultipathState.UNKNOWN
    0 -> NetworkMultipathState.NONE
    1 -> NetworkMultipathState.HANDOVER
    2 -> NetworkMultipathState.RELIABILITY
    3 -> NetworkMultipathState.HANDOVER_RELIABILITY
    4 -> NetworkMultipathState.PERFORMANCE
    5 -> NetworkMultipathState.HANDOVER_PERFORMANCE
    6 -> NetworkMultipathState.RELIABILITY_PERFORMANCE
    7 -> NetworkMultipathState.ALL
    else -> NetworkMultipathState.UNKNOWN
}

/**
 * Whether the state earns the
 * in-world word: never — every
 * preference is ordinary.
 */
fun networkMultipathIsNoted(
    state: NetworkMultipathState,
): Boolean = false

/** The flat status word, always shown. */
fun networkMultipathStatusWord(
    state: NetworkMultipathState,
): String = when (state) {
    NetworkMultipathState.UNKNOWN -> "unknown"
    NetworkMultipathState.NONE -> "none"
    NetworkMultipathState.HANDOVER -> "handover"
    NetworkMultipathState.RELIABILITY -> "reliability"
    NetworkMultipathState.HANDOVER_RELIABILITY ->
        "handover+reliability"
    NetworkMultipathState.PERFORMANCE -> "performance"
    NetworkMultipathState.HANDOVER_PERFORMANCE ->
        "handover+performance"
    NetworkMultipathState.RELIABILITY_PERFORMANCE ->
        "reliability+performance"
    NetworkMultipathState.ALL ->
        "handover+reliability+performance"
}

/**
 * The in-world suffix: no state
 * speaks — all are ordinary.
 */
fun networkMultipathLoopLine(
    state: NetworkMultipathState,
): String = when (state) {
    NetworkMultipathState.UNKNOWN,
    NetworkMultipathState.NONE,
    NetworkMultipathState.HANDOVER,
    NetworkMultipathState.RELIABILITY,
    NetworkMultipathState.HANDOVER_RELIABILITY,
    NetworkMultipathState.PERFORMANCE,
    NetworkMultipathState.HANDOVER_PERFORMANCE,
    NetworkMultipathState.RELIABILITY_PERFORMANCE,
    NetworkMultipathState.ALL -> ""
}
