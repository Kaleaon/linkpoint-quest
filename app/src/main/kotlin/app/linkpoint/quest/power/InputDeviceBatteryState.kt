package app.linkpoint.quest.power

/**
 * M6 step 1024 — the input
 * device battery state
 * state contract, pure
 * decision half
 * (docs/M6-INPUT-DEVICE-BATTERY-STATE.md).
 *
 * Step 1023 named
 * InputDevice.getBatteryState
 * next. It was still unread
 * (grep confirmed; no
 * BatteryState hits at
 * only power/BatteryState
 * hits).
 * getBatteryState dates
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
 * for its battery state —
 * a device the platform
 * itself just named. It
 * can say whether an
 * enumerated input device
 * hands back a battery
 * state, which the
 * sensor-manager word (step
 * 1023) do not say.
 * The battery state, the device,
 * the id, and the count
 * are never stored or
 * shown and no battery level is
 * ever read out of
 * it: only the flat word
 * survives. A handed-back
 * manager is REPORTED. A
 * refused read, a null
 * device, a null battery state,
 * an empty enumeration,
 * or a below-API-31 device
 * is UNKNOWN — never
 * absent, because no
 * answer named is not an
 * empty answer. No state
 * speaks in-world: flat
 * word only. The shell
 * never registers a battery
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

/** Input device battery state, as classified. */
enum class InputDeviceBatteryState {
    /** No read, refused, null, empty ids, or below API 31. */
    UNKNOWN,

    /** The first enumerated device handed back a battery state. */
    REPORTED,
}

/**
 * Classify one platform read
 * of the first enumerated
 * input device's battery
 * state. True (a manager
 * was handed back) is
 * REPORTED; false or null
 * (refused read, null
 * device, null battery state,
 * empty enumeration, below
 * API 31) is UNKNOWN, never
 * absent. The manager,
 * device, id, and count are
 * never stored or shown.
 */
fun inputDeviceBatteryState(
    reported: Boolean?,
): InputDeviceBatteryState = when (reported) {
    true -> InputDeviceBatteryState.REPORTED
    else -> InputDeviceBatteryState.UNKNOWN
}

/**
 * Whether the state earns
 * the in-world word: none —
 * flat word only.
 */
fun inputDeviceBatteryIsNoted(
    state: InputDeviceBatteryState,
): Boolean = false

/** The flat status word, always shown. */
fun inputDeviceBatteryStatusWord(
    state: InputDeviceBatteryState,
): String = when (state) {
    InputDeviceBatteryState.UNKNOWN -> "unknown"
    InputDeviceBatteryState.REPORTED -> "reported"
}

/**
 * The in-world suffix:
 * always empty — flat word
 * only.
 */
fun inputDeviceBatteryLoopLine(
    state: InputDeviceBatteryState,
): String = ""
