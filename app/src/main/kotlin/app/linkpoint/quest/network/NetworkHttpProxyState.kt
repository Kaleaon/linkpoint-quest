package app.linkpoint.quest.network

/**
 * M6 step 971 — the network
 * HTTP-proxy state contract,
 * pure decision half
 * (docs/M6-NETWORK-HTTP-PROXY-STATE.md).
 *
 * Step 970 claimed private DNS
 * off LinkProperties; whether
 * the link carries an HTTP
 * proxy was still unread —
 * nothing called getHttpProxy
 * (grep confirmed). It matters
 * beside steps 969-970: a
 * proxy on the link can send
 * login and caps HTTP through
 * a middlebox that refuses or
 * rewrites it, while DNS looks
 * fine.
 *
 * Honest shape, mirroring the
 * warning steps: only presence
 * is read, never the proxy's
 * host, port or exclusion list
 * (the ProxyInfo itself is
 * reduced to a boolean at the
 * read site and never kept).
 * Present warns in-world;
 * absent is ordinary and
 * silent. No read is unknown,
 * never absent. The flat
 * status always names the
 * state beside network private
 * dns. The shell never changes
 * proxy settings, never routes
 * around one and never refuses
 * a login over this word. No
 * receiver: the read lands at
 * create and on resume.
 * Reading rides step 923's
 * ACCESS_NETWORK_STATE; the
 * manifest is untouched. The
 * method is confirmed via
 * javap in android-34.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** The active network's HTTP proxy, as classified. */
enum class NetworkHttpProxyState {
    /** No read has landed, or it carried no answer. */
    UNKNOWN,

    /** A proxy is set on the link: warns. */
    PRESENT,

    /** No proxy on the link: ordinary, silent. */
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
fun networkHttpProxyState(
    rawHttpProxyPresent: Boolean?,
): NetworkHttpProxyState =
    when (rawHttpProxyPresent) {
        true -> NetworkHttpProxyState.PRESENT
        false -> NetworkHttpProxyState.ABSENT
        null -> NetworkHttpProxyState.UNKNOWN
    }

/**
 * Whether the state earns the
 * in-world word: a warning —
 * only a present proxy speaks;
 * absent and unknown are
 * silent.
 */
fun networkHttpProxyIsWarning(
    state: NetworkHttpProxyState,
): Boolean =
    state == NetworkHttpProxyState.PRESENT

/** The flat status word, always shown. */
fun networkHttpProxyStatusWord(
    state: NetworkHttpProxyState,
): String = when (state) {
    NetworkHttpProxyState.UNKNOWN -> "unknown"
    NetworkHttpProxyState.PRESENT ->
        "http proxy present"
    NetworkHttpProxyState.ABSENT ->
        "no http proxy"
}

/**
 * The in-world suffix: only a
 * present proxy speaks, as a
 * warning.
 */
fun networkHttpProxyLoopLine(
    state: NetworkHttpProxyState,
): String = when (state) {
    NetworkHttpProxyState.PRESENT ->
        " — NETWORK HTTP PROXY"
    NetworkHttpProxyState.UNKNOWN,
    NetworkHttpProxyState.ABSENT -> ""
}
