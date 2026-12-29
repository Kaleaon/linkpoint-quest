package app.linkpoint.quest.network

/**
 * M6 step 972 — the network
 * default-route state contract,
 * pure decision half
 * (docs/M6-NETWORK-DEFAULT-ROUTE-STATE.md).
 *
 * Step 971 claimed the HTTP
 * proxy off LinkProperties;
 * whether the link carries a
 * default route was still
 * unread — nothing called
 * getRoutes (grep confirmed).
 * It matters beside steps
 * 969-971: a link with DNS, no
 * proxy and an internet
 * capability but no default
 * route cannot send login or
 * caps traffic off the local
 * network at all.
 *
 * Honest shape, mirroring the
 * warning steps: only the
 * presence of a default route
 * is read, never any route's
 * destination, gateway or
 * interface (the route list is
 * reduced to a boolean at the
 * read site and never kept).
 * No default route warns
 * in-world; having one is
 * ordinary and silent. No read
 * is unknown, never read as
 * missing. The flat status
 * always names the state beside
 * network http proxy. The shell
 * never changes routes and
 * never refuses a login over
 * this word. No receiver: the
 * read lands at create and on
 * resume. Reading rides step
 * 923's ACCESS_NETWORK_STATE;
 * the manifest is untouched.
 * The methods are confirmed
 * via javap in android-34.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** The active network's default route, as classified. */
enum class NetworkDefaultRouteState {
    /** No read has landed, or it carried no answer. */
    UNKNOWN,

    /** A default route is present: ordinary, silent. */
    PRESENT,

    /** No default route on the link: warns. */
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
fun networkDefaultRouteState(
    rawDefaultRoutePresent: Boolean?,
): NetworkDefaultRouteState =
    when (rawDefaultRoutePresent) {
        true -> NetworkDefaultRouteState.PRESENT
        false -> NetworkDefaultRouteState.ABSENT
        null -> NetworkDefaultRouteState.UNKNOWN
    }

/**
 * Whether the state earns the
 * in-world word: a warning —
 * only a missing default route
 * speaks; present and unknown
 * are silent.
 */
fun networkDefaultRouteIsWarning(
    state: NetworkDefaultRouteState,
): Boolean =
    state == NetworkDefaultRouteState.ABSENT

/** The flat status word, always shown. */
fun networkDefaultRouteStatusWord(
    state: NetworkDefaultRouteState,
): String = when (state) {
    NetworkDefaultRouteState.UNKNOWN -> "unknown"
    NetworkDefaultRouteState.PRESENT ->
        "default route present"
    NetworkDefaultRouteState.ABSENT ->
        "no default route"
}

/**
 * The in-world suffix: only a
 * missing default route speaks,
 * as a warning.
 */
fun networkDefaultRouteLoopLine(
    state: NetworkDefaultRouteState,
): String = when (state) {
    NetworkDefaultRouteState.ABSENT ->
        " — NETWORK NO DEFAULT ROUTE"
    NetworkDefaultRouteState.UNKNOWN,
    NetworkDefaultRouteState.PRESENT -> ""
}
