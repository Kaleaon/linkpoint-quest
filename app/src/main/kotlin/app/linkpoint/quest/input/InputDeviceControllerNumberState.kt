package app.linkpoint.quest.input

/**
 * M6 step 1032 — the input device controller number state contract,
 * pure decision half (docs/M6-INPUT-DEVICE-CONTROLLER-NUMBER-STATE.md).
 *
 * Step 1031 named InputDevice.getControllerNumber next. It was still
 * unread (grep confirmed; no getControllerNumber hits in the shell).
 * getControllerNumber dates to API 19 in api-versions.xml, below
 * minSdk 29, so no guard is needed. It needs a device, and no device
 * may be invented: the honest shape enumerates
 * InputDevice.getDeviceIds() and, only if non-empty, asks
 * getDevice(firstId) for its controller number — a device the
 * platform itself just named. It can say whether an enumerated input
 * device hands back its controller number, which the motion ranges
 * word (step 1031) does not say. Unlike a zero vendor or product id,
 * where zero means unset, zero here is a legitimate reported value:
 * the platform assigns 0 to every device that is not a gamepad or
 * joystick, and a unique positive number to each gamepad or joystick.
 * So reported means a recognised number was handed back, zero
 * included; only a refused read, a null device, a negative
 * (unrecognised) number, or an empty enumeration is UNKNOWN — never
 * absent, because no answer named is not an empty answer. The number
 * itself, the device, and the id are never stored or shown: only
 * whether a recognised number came back survives the read. No state
 * speaks in-world: flat word only. The shell never registers a
 * listener and never refuses a login over this word. No listener:
 * the read lands at create and on resume. Reading needs no
 * permission; the manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Input device controller number, as classified. */
enum class InputDeviceControllerNumberState {
    /** No read, refused, null device, negative, or empty ids. */
    UNKNOWN,

    /** The first enumerated device handed back a recognised number. */
    REPORTED,
}

/**
 * Classify one platform read of the first enumerated input device's
 * controller number. True (a recognised number was handed back, zero
 * included — zero is the platform's own assignment for a device that
 * is not a gamepad or joystick) is REPORTED; false or null (refused
 * read, null device, negative number, empty enumeration) is UNKNOWN,
 * never absent. The number, device, and id are never stored or shown.
 */
fun inputDeviceControllerNumberState(
    reported: Boolean?,
): InputDeviceControllerNumberState = when (reported) {
    true -> InputDeviceControllerNumberState.REPORTED
    else -> InputDeviceControllerNumberState.UNKNOWN
}

/** Whether the state earns the in-world word: none — flat word only. */
fun inputDeviceControllerNumberIsNoted(
    state: InputDeviceControllerNumberState,
): Boolean = false

/** The flat status word, always shown. */
fun inputDeviceControllerNumberStatusWord(
    state: InputDeviceControllerNumberState,
): String = when (state) {
    InputDeviceControllerNumberState.UNKNOWN -> "unknown"
    InputDeviceControllerNumberState.REPORTED -> "reported"
}

/** The in-world suffix: always empty — flat word only. */
fun inputDeviceControllerNumberLoopLine(
    state: InputDeviceControllerNumberState,
): String = ""
