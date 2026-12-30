package app.linkpoint.quest.input

/**
 * M6 step 1037 — the input device supports source state contract,
 * pure decision half (docs/M6-INPUT-DEVICE-SUPPORTS-SOURCE-STATE.md).
 *
 * Step 1036 named InputDevice.supportsSource next. It was still
 * unread (grep confirmed; no supportsSource hits in the shell).
 * supportsSource dates to API 21 in api-versions.xml, below
 * minSdk 29, so no guard is needed. It needs a device, and no device
 * may be invented: the honest shape enumerates
 * InputDevice.getDeviceIds() and, only if non-empty, asks
 * getDevice(firstId) whether it supports SOURCE_ANY — a device the
 * platform itself just named. It can say whether an enumerated input
 * device answers the supports-source question, which the virtual
 * word (step 1035) does not say. Like that word, the platform
 * answer here is boolean: both true (it supports some source)
 * and false (it supports none) are legitimate reported answers, because
 * reported means the call answered at all. So only a refused read,
 * a null device, or an empty enumeration is UNKNOWN — never absent,
 * because no answer named is not an empty answer. The supports-source
 * value itself, the device, and the id are never stored or
 * shown: only whether the call answered survives the read. No state
 * speaks in-world: flat word only. The shell never registers a
 * listener and never refuses a login over this word. No listener:
 * the read lands at create and on resume. Reading needs no
 * permission; the manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Input device supports source, as classified. */
enum class InputDeviceSupportsSourceState {
    /** No read, refused, null device, or empty ids. */
    UNKNOWN,

    /** The first enumerated device answered supportsSource. */
    REPORTED,
}

/**
 * Classify one platform read of the first enumerated input device's
 * supports-source value. True (the call answered at all — both a
 * supports true and a supports-none false from the platform
 * are legitimate reported answers, folded to true by the caller
 * with the value discarded) is REPORTED; false or null (refused
 * read, null device, empty enumeration) is UNKNOWN, never absent.
 * The supports-source value, device, and id are never stored or shown.
 */
fun inputDeviceSupportsSourceState(
    reported: Boolean?,
): InputDeviceSupportsSourceState = when (reported) {
    true -> InputDeviceSupportsSourceState.REPORTED
    else -> InputDeviceSupportsSourceState.UNKNOWN
}

/** Whether the state earns the in-world word: none — flat word only. */
fun inputDeviceSupportsSourceIsNoted(
    state: InputDeviceSupportsSourceState,
): Boolean = false

/** The flat status word, always shown. */
fun inputDeviceSupportsSourceStatusWord(
    state: InputDeviceSupportsSourceState,
): String = when (state) {
    InputDeviceSupportsSourceState.UNKNOWN -> "unknown"
    InputDeviceSupportsSourceState.REPORTED -> "reported"
}

/** The in-world suffix: always empty — flat word only. */
fun inputDeviceSupportsSourceLoopLine(
    state: InputDeviceSupportsSourceState,
): String = ""
