package app.linkpoint.quest.network

/**
 * M6 step 988 — the network
 * all-info state contract,
 * pure decision half
 * (docs/M6-NETWORK-ALL-INFO-STATE.md).
 *
 * Step 987 read the active
 * network's info presence; the
 * legacy all-networks info
 * list was still unread —
 * nothing read
 * getAllNetworkInfo (grep
 * confirmed, case-insensitive).
 * It is its own legacy surface
 * beside step 981's modern
 * all-networks count: the
 * platform may answer the two
 * differently, and this word
 * records only what the legacy
 * list says. Honest shape:
 * count only — the classifier
 * takes an Int, the array is
 * reduced to its size at the
 * read site, and no NetworkInfo
 * entry (type, subtype, names,
 * reason, extra info) is ever
 * read or kept. A null array
 * from the platform, a refused
 * read, or no connectivity
 * service is UNKNOWN (null),
 * never zero. The getter is
 * deprecated since API 23
 * (api-versions.xml) but still
 * present and answers a
 * one-shot read, like step
 * 987's getter; the read site
 * suppresses the deprecation.
 * No state speaks in-world:
 * some is ordinary, and none
 * is already warned by step
 * 981's no-network word while
 * the other network words
 * cover transitions — flat
 * word only, like the
 * active-info word. The flat
 * status always names the
 * state beside active info.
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

/** The legacy network-info list, as classified by count. */
enum class NetworkAllInfoState {
    /** No read, a refused read, or a null array. */
    UNKNOWN,

    /** Platform returned at least one NetworkInfo. */
    SOME,

    /** Platform returned an empty NetworkInfo array. */
    NONE,
}

/**
 * Classify one platform read.
 * Null (refused read, no
 * connectivity service, null
 * array) or a negative count
 * is UNKNOWN, never none;
 * zero is NONE; one or more
 * is SOME.
 */
fun networkAllInfoState(
    rawInfoCount: Int?,
): NetworkAllInfoState = when {
    rawInfoCount == null ->
        NetworkAllInfoState.UNKNOWN
    rawInfoCount > 0 ->
        NetworkAllInfoState.SOME
    rawInfoCount == 0 ->
        NetworkAllInfoState.NONE
    else -> NetworkAllInfoState.UNKNOWN
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun networkAllInfoIsNoted(
    state: NetworkAllInfoState,
): Boolean = false

/** The flat status word, always shown. */
fun networkAllInfoStatusWord(
    state: NetworkAllInfoState,
): String = when (state) {
    NetworkAllInfoState.UNKNOWN -> "unknown"
    NetworkAllInfoState.SOME -> "some"
    NetworkAllInfoState.NONE -> "none"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun networkAllInfoLoopLine(
    state: NetworkAllInfoState,
): String = ""
