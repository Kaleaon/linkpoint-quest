package app.linkpoint.quest.network

/**
 * M6 step 991 — the network
 * type-valid state contract,
 * pure decision half
 * (docs/M6-NETWORK-TYPE-VALID-STATE.md).
 *
 * Step 990 read the per-network
 * info presence; surveying the
 * remaining ConnectivityManager
 * getters, isNetworkTypeValid
 * was still unread (grep
 * confirmed, case-insensitive).
 * getConnectionOwnerUid was
 * passed over: it needs socket
 * addresses to interrogate,
 * which is not a surface this
 * shell should invent inputs
 * for. Honest shape: the
 * classifier takes a Boolean —
 * whether the platform still
 * calls the Wi-Fi network type
 * (TYPE_WIFI, the type a Quest
 * actually joins on) valid. A
 * refused read is UNKNOWN
 * (null), never invalid. The
 * getter is deprecated since
 * API 23 and TYPE_WIFI since
 * API 28 (api-versions.xml),
 * both below minSdk 29, so no
 * guard — the read site
 * suppresses the deprecation,
 * like the network-info read.
 * No state speaks in-world:
 * valid and invalid are both
 * ordinary platform answers
 * for a legacy surface — flat
 * word only, like the
 * network-info word. The flat
 * status always names the
 * state beside network info.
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

/** The Wi-Fi type validity, as classified. */
enum class NetworkTypeValidState {
    /** No read, or a refused read. */
    UNKNOWN,

    /** Platform calls TYPE_WIFI a valid type. */
    VALID,

    /** Platform no longer calls TYPE_WIFI valid. */
    INVALID,
}

/**
 * Classify one platform read.
 * Null (refused read) is
 * UNKNOWN, never invalid;
 * true is VALID; false is
 * INVALID.
 */
fun networkTypeValidState(
    typeValid: Boolean?,
): NetworkTypeValidState = when (typeValid) {
    null -> NetworkTypeValidState.UNKNOWN
    true -> NetworkTypeValidState.VALID
    false -> NetworkTypeValidState.INVALID
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun networkTypeValidIsNoted(
    state: NetworkTypeValidState,
): Boolean = false

/** The flat status word, always shown. */
fun networkTypeValidStatusWord(
    state: NetworkTypeValidState,
): String = when (state) {
    NetworkTypeValidState.UNKNOWN -> "unknown"
    NetworkTypeValidState.VALID -> "valid"
    NetworkTypeValidState.INVALID -> "invalid"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun networkTypeValidLoopLine(
    state: NetworkTypeValidState,
): String = ""
