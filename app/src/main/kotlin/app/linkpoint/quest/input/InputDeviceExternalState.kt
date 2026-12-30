package app.linkpoint.quest.input

/**
 * M6 step 1035 — the input device external state contract,
 * pure decision half (docs/M6-INPUT-DEVICE-EXTERNAL-STATE.md).
 *
 * Step 1034 named InputDevice.isExternal next. It was still
 * unread (grep confirmed; no InputDevice isExternal hits in the shell).
 * isExternal dates to API 29 in api-versions.xml, equal to
 * minSdk 29, so no guard is needed. It needs a device, and no device
 * may be invented: the honest shape enumerates
 * InputDevice.getDeviceIds() and, only if non-empty, asks
 * getDevice(firstId) whether it is external — a device the
 * platform itself just named. It can say whether an enumerated input
 * device answers the external question, which the enabled
 * word (step 1034) does not say. Like that word, the platform
 * answer here is boolean: both true (the device is external)
 * and false (it is internal) are legitimate reported answers, because
 * reported means the call answered at all. So only a refused read,
 * a null device, or an empty enumeration is UNKNOWN — never absent,
 * because no answer named is not an empty answer. The external
 * value itself, the device, and the id are never stored or
 * shown: only whether the call answered survives the read. No state
 * speaks in-world: flat word only. The shell never registers a
 * listener and never refuses a login over this word. No listener:
 * the read lands at create and on resume. Reading needs no
 * permission; the manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Input device external, as classified. */
enum class InputDeviceExternalState {
    /** No read, refused, null device, or empty ids. */
    UNKNOWN,

    /** The first enumerated device answered isExternal. */
    REPORTED,
}

/**
 * Classify one platform read of the first enumerated input device's
 * external value. True (the call answered at all — both an
 * external true and an internal false from the platform
 * are legitimate reported answers, folded to true by the caller
 * with the value discarded) is REPORTED; false or null (refused
 * read, null device, empty enumeration) is UNKNOWN, never absent.
 * The external value, device, and id are never stored or shown.
 */
fun inputDeviceExternalState(
    reported: Boolean?,
): InputDeviceExternalState = when (reported) {
    true -> InputDeviceExternalState.REPORTED
    else -> InputDeviceExternalState.UNKNOWN
}

/** Whether the state earns the in-world word: none — flat word only. */
fun inputDeviceExternalIsNoted(
    state: InputDeviceExternalState,
): Boolean = false

/** The flat status word, always shown. */
fun inputDeviceExternalStatusWord(
    state: InputDeviceExternalState,
): String = when (state) {
    InputDeviceExternalState.UNKNOWN -> "unknown"
    InputDeviceExternalState.REPORTED -> "reported"
}

/** The in-world suffix: always empty — flat word only. */
fun inputDeviceExternalLoopLine(
    state: InputDeviceExternalState,
): String = ""
