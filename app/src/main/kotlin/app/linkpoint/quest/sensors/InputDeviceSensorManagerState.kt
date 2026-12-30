package app.linkpoint.quest.sensors

/**
 * M6 step 1023 — the input
 * device sensor manager
 * state contract, pure
 * decision half
 * (docs/M6-INPUT-DEVICE-SENSOR-MANAGER-STATE.md).
 *
 * Step 1022 named
 * InputDevice.getSensorManager
 * next. It was still unread
 * (grep confirmed; no
 * SensorManager hits at
 * all, and no sensor
 * package existed — this
 * file opens quest/sensors).
 * getSensorManager dates
 * to API 31 in
 * api-versions.xml, above
 * minSdk 29, so the read
 * is guarded SDK_INT >= 31.
 * It needs a device, and
 * no device may be
 * invented: the honest
 * shape enumerates
 * InputDevice.getDeviceIds()
 * and, only if non-empty,
 * asks getDevice(firstId)
 * for its sensor manager —
 * a device the platform
 * itself just named. It
 * can say whether an
 * enumerated input device
 * hands back a sensor
 * manager, which the
 * vibrator words (steps
 * 1021-1022) do not say.
 * The manager, the device,
 * the id, and the count
 * are never stored or
 * shown and no sensor is
 * ever registered through
 * it: only the flat word
 * survives. A handed-back
 * manager is REPORTED. A
 * refused read, a null
 * device, a null manager,
 * an empty enumeration,
 * or a below-API-31 device
 * is UNKNOWN — never
 * absent, because no
 * answer named is not an
 * empty answer. No state
 * speaks in-world: flat
 * word only. The shell
 * never registers a sensor
 * listener and never
 * refuses a login over
 * this word. No listener:
 * the read lands at create
 * and on resume. Reading
 * needs no permission;
 * the manifest is
 * untouched.
 *
 * UNVERIFIED-ON-DEVICE until
 * a real Quest runs it.
 */

/** Input device sensor manager, as classified. */
enum class InputDeviceSensorManagerState {
    /** No read, refused, null, empty ids, or below API 31. */
    UNKNOWN,

    /** The first enumerated device handed back a sensor manager. */
    REPORTED,
}

/**
 * Classify one platform read
 * of the first enumerated
 * input device's sensor
 * manager. True (a manager
 * was handed back) is
 * REPORTED; false or null
 * (refused read, null
 * device, null manager,
 * empty enumeration, below
 * API 31) is UNKNOWN, never
 * absent. The manager,
 * device, id, and count are
 * never stored or shown.
 */
fun inputDeviceSensorManagerState(
    reported: Boolean?,
): InputDeviceSensorManagerState = when (reported) {
    true -> InputDeviceSensorManagerState.REPORTED
    else -> InputDeviceSensorManagerState.UNKNOWN
}

/**
 * Whether the state earns
 * the in-world word: none —
 * flat word only.
 */
fun inputDeviceSensorManagerIsNoted(
    state: InputDeviceSensorManagerState,
): Boolean = false

/** The flat status word, always shown. */
fun inputDeviceSensorManagerStatusWord(
    state: InputDeviceSensorManagerState,
): String = when (state) {
    InputDeviceSensorManagerState.UNKNOWN -> "unknown"
    InputDeviceSensorManagerState.REPORTED -> "reported"
}

/**
 * The in-world suffix:
 * always empty — flat word
 * only.
 */
fun inputDeviceSensorManagerLoopLine(
    state: InputDeviceSensorManagerState,
): String = ""
