package app.linkpoint.quest.network

/**
 * M6 step 982 — the network
 * default-proxy state contract,
 * pure decision half
 * (docs/M6-NETWORK-DEFAULT-PROXY-STATE.md).
 *
 * Step 981 read whether the
 * device has any network at
 * all; whether a default
 * proxy is configured was
 * still unread — nothing read
 * defaultProxy (grep
 * confirmed, case-insensitive;
 * step 971 read the active
 * network's LinkProperties
 * httpProxy, a different
 * surface). It matters beside
 * the all-networks word: a
 * default proxy is where
 * proxy-aware traffic is
 * steered, so its presence
 * explains routing a plain
 * direct connection would not
 * show.
 *
 * Honest shape, mirroring the
 * bound-network step: only
 * presence is read, never the
 * ProxyInfo object, its host,
 * port, or exclusions (the
 * object is reduced to a
 * boolean at the read site
 * and never kept).
 * getDefaultProxy arrived in
 * API 23, below minSdk 29,
 * so no guard is needed.
 * Neither state speaks
 * in-world: a configured
 * proxy is an ordinary
 * network setup, and none is
 * the ordinary direct route.
 * No read is unknown, never
 * read as absent. The flat
 * status always names the
 * state beside network all.
 * The shell never changes
 * networking, never routes
 * through or around a proxy,
 * and never refuses a login
 * over this word. No
 * receiver: the read lands at
 * create and on resume.
 * Reading rides step 923's
 * ACCESS_NETWORK_STATE; the
 * manifest is untouched. The
 * method is confirmed via
 * javap in android-34
 * (ProxyInfo, since API 23
 * per api-versions.xml).
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** The default proxy, as classified by presence. */
enum class NetworkDefaultProxyState {
    /** No read has landed, or it carried no answer. */
    UNKNOWN,

    /** A default proxy is configured: ordinary, silent. */
    PRESENT,

    /** No default proxy: ordinary direct route, silent. */
    ABSENT,
}

/**
 * Classify one platform read.
 * True is PRESENT, false
 * ABSENT; null (refused read,
 * no connectivity service) is
 * UNKNOWN, never guessed at.
 */
fun networkDefaultProxyState(
    rawPresent: Boolean?,
): NetworkDefaultProxyState = when (rawPresent) {
    true -> NetworkDefaultProxyState.PRESENT
    false -> NetworkDefaultProxyState.ABSENT
    null -> NetworkDefaultProxyState.UNKNOWN
}

/**
 * Whether the state earns the
 * in-world word: never — both
 * present (ordinary proxy
 * setup) and absent (ordinary
 * direct route) are silent.
 */
fun networkDefaultProxyIsNoted(
    state: NetworkDefaultProxyState,
): Boolean = false

/** The flat status word, always shown. */
fun networkDefaultProxyStatusWord(
    state: NetworkDefaultProxyState,
): String = when (state) {
    NetworkDefaultProxyState.UNKNOWN -> "unknown"
    NetworkDefaultProxyState.PRESENT -> "present"
    NetworkDefaultProxyState.ABSENT -> "absent"
}

/**
 * The in-world suffix: no state
 * speaks — both are ordinary.
 */
fun networkDefaultProxyLoopLine(
    state: NetworkDefaultProxyState,
): String = when (state) {
    NetworkDefaultProxyState.UNKNOWN,
    NetworkDefaultProxyState.PRESENT,
    NetworkDefaultProxyState.ABSENT -> ""
}
