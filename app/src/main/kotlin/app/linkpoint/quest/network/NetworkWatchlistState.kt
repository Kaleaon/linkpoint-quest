package app.linkpoint.quest.network

/**
 * M6 step 989 — the network
 * watchlist state contract,
 * pure decision half
 * (docs/M6-NETWORK-WATCHLIST-STATE.md).
 *
 * Step 988 read the legacy
 * all-networks info count;
 * the watchlist config hash
 * was still unread — nothing
 * read
 * getNetworkWatchlistConfigHash
 * (grep confirmed,
 * case-insensitive). Honest
 * shape: presence only — the
 * classifier takes a Boolean,
 * the hash is reduced to
 * non-null at the read site,
 * and its bytes are never
 * read, kept, compared or
 * logged. A null hash from
 * the platform is ABSENT; a
 * refused read or no
 * connectivity service is
 * UNKNOWN (null), never
 * absent. The getter exists
 * since API 28
 * (api-versions.xml), below
 * minSdk 29, so no guard.
 * No state speaks in-world:
 * present is an ordinary
 * platform watchlist config,
 * absent is an ordinary
 * no-watchlist setup — flat
 * word only, like the
 * all-info word. The flat
 * status always names the
 * state beside all info.
 * The shell never changes
 * networking and never
 * refuses a login over this
 * word. No receiver: the read
 * lands at create and on
 * resume. Reading rides step
 * 923's ACCESS_NETWORK_STATE;
 * the manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** The watchlist config hash, as classified by presence. */
enum class NetworkWatchlistState {
    /** No read, or a refused read. */
    UNKNOWN,

    /** Platform returned a watchlist config hash. */
    PRESENT,

    /** Platform returned no watchlist config hash. */
    ABSENT,
}

/**
 * Classify one platform read.
 * Null (refused read, no
 * connectivity service) is
 * UNKNOWN, never absent;
 * true is PRESENT; false
 * (platform null) is ABSENT.
 */
fun networkWatchlistState(
    hashPresent: Boolean?,
): NetworkWatchlistState = when (hashPresent) {
    null -> NetworkWatchlistState.UNKNOWN
    true -> NetworkWatchlistState.PRESENT
    false -> NetworkWatchlistState.ABSENT
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun networkWatchlistIsNoted(
    state: NetworkWatchlistState,
): Boolean = false

/** The flat status word, always shown. */
fun networkWatchlistStatusWord(
    state: NetworkWatchlistState,
): String = when (state) {
    NetworkWatchlistState.UNKNOWN -> "unknown"
    NetworkWatchlistState.PRESENT -> "present"
    NetworkWatchlistState.ABSENT -> "absent"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun networkWatchlistLoopLine(
    state: NetworkWatchlistState,
): String = ""
