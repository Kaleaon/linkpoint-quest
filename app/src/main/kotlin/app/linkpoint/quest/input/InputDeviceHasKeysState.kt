package app.linkpoint.quest.input

/**
 * M6 step 1040 — the input device has-keys state contract,
 * pure decision half (docs/M6-INPUT-DEVICE-HAS-KEYS-STATE.md).
 *
 * Step 1039 named InputDevice.hasKeys next. It was still
 * unread (grep confirmed; no hasKeys hits in the shell).
 * hasKeys(int...) dates to API 19 in api-versions.xml, below
 * minSdk 29, so no guard is needed. It takes keycode varargs,
 * so the survey must pick the honest keycode to ask about:
 * KeyEvent.KEYCODE_BUTTON_A (since API 9), the primary
 * controller button a Quest viewer cares about — whether an
 * enumerated device answers for that button at all is the
 * question, not which answer it gives. It needs a device,
 * and no device may be invented: the honest shape enumerates
 * InputDevice.getDeviceIds() and, only if non-empty, asks
 * getDevice(firstId) hasKeys(KEYCODE_BUTTON_A) — a device
 * the platform itself just named. It can say whether an
 * enumerated input device answers the has-keys question,
 * which the lights-manager word (step 1039) does not say.
 * Like that word, the platform answer here is an object: a
 * non-null answer array is a reported answer, while a null
 * array, a refused read, a null device, or an empty
 * enumeration is UNKNOWN — never absent, because no array
 * named is not proof no keys exist. The answer array itself,
 * the device, and the id are never stored or shown: only
 * whether the call answered with an array survives the read.
 * No state speaks in-world: flat word only. The shell never
 * registers a listener and never refuses a login over this
 * word. No listener: the read lands at create and on resume.
 * Reading needs no permission; the manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Input device has-keys, as classified. */
enum class InputDeviceHasKeysState {
    /** No read, refused, null device/array, empty ids. */
    UNKNOWN,

    /** The first enumerated device answered with an array. */
    REPORTED,
}

/**
 * Classify one platform read of the first enumerated input
 * device's has-keys answer. True (the call answered with a
 * non-null array, folded to true by the caller with the
 * array discarded) is REPORTED; false or null (refused
 * read, null device or array, empty enumeration) is
 * UNKNOWN, never absent. The array, device, and id are
 * never stored or shown.
 */
fun inputDeviceHasKeysState(
    reported: Boolean?,
): InputDeviceHasKeysState = when (reported) {
    true -> InputDeviceHasKeysState.REPORTED
    else -> InputDeviceHasKeysState.UNKNOWN
}

/** Whether the state earns the in-world word: none — flat word only. */
fun inputDeviceHasKeysIsNoted(
    state: InputDeviceHasKeysState,
): Boolean = false

/** The flat status word, always shown. */
fun inputDeviceHasKeysStatusWord(
    state: InputDeviceHasKeysState,
): String = when (state) {
    InputDeviceHasKeysState.UNKNOWN -> "unknown"
    InputDeviceHasKeysState.REPORTED -> "reported"
}

/** The in-world suffix: always empty — flat word only. */
fun inputDeviceHasKeysLoopLine(
    state: InputDeviceHasKeysState,
): String = ""
