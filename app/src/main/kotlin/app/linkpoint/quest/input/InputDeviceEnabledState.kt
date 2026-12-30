package app.linkpoint.quest.input

/**
 * M6 step 1034 — the input device enabled state contract,
 * pure decision half (docs/M6-INPUT-DEVICE-ENABLED-STATE.md).
 *
 * Step 1033 named InputDevice.isEnabled next. It was still
 * unread (grep confirmed; no InputDevice isEnabled hits in the shell).
 * isEnabled dates to API 27 in api-versions.xml, below
 * minSdk 29, so no guard is needed. It needs a device, and no device
 * may be invented: the honest shape enumerates
 * InputDevice.getDeviceIds() and, only if non-empty, asks
 * getDevice(firstId) whether it is enabled — a device the
 * platform itself just named. It can say whether an enumerated input
 * device answers the enabled question, which the microphone
 * word (step 1033) does not say. Like that word, the platform
 * answer here is boolean: both true (the device is enabled)
 * and false (it is not) are legitimate reported answers, because
 * reported means the call answered at all. So only a refused read,
 * a null device, or an empty enumeration is UNKNOWN — never absent,
 * because no answer named is not an empty answer. The enabled
 * value itself, the device, and the id are never stored or
 * shown: only whether the call answered survives the read. No state
 * speaks in-world: flat word only. The shell never registers a
 * listener and never refuses a login over this word. No listener:
 * the read lands at create and on resume. Reading needs no
 * permission; the manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Input device enabled, as classified. */
enum class InputDeviceEnabledState {
    /** No read, refused, null device, or empty ids. */
    UNKNOWN,

    /** The first enumerated device answered isEnabled. */
    REPORTED,
}

/**
 * Classify one platform read of the first enumerated input device's
 * enabled value. True (the call answered at all — both an
 * enabled true and a disabled false from the platform
 * are legitimate reported answers, folded to true by the caller
 * with the value discarded) is REPORTED; false or null (refused
 * read, null device, empty enumeration) is UNKNOWN, never absent.
 * The enabled value, device, and id are never stored or shown.
 */
fun inputDeviceEnabledState(
    reported: Boolean?,
): InputDeviceEnabledState = when (reported) {
    true -> InputDeviceEnabledState.REPORTED
    else -> InputDeviceEnabledState.UNKNOWN
}

/** Whether the state earns the in-world word: none — flat word only. */
fun inputDeviceEnabledIsNoted(
    state: InputDeviceEnabledState,
): Boolean = false

/** The flat status word, always shown. */
fun inputDeviceEnabledStatusWord(
    state: InputDeviceEnabledState,
): String = when (state) {
    InputDeviceEnabledState.UNKNOWN -> "unknown"
    InputDeviceEnabledState.REPORTED -> "reported"
}

/** The in-world suffix: always empty — flat word only. */
fun inputDeviceEnabledLoopLine(
    state: InputDeviceEnabledState,
): String = ""
