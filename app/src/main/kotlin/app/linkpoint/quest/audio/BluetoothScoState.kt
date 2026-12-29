package app.linkpoint.quest.audio

/**
 * M6 step 941 — the Bluetooth SCO
 * audio state contract, pure
 * decision half
 * (docs/M6-BLUETOOTH-SCO-STATE.md).
 *
 * Steps 921–940 claimed the system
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
 * audio mode. Whether voice is
 * routed over a Bluetooth SCO
 * link was still unclaimed:
 * nothing read AudioManager's
 * isBluetoothScoOn or listened
 * for ACTION_SCO_AUDIO_STATE_UPDATED
 * (surveyed by grep: no Sco /
 * SCO_AUDIO anywhere in the
 * shell, tools or docs). SCO is
 * the narrowband voice route a
 * Bluetooth headset takes for
 * calls: while it holds, world
 * sound and voice degrade to
 * call quality and the shell had
 * no word for the cause. It is
 * distinct from its neighbours:
 * audio mode (940) is who holds
 * the path, microphone mute
 * (939) is whether voice can
 * leave, volume (924) is how
 * loud; this is which route the
 * voice takes. The Bluetooth
 * radio state itself was
 * considered and passed over:
 * querying the adapter needs
 * the runtime BLUETOOTH_CONNECT
 * permission on Android 12+,
 * and asking for a dangerous
 * permission just to name the
 * radio is disproportionate —
 * the controllers are the
 * system's, not this app's.
 *
 * The state surfaces, never
 * gates: the flat status line
 * always names it beside Audio
 * mode, and the in-world line
 * speaks only while SCO is on.
 * The shell never changes the
 * route — no startBluetoothSco,
 * stopBluetoothSco or
 * setBluetoothScoOn; the route
 * is the platform's and the
 * holding app's call.
 *
 * An unread state (a refused
 * read) reads unknown and never
 * alarms. Unknown is not off.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The Bluetooth SCO route, as the shell classifies it. */
enum class BluetoothScoState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** isBluetoothScoOn: voice rides the SCO link. */
    ON,

    /** SCO is not the voice route. */
    OFF,
}

/**
 * Classify one platform read of
 * isBluetoothScoOn. The raw
 * answer arrives as a Boolean
 * so this half stays pure; null
 * for a refused read is
 * UNKNOWN, never guessed at.
 * Confirmed in the android-34
 * jar via javap:
 * isBluetoothScoOn(),
 * ACTION_SCO_AUDIO_STATE_UPDATED
 * ("android.media.ACTION_SCO_AUDIO_STATE_UPDATED"),
 * SCO_AUDIO_STATE_DISCONNECTED 0,
 * CONNECTED 1, CONNECTING 2,
 * ERROR -1, and start/stop/
 * setBluetoothScoOn exist
 * (never called).
 */
fun bluetoothScoState(
    rawOn: Boolean?,
): BluetoothScoState = when (rawOn) {
    true -> BluetoothScoState.ON
    false -> BluetoothScoState.OFF
    null -> BluetoothScoState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun bluetoothScoIsWarning(
    state: BluetoothScoState,
): Boolean =
    state == BluetoothScoState.ON

/**
 * The flat status line's
 * Bluetooth SCO word, always shown.
 */
fun bluetoothScoStatusWord(
    state: BluetoothScoState,
): String = when (state) {
    BluetoothScoState.UNKNOWN -> "unknown"
    BluetoothScoState.ON -> "on"
    BluetoothScoState.OFF -> "off"
}

/**
 * The in-world status suffix:
 * only an SCO-held route speaks.
 * OFF and UNKNOWN say nothing.
 */
fun bluetoothScoLoopLine(
    state: BluetoothScoState,
): String = when (state) {
    BluetoothScoState.ON ->
        " — BLUETOOTH SCO ON"
    BluetoothScoState.UNKNOWN,
    BluetoothScoState.OFF -> ""
}
