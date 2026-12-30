package app.linkpoint.quest.input

/**
 * M6 step 1036 — the input device virtual state contract,
 * pure decision half (docs/M6-INPUT-DEVICE-VIRTUAL-STATE.md).
 *
 * Step 1035 named InputDevice.isVirtual next. It was still
 * unread (grep confirmed; no InputDevice isVirtual hits in the shell).
 * isVirtual dates to API 16 in api-versions.xml, below
 * minSdk 29, so no guard is needed. It needs a device, and no device
 * may be invented: the honest shape enumerates
 * InputDevice.getDeviceIds() and, only if non-empty, asks
 * getDevice(firstId) whether it is virtual — a device the
 * platform itself just named. It can say whether an enumerated input
 * device answers the virtual question, which the external
 * word (step 1035) does not say. Like that word, the platform
 * answer here is boolean: both true (the device is virtual)
 * and false (it is physical) are legitimate reported answers, because
 * reported means the call answered at all. So only a refused read,
 * a null device, or an empty enumeration is UNKNOWN — never absent,
 * because no answer named is not an empty answer. The virtual
 * value itself, the device, and the id are never stored or
 * shown: only whether the call answered survives the read. No state
 * speaks in-world: flat word only. The shell never registers a
 * listener and never refuses a login over this word. No listener:
 * the read lands at create and on resume. Reading needs no
 * permission; the manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Input device virtual, as classified. */
enum class InputDeviceVirtualState {
    /** No read, refused, null device, or empty ids. */
    UNKNOWN,

    /** The first enumerated device answered isVirtual. */
    REPORTED,
}

/**
 * Classify one platform read of the first enumerated input device's
 * virtual value. True (the call answered at all — both an
 * virtual true and a physical false from the platform
 * are legitimate reported answers, folded to true by the caller
 * with the value discarded) is REPORTED; false or null (refused
 * read, null device, empty enumeration) is UNKNOWN, never absent.
 * The virtual value, device, and id are never stored or shown.
 */
fun inputDeviceVirtualState(
    reported: Boolean?,
): InputDeviceVirtualState = when (reported) {
    true -> InputDeviceVirtualState.REPORTED
    else -> InputDeviceVirtualState.UNKNOWN
}

/** Whether the state earns the in-world word: none — flat word only. */
fun inputDeviceVirtualIsNoted(
    state: InputDeviceVirtualState,
): Boolean = false

/** The flat status word, always shown. */
fun inputDeviceVirtualStatusWord(
    state: InputDeviceVirtualState,
): String = when (state) {
    InputDeviceVirtualState.UNKNOWN -> "unknown"
    InputDeviceVirtualState.REPORTED -> "reported"
}

/** The in-world suffix: always empty — flat word only. */
fun inputDeviceVirtualLoopLine(
    state: InputDeviceVirtualState,
): String = ""
