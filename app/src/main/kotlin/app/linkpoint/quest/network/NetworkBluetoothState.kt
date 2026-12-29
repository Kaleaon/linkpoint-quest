package app.linkpoint.quest.network

/**
 * M6 step 963 — the network
 * Bluetooth-transport state
 * contract, pure decision half
 * (docs/M6-NETWORK-BLUETOOTH-STATE.md).
 *
 * Steps 921–962 claimed the system
 * contracts around the session,
 * through network ethernet (961)
 * and network USB (962). Of the
 * transport words, VPN (946),
 * ethernet (961) and USB (962)
 * were claimed; TRANSPORT_WIFI
 * stays passed over (Wi-Fi
 * presence is the normal Quest
 * state, so noting it in-world
 * would always speak). Whether
 * the active network rides
 * Bluetooth was still unclaimed:
 * nothing read TRANSPORT_BLUETOOTH
 * (grep confirmed; the Bluetooth
 * mentions were the SCO/A2DP
 * audio routes, steps 941/943 —
 * where voice/music go, not what
 * the network rides). A Quest
 * tethered over Bluetooth is on
 * a narrow, high-latency link:
 * asset, texture and mesh
 * streaming will crawl, and the
 * shell had no word naming why.
 *
 * Honest shape: absence is the
 * normal Wi-Fi state and proves
 * nothing wrong, so it never
 * warns and is silent in-world.
 * Presence is the warning: only
 * it speaks in-world, so the
 * pure predicate is IsWarning.
 * The flat status always names
 * the state beside network USB.
 * Distinct from Bluetooth SCO
 * (941) / A2DP (943) audio,
 * ethernet (961), USB (962),
 * Wi-Fi radio (938), VPN (946)
 * and connectivity (923). The
 * shell never changes network
 * settings, never reroutes, and
 * never refuses a login over
 * this word. No receiver:
 * CONNECTIVITY_ACTION is
 * deprecated and is not a
 * Bluetooth signal, so the read
 * lands at create and on resume.
 * Reading rides step 923's
 * ACCESS_NETWORK_STATE; the
 * manifest is untouched. The
 * constant is a compile-time int
 * (2 in android-34, confirmed
 * via javap beside
 * hasTransport(int)), so an
 * older runtime simply answers
 * absent. Unknown is not
 * Bluetooth and never alarms.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** The active network's Bluetooth transport, as classified. */
enum class NetworkBluetoothState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** hasTransport(TRANSPORT_BLUETOOTH): the link rides Bluetooth. */
    BLUETOOTH,

    /** Absent: the ordinary Wi-Fi state, never a fault. */
    NOT_BLUETOOTH,
}

/**
 * Classify one platform read.
 * True is BLUETOOTH, false is
 * NOT_BLUETOOTH (normal), null
 * (refused read, no active
 * network, no capabilities) is
 * UNKNOWN, never guessed at.
 */
fun networkBluetoothState(
    rawBluetooth: Boolean?,
): NetworkBluetoothState = when (rawBluetooth) {
    true -> NetworkBluetoothState.BLUETOOTH
    false -> NetworkBluetoothState.NOT_BLUETOOTH
    null -> NetworkBluetoothState.UNKNOWN
}

/**
 * Whether the state earns the
 * in-world word: a Bluetooth
 * link is narrow enough to warn
 * about; absence is ordinary.
 */
fun networkBluetoothIsWarning(
    state: NetworkBluetoothState,
): Boolean =
    state == NetworkBluetoothState.BLUETOOTH

/** The flat status word, always shown. */
fun networkBluetoothStatusWord(
    state: NetworkBluetoothState,
): String = when (state) {
    NetworkBluetoothState.UNKNOWN -> "unknown"
    NetworkBluetoothState.BLUETOOTH -> "bluetooth"
    NetworkBluetoothState.NOT_BLUETOOTH ->
        "not bluetooth"
}

/**
 * The in-world suffix: only a
 * Bluetooth-riding link speaks.
 */
fun networkBluetoothLoopLine(
    state: NetworkBluetoothState,
): String = when (state) {
    NetworkBluetoothState.BLUETOOTH ->
        " — NETWORK BLUETOOTH"
    NetworkBluetoothState.UNKNOWN,
    NetworkBluetoothState.NOT_BLUETOOTH -> ""
}
