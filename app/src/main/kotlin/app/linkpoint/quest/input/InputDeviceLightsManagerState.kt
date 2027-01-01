package app.linkpoint.quest.input

/**
 * M6 step 1039 — the input device lights manager state contract,
 * pure decision half (docs/M6-INPUT-DEVICE-LIGHTS-MANAGER-STATE.md).
 *
 * Step 1038 named InputDevice.getLightsManager next. It was still
 * unread (grep confirmed; no getLightsManager hits in the shell).
 * getLightsManager dates to API 31 in api-versions.xml, above
 * minSdk 29, so the read is guarded and below API 31 it is null.
 * It needs a device, and no device may be invented: the honest shape enumerates
 * InputDevice.getDeviceIds() and, only if non-empty, asks
 * getDevice(firstId) for its lights manager — a device the
 * platform itself just named. It can say whether an enumerated input
 * device answers with a lights manager, which the key-character-map
 * word (step 1038) does not say. Like that word, the platform
 * answer here is an object: a non-null manager is a reported
 * answer, while a null manager, a refused read, a null device,
 * an older platform, or an empty enumeration is UNKNOWN — never absent, because no manager named is
 * not proof none exists. The manager itself, the device, and the id are
 * never stored or shown: only whether the call answered with a manager
 * survives the read. No state speaks in-world: flat word only. The
 * shell never registers a listener and never refuses a login over
 * this word. No listener: the read lands at create and on resume.
 * Reading needs no permission; the manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Input device lights manager, as classified. */
enum class InputDeviceLightsManagerState {
    /** No read, refused, null device/manager, older platform, empty ids. */
    UNKNOWN,

    /** The first enumerated device answered with a manager. */
    REPORTED,
}

/**
 * Classify one platform read of the first enumerated input device's
 * lights manager. True (the call answered with a non-null manager,
 * folded to true by the caller with the manager discarded) is
 * REPORTED; false or null (refused read, null device or manager,
 * older platform, empty enumeration) is UNKNOWN, never absent.
 * The manager, device, and id
 * are never stored or shown.
 */
fun inputDeviceLightsManagerState(
    reported: Boolean?,
): InputDeviceLightsManagerState = when (reported) {
    true -> InputDeviceLightsManagerState.REPORTED
    else -> InputDeviceLightsManagerState.UNKNOWN
}

/** Whether the state earns the in-world word: none — flat word only. */
fun inputDeviceLightsManagerIsNoted(
    state: InputDeviceLightsManagerState,
): Boolean = false

/** The flat status word, always shown. */
fun inputDeviceLightsManagerStatusWord(
    state: InputDeviceLightsManagerState,
): String = when (state) {
    InputDeviceLightsManagerState.UNKNOWN -> "unknown"
    InputDeviceLightsManagerState.REPORTED -> "reported"
}

/** The in-world suffix: always empty — flat word only. */
fun inputDeviceLightsManagerLoopLine(
    state: InputDeviceLightsManagerState,
): String = ""
