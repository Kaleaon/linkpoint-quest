package app.linkpoint.quest.network

/**
 * M6 step 990 — the per-network
 * info state contract, pure
 * decision half
 * (docs/M6-NETWORK-INFO-STATE.md).
 *
 * Step 989 read the watchlist
 * config hash presence; the
 * per-network info was still
 * unread — nothing read
 * getNetworkInfo(Network)
 * (grep confirmed,
 * case-insensitive). Honest
 * shape: presence only — the
 * classifier takes a Boolean,
 * the NetworkInfo is reduced
 * to non-null at the read
 * site, and the object itself
 * is never read, kept or
 * logged. A null info from
 * the platform is ABSENT; no
 * active network to ask
 * about, a refused read or no
 * connectivity service is
 * UNKNOWN (null), never
 * absent. The getter exists
 * since API 21 and is
 * deprecated since API 29
 * (api-versions.xml), at
 * minSdk 29, so no guard —
 * the read site suppresses
 * the deprecation, like the
 * active-info read. No state
 * speaks in-world: present
 * and absent are both
 * ordinary platform answers
 * for a legacy surface — flat
 * word only, like the
 * watchlist word. The flat
 * status always names the
 * state beside watchlist.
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

/** The per-network info, as classified by presence. */
enum class NetworkInfoState {
    /** No read, or a refused read. */
    UNKNOWN,

    /** Platform returned info for the active network. */
    PRESENT,

    /** Platform returned no info for the active network. */
    ABSENT,
}

/**
 * Classify one platform read.
 * Null (no active network,
 * refused read, no
 * connectivity service) is
 * UNKNOWN, never absent;
 * true is PRESENT; false
 * (platform null) is ABSENT.
 */
fun networkInfoState(
    infoPresent: Boolean?,
): NetworkInfoState = when (infoPresent) {
    null -> NetworkInfoState.UNKNOWN
    true -> NetworkInfoState.PRESENT
    false -> NetworkInfoState.ABSENT
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun networkInfoIsNoted(
    state: NetworkInfoState,
): Boolean = false

/** The flat status word, always shown. */
fun networkInfoStatusWord(
    state: NetworkInfoState,
): String = when (state) {
    NetworkInfoState.UNKNOWN -> "unknown"
    NetworkInfoState.PRESENT -> "present"
    NetworkInfoState.ABSENT -> "absent"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun networkInfoLoopLine(
    state: NetworkInfoState,
): String = ""
