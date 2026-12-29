package app.linkpoint.quest.audio

/**
 * M6 step 943 — the Bluetooth
 * A2DP audio state contract, pure
 * decision half
 * (docs/M6-BLUETOOTH-A2DP-STATE.md).
 *
 * Steps 921–942 claimed the system
 * contracts around the session —
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction, app standby bucket,
 * interactive screen, keyguard,
 * do-not-disturb, ringer mode,
 * Wi-Fi radio, microphone mute,
 * audio mode, Bluetooth SCO,
 * speakerphone. Whether media
 * audio is routed over Bluetooth
 * A2DP was still unclaimed:
 * nothing read AudioManager's
 * isBluetoothA2dpOn (surveyed by
 * grep: no A2DP anywhere in the
 * shell, tools or docs). While
 * A2DP holds, world sound and
 * parcel music play into paired
 * Bluetooth headphones or a
 * speaker instead of the headset
 * speakers, with Bluetooth
 * latency, and the shell had no
 * word for the cause. It is
 * distinct from its neighbours:
 * Bluetooth SCO (941) is the
 * narrowband voice route,
 * speakerphone (942) is voice out
 * loud for the room, audio mode
 * (940) is who holds the path,
 * volume (924) is how loud; this
 * is where media audio goes.
 * Sensor-privacy was considered
 * and passed over: its read is
 * not public API in the
 * android-34 jar, only the
 * toggle-support probe is.
 *
 * The state surfaces, never
 * gates: the flat status line
 * always names it beside
 * Speakerphone, and the in-world
 * line speaks only while A2DP is
 * on. The shell never changes
 * the route — no
 * setBluetoothA2dpOn; the route
 * is the platform's and the
 * paired device's call. No
 * receiver: the A2DP profile
 * broadcast family sits behind
 * the runtime Bluetooth-connect
 * permission on modern Android,
 * disproportionate to name a
 * route, so the read lands at
 * create and on resume, like
 * audio mode (940).
 *
 * An unread state (a refused
 * read) reads unknown and never
 * alarms. Unknown is not off.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The Bluetooth A2DP route, as the shell classifies it. */
enum class BluetoothA2dpState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** isBluetoothA2dpOn: media audio leaves over Bluetooth. */
    ON,

    /** A2DP is not the media route. */
    OFF,
}

/**
 * Classify one platform read of
 * isBluetoothA2dpOn. The raw
 * answer arrives as a Boolean
 * so this half stays pure; null
 * for a refused read is
 * UNKNOWN, never guessed at.
 * Confirmed in the android-34
 * jar via javap:
 * isBluetoothA2dpOn(),
 * ROUTE_BLUETOOTH_A2DP (16), and
 * setBluetoothA2dpOn exists
 * (never called).
 */
fun bluetoothA2dpState(
    rawOn: Boolean?,
): BluetoothA2dpState = when (rawOn) {
    true -> BluetoothA2dpState.ON
    false -> BluetoothA2dpState.OFF
    null -> BluetoothA2dpState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun bluetoothA2dpIsWarning(
    state: BluetoothA2dpState,
): Boolean =
    state == BluetoothA2dpState.ON

/**
 * The flat status line's
 * Bluetooth A2DP word, always shown.
 */
fun bluetoothA2dpStatusWord(
    state: BluetoothA2dpState,
): String = when (state) {
    BluetoothA2dpState.UNKNOWN -> "unknown"
    BluetoothA2dpState.ON -> "on"
    BluetoothA2dpState.OFF -> "off"
}

/**
 * The in-world status suffix:
 * only an A2DP-held media route
 * speaks. OFF and UNKNOWN say
 * nothing.
 */
fun bluetoothA2dpLoopLine(
    state: BluetoothA2dpState,
): String = when (state) {
    BluetoothA2dpState.ON ->
        " — BLUETOOTH A2DP ON"
    BluetoothA2dpState.UNKNOWN,
    BluetoothA2dpState.OFF -> ""
}
