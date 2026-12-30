package app.linkpoint.quest.haptics

/**
 * M6 step 1021 — the input
 * device vibrator manager
 * state contract, pure
 * decision half
 * (docs/M6-INPUT-DEVICE-VIBRATOR-MANAGER-STATE.md).
 *
 * Step 1020 named the
 * InputDevice vibrator
 * getters next, with
 * VibratorManager's own
 * getters exhausted
 * (vibrate/cancel are
 * actions, never probe).
 * InputDevice was still
 * unread (grep confirmed,
 * case-insensitive, no
 * hits). getVibratorManager
 * dates to API 31 in
 * api-versions.xml, above
 * minSdk 29, so the
 * activity read is guarded.
 * It needs a device, and no
 * device may be invented:
 * the honest shape
 * enumerates
 * InputDevice.getDeviceIds()
 * and, only if non-empty,
 * asks getDevice(firstId)
 * for its vibrator manager
 * — a device the platform
 * itself just named. It can
 * say whether an enumerated
 * input device hands back a
 * vibrator manager, which
 * the system-service words
 * (steps 1018-1020) do not
 * say. The manager, the
 * device, the id, and the
 * count are never stored or
 * shown and nothing is ever
 * vibrated through it: only
 * the flat word survives. A
 * handed-back manager is
 * REPORTED. A refused read,
 * a null device, a null
 * manager, an empty
 * enumeration, or a device
 * below API 31 is UNKNOWN —
 * never absent, because no
 * answer named is not an
 * empty answer. No state
 * speaks in-world: flat
 * word only. The shell
 * never vibrates anything
 * and never refuses a login
 * over this word. No
 * listener: the read lands
 * at create and on resume.
 * Reading needs no
 * permission; the manifest
 * is untouched.
 *
 * UNVERIFIED-ON-DEVICE until
 * a real Quest runs it.
 */

/** Input device vibrator manager, as classified. */
enum class InputDeviceVibratorManagerState {
    /** No read, refused, null, empty ids, or below API 31. */
    UNKNOWN,

    /** The first enumerated device handed back a manager. */
    REPORTED,
}

/**
 * Classify one platform read
 * of the first enumerated
 * input device's vibrator
 * manager. True (a manager
 * was handed back) is
 * REPORTED; false or null
 * (refused read, null
 * device, null manager,
 * empty enumeration, below
 * API 31) is UNKNOWN, never
 * absent. The manager,
 * device, id, and count are
 * never stored or shown.
 */
fun inputDeviceVibratorManagerState(
    reported: Boolean?,
): InputDeviceVibratorManagerState = when (reported) {
    true -> InputDeviceVibratorManagerState.REPORTED
    else -> InputDeviceVibratorManagerState.UNKNOWN
}

/**
 * Whether the state earns
 * the in-world word: none —
 * flat word only.
 */
fun inputDeviceVibratorManagerIsNoted(
    state: InputDeviceVibratorManagerState,
): Boolean = false

/** The flat status word, always shown. */
fun inputDeviceVibratorManagerStatusWord(
    state: InputDeviceVibratorManagerState,
): String = when (state) {
    InputDeviceVibratorManagerState.UNKNOWN -> "unknown"
    InputDeviceVibratorManagerState.REPORTED -> "reported"
}

/**
 * The in-world suffix:
 * always empty — flat word
 * only.
 */
fun inputDeviceVibratorManagerLoopLine(
    state: InputDeviceVibratorManagerState,
): String = ""
