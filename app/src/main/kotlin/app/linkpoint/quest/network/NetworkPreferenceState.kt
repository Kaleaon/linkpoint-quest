package app.linkpoint.quest.network

/**
 * M6 step 985 — the network
 * preference state contract,
 * pure decision half
 * (docs/M6-NETWORK-PREFERENCE-STATE.md).
 *
 * Step 983 read the active
 * network's multipath
 * preference and step 984
 * corrected the data-saver
 * constants; the platform's
 * preferred network type was
 * still unread — nothing read
 * getNetworkPreference (grep
 * confirmed, case-insensitive;
 * it was named only as a
 * survey candidate in step
 * 984's doc). It matters
 * beside the multipath word:
 * the preference names the
 * network type the platform
 * prefers, which explains
 * routing a single-network
 * reading would not show.
 *
 * Honest shape: the platform
 * type is classified whole —
 * mobile 0, wifi 1 (also
 * DEFAULT_NETWORK_PREFERENCE),
 * mms 2, supl 3, dun 4,
 * hipri 5, wimax 6,
 * bluetooth 7, dummy 8,
 * ethernet 9, vpn 17 (javap
 * -constants, android-34) —
 * and any other value (or a
 * negative) is UNKNOWN, never
 * guessed at. The getter is
 * deprecated since API 21
 * (api-versions.xml) but still
 * present and answers a
 * one-shot read, like step
 * 981's allNetworks; the read
 * site suppresses the
 * deprecation. No state
 * speaks in-world: every
 * preference is an ordinary
 * platform policy. The flat
 * status always names the
 * state beside network
 * multipath. The shell never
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

/** The preferred network type, as classified. */
enum class NetworkPreferenceState {
    /** No read, or an unknown type value. */
    UNKNOWN,

    /** Mobile (TYPE_MOBILE 0). */
    MOBILE,

    /** Wi-Fi (TYPE_WIFI 1, the default). */
    WIFI,

    /** MMS (TYPE_MOBILE_MMS 2). */
    MMS,

    /** SUPL (TYPE_MOBILE_SUPL 3). */
    SUPL,

    /** DUN (TYPE_MOBILE_DUN 4). */
    DUN,

    /** HiPri (TYPE_MOBILE_HIPRI 5). */
    HIPRI,

    /** WiMAX (TYPE_WIMAX 6). */
    WIMAX,

    /** Bluetooth (TYPE_BLUETOOTH 7). */
    BLUETOOTH,

    /** Dummy (TYPE_DUMMY 8). */
    DUMMY,

    /** Ethernet (TYPE_ETHERNET 9). */
    ETHERNET,

    /** VPN (TYPE_VPN 17). */
    VPN,
}

/**
 * Classify one platform read.
 * Null (refused read, no
 * connectivity service) is
 * UNKNOWN. Values outside
 * the known type table are
 * UNKNOWN, never guessed at.
 */
fun networkPreferenceState(
    rawPreference: Int?,
): NetworkPreferenceState = when (rawPreference) {
    null -> NetworkPreferenceState.UNKNOWN
    0 -> NetworkPreferenceState.MOBILE
    1 -> NetworkPreferenceState.WIFI
    2 -> NetworkPreferenceState.MMS
    3 -> NetworkPreferenceState.SUPL
    4 -> NetworkPreferenceState.DUN
    5 -> NetworkPreferenceState.HIPRI
    6 -> NetworkPreferenceState.WIMAX
    7 -> NetworkPreferenceState.BLUETOOTH
    8 -> NetworkPreferenceState.DUMMY
    9 -> NetworkPreferenceState.ETHERNET
    17 -> NetworkPreferenceState.VPN
    else -> NetworkPreferenceState.UNKNOWN
}

/**
 * Whether the state earns the
 * in-world word: never — every
 * preference is ordinary.
 */
fun networkPreferenceIsNoted(
    state: NetworkPreferenceState,
): Boolean = false

/** The flat status word, always shown. */
fun networkPreferenceStatusWord(
    state: NetworkPreferenceState,
): String = when (state) {
    NetworkPreferenceState.UNKNOWN -> "unknown"
    NetworkPreferenceState.MOBILE -> "mobile"
    NetworkPreferenceState.WIFI -> "wifi"
    NetworkPreferenceState.MMS -> "mms"
    NetworkPreferenceState.SUPL -> "supl"
    NetworkPreferenceState.DUN -> "dun"
    NetworkPreferenceState.HIPRI -> "hipri"
    NetworkPreferenceState.WIMAX -> "wimax"
    NetworkPreferenceState.BLUETOOTH -> "bluetooth"
    NetworkPreferenceState.DUMMY -> "dummy"
    NetworkPreferenceState.ETHERNET -> "ethernet"
    NetworkPreferenceState.VPN -> "vpn"
}

/**
 * The in-world suffix: no state
 * speaks — all are ordinary.
 */
fun networkPreferenceLoopLine(
    state: NetworkPreferenceState,
): String = when (state) {
    NetworkPreferenceState.UNKNOWN,
    NetworkPreferenceState.MOBILE,
    NetworkPreferenceState.WIFI,
    NetworkPreferenceState.MMS,
    NetworkPreferenceState.SUPL,
    NetworkPreferenceState.DUN,
    NetworkPreferenceState.HIPRI,
    NetworkPreferenceState.WIMAX,
    NetworkPreferenceState.BLUETOOTH,
    NetworkPreferenceState.DUMMY,
    NetworkPreferenceState.ETHERNET,
    NetworkPreferenceState.VPN -> ""
}
