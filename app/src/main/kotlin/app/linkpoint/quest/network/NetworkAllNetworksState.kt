package app.linkpoint.quest.network

/**
 * M6 step 981 — the network
 * all-networks state contract,
 * pure decision half
 * (docs/M6-NETWORK-ALL-NETWORKS-STATE.md).
 *
 * Step 980 read whether this
 * process is bound to a
 * network; whether the device
 * has any network at all was
 * still unread — nothing read
 * allNetworks (grep confirmed,
 * case-insensitive). It matters
 * beside the bound word: zero
 * networks means no login or
 * caps traffic can leave the
 * headset at all, whatever the
 * active/bound words say.
 *
 * Honest shape, mirroring the
 * link-address step: only the
 * count is read, never any
 * Network object or handle
 * (the array is reduced to
 * its size at the read site
 * and never kept).
 * getAllNetworks arrived in
 * API 21 and was deprecated
 * in API 31 in favour of
 * callbacks; it is still
 * present in android-34 and
 * still answers a one-shot
 * count, which is all this
 * read needs — no callback
 * is registered. Zero warns
 * in-world; one or more is
 * ordinary and silent. No
 * read is unknown, never
 * read as none. The flat
 * status always names the
 * state beside network bound.
 * The shell never changes
 * networking and never
 * refuses a login over this
 * word. No receiver: the read
 * lands at create and on
 * resume. Reading rides step
 * 923's ACCESS_NETWORK_STATE;
 * the manifest is untouched.
 * The method is confirmed via
 * javap in android-34
 * (Network[], since API 21,
 * deprecated API 31 per
 * api-versions.xml).
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** The device's networks, as classified by count. */
enum class NetworkAllNetworksState {
    /** No read has landed, or it carried no answer. */
    UNKNOWN,

    /** At least one network exists: ordinary, silent. */
    HAS_NETWORK,

    /** No network at all on the device: warns. */
    NO_NETWORK,
}

/**
 * Classify one platform read.
 * A positive count is
 * HAS_NETWORK, zero
 * NO_NETWORK; null (refused
 * read, no connectivity
 * service) or a negative
 * count is UNKNOWN, never
 * guessed at.
 */
fun networkAllNetworksState(
    rawNetworkCount: Int?,
): NetworkAllNetworksState = when {
    rawNetworkCount == null ->
        NetworkAllNetworksState.UNKNOWN
    rawNetworkCount > 0 ->
        NetworkAllNetworksState.HAS_NETWORK
    rawNetworkCount == 0 ->
        NetworkAllNetworksState.NO_NETWORK
    else -> NetworkAllNetworksState.UNKNOWN
}

/**
 * Whether the state earns the
 * in-world word: a warning —
 * only no network at all
 * speaks; present and unknown
 * are silent.
 */
fun networkAllNetworksIsWarning(
    state: NetworkAllNetworksState,
): Boolean =
    state == NetworkAllNetworksState.NO_NETWORK

/** The flat status word, always shown. */
fun networkAllNetworksStatusWord(
    state: NetworkAllNetworksState,
): String = when (state) {
    NetworkAllNetworksState.UNKNOWN -> "unknown"
    NetworkAllNetworksState.HAS_NETWORK ->
        "has network"
    NetworkAllNetworksState.NO_NETWORK ->
        "no network"
}

/**
 * The in-world suffix: only no
 * network at all speaks, as a
 * warning.
 */
fun networkAllNetworksLoopLine(
    state: NetworkAllNetworksState,
): String = when (state) {
    NetworkAllNetworksState.NO_NETWORK ->
        " — NETWORK NONE"
    NetworkAllNetworksState.UNKNOWN,
    NetworkAllNetworksState.HAS_NETWORK -> ""
}
