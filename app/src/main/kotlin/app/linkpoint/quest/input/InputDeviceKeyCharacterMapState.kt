package app.linkpoint.quest.input

/**
 * M6 step 1038 — the input device key character map state contract,
 * pure decision half (docs/M6-INPUT-DEVICE-KEY-CHARACTER-MAP-STATE.md).
 *
 * Step 1037 named InputDevice.getKeyCharacterMap next. It was still
 * unread (grep confirmed; no getKeyCharacterMap hits in the shell).
 * getKeyCharacterMap carries no since in api-versions.xml (it predates
 * the recorded levels; InputDevice itself dates to API 9), below
 * minSdk 29, so no guard is needed. It needs a device, and no device
 * may be invented: the honest shape enumerates
 * InputDevice.getDeviceIds() and, only if non-empty, asks
 * getDevice(firstId) for its key character map — a device the
 * platform itself just named. It can say whether an enumerated input
 * device answers with a key character map, which the supports-source
 * word (step 1037) does not say. Unlike that word, the platform
 * answer here is an object: a non-null map is a reported answer,
 * while a null map, a refused read, a null device, or an empty
 * enumeration is UNKNOWN — never absent, because no map named is
 * not proof none exists. The map itself, the device, and the id are
 * never stored or shown: only whether the call answered with a map
 * survives the read. No state speaks in-world: flat word only. The
 * shell never registers a listener and never refuses a login over
 * this word. No listener: the read lands at create and on resume.
 * Reading needs no permission; the manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Input device key character map, as classified. */
enum class InputDeviceKeyCharacterMapState {
    /** No read, refused, null device/map, or empty ids. */
    UNKNOWN,

    /** The first enumerated device answered with a map. */
    REPORTED,
}

/**
 * Classify one platform read of the first enumerated input device's
 * key character map. True (the call answered with a non-null map,
 * folded to true by the caller with the map discarded) is REPORTED;
 * false or null (refused read, null device or map, empty
 * enumeration) is UNKNOWN, never absent. The map, device, and id
 * are never stored or shown.
 */
fun inputDeviceKeyCharacterMapState(
    reported: Boolean?,
): InputDeviceKeyCharacterMapState = when (reported) {
    true -> InputDeviceKeyCharacterMapState.REPORTED
    else -> InputDeviceKeyCharacterMapState.UNKNOWN
}

/** Whether the state earns the in-world word: none — flat word only. */
fun inputDeviceKeyCharacterMapIsNoted(
    state: InputDeviceKeyCharacterMapState,
): Boolean = false

/** The flat status word, always shown. */
fun inputDeviceKeyCharacterMapStatusWord(
    state: InputDeviceKeyCharacterMapState,
): String = when (state) {
    InputDeviceKeyCharacterMapState.UNKNOWN -> "unknown"
    InputDeviceKeyCharacterMapState.REPORTED -> "reported"
}

/** The in-world suffix: always empty — flat word only. */
fun inputDeviceKeyCharacterMapLoopLine(
    state: InputDeviceKeyCharacterMapState,
): String = ""
