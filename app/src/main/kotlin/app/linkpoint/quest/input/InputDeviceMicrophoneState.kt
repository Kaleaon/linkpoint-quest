package app.linkpoint.quest.input

/**
 * M6 step 1033 — the input device microphone state contract,
 * pure decision half (docs/M6-INPUT-DEVICE-MICROPHONE-STATE.md).
 *
 * Step 1032 named InputDevice.hasMicrophone next. It was still
 * unread (grep confirmed; no hasMicrophone hits in the shell).
 * hasMicrophone dates to API 23 in api-versions.xml, below
 * minSdk 29, so no guard is needed. It needs a device, and no device
 * may be invented: the honest shape enumerates
 * InputDevice.getDeviceIds() and, only if non-empty, asks
 * getDevice(firstId) whether it has a microphone — a device the
 * platform itself just named. It can say whether an enumerated input
 * device answers the microphone question, which the controller
 * number word (step 1032) does not say. Unlike the controller
 * number, where only a recognised number counts, the platform
 * answer here is boolean: both true (the device has a microphone)
 * and false (it does not) are legitimate reported answers, because
 * reported means the call answered at all. So only a refused read,
 * a null device, or an empty enumeration is UNKNOWN — never absent,
 * because no answer named is not an empty answer. The microphone
 * presence value itself, the device, and the id are never stored or
 * shown: only whether the call answered survives the read. No state
 * speaks in-world: flat word only. The shell never registers a
 * listener and never refuses a login over this word. No listener:
 * the read lands at create and on resume. Reading needs no
 * permission; the manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Input device microphone, as classified. */
enum class InputDeviceMicrophoneState {
    /** No read, refused, null device, or empty ids. */
    UNKNOWN,

    /** The first enumerated device answered hasMicrophone. */
    REPORTED,
}

/**
 * Classify one platform read of the first enumerated input device's
 * microphone presence. True (the call answered at all — both a
 * has-microphone true and a no-microphone false from the platform
 * are legitimate reported answers, folded to true by the caller
 * with the value discarded) is REPORTED; false or null (refused
 * read, null device, empty enumeration) is UNKNOWN, never absent.
 * The presence value, device, and id are never stored or shown.
 */
fun inputDeviceMicrophoneState(
    reported: Boolean?,
): InputDeviceMicrophoneState = when (reported) {
    true -> InputDeviceMicrophoneState.REPORTED
    else -> InputDeviceMicrophoneState.UNKNOWN
}

/** Whether the state earns the in-world word: none — flat word only. */
fun inputDeviceMicrophoneIsNoted(
    state: InputDeviceMicrophoneState,
): Boolean = false

/** The flat status word, always shown. */
fun inputDeviceMicrophoneStatusWord(
    state: InputDeviceMicrophoneState,
): String = when (state) {
    InputDeviceMicrophoneState.UNKNOWN -> "unknown"
    InputDeviceMicrophoneState.REPORTED -> "reported"
}

/** The in-world suffix: always empty — flat word only. */
fun inputDeviceMicrophoneLoopLine(
    state: InputDeviceMicrophoneState,
): String = ""
