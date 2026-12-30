package app.linkpoint.quest.haptics

/**
 * M6 step 1022 — the input
 * device vibrator state
 * contract, pure decision
 * half
 * (docs/M6-INPUT-DEVICE-VIBRATOR-STATE.md).
 *
 * Step 1021 named
 * InputDevice.getVibrator
 * next. It was still unread
 * as an InputDevice getter
 * (grep confirmed; the only
 * getVibrator hits were
 * VibratorManager's, steps
 * 1019-1020).
 * getVibrator dates to API
 * 16 in api-versions.xml,
 * below minSdk 29, so no
 * guard is needed; it was
 * deprecated in API 31 in
 * favour of
 * getVibratorManager (step
 * 1021), and this word says
 * so rather than pretending
 * otherwise. It needs a
 * device, and no device may
 * be invented: the honest
 * shape enumerates
 * InputDevice.getDeviceIds()
 * and, only if non-empty,
 * asks getDevice(firstId)
 * for its vibrator — a
 * device the platform
 * itself just named. It can
 * say whether an enumerated
 * input device hands back a
 * (legacy) vibrator, which
 * the manager word (step
 * 1021) does not say. The
 * vibrator, the device, the
 * id, and the count are
 * never stored or shown and
 * nothing is ever vibrated
 * through it: only the flat
 * word survives. A
 * handed-back vibrator is
 * REPORTED. A refused read,
 * a null device, a null
 * vibrator, or an empty
 * enumeration is UNKNOWN —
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

/** Input device vibrator, as classified. */
enum class InputDeviceVibratorState {
    /** No read, refused, null, or empty ids. */
    UNKNOWN,

    /** The first enumerated device handed back a vibrator. */
    REPORTED,
}

/**
 * Classify one platform read
 * of the first enumerated
 * input device's vibrator.
 * True (a vibrator was
 * handed back) is REPORTED;
 * false or null (refused
 * read, null device, null
 * vibrator, empty
 * enumeration) is UNKNOWN,
 * never absent. The
 * vibrator, device, id, and
 * count are never stored or
 * shown.
 */
fun inputDeviceVibratorState(
    reported: Boolean?,
): InputDeviceVibratorState = when (reported) {
    true -> InputDeviceVibratorState.REPORTED
    else -> InputDeviceVibratorState.UNKNOWN
}

/**
 * Whether the state earns
 * the in-world word: none —
 * flat word only.
 */
fun inputDeviceVibratorIsNoted(
    state: InputDeviceVibratorState,
): Boolean = false

/** The flat status word, always shown. */
fun inputDeviceVibratorStatusWord(
    state: InputDeviceVibratorState,
): String = when (state) {
    InputDeviceVibratorState.UNKNOWN -> "unknown"
    InputDeviceVibratorState.REPORTED -> "reported"
}

/**
 * The in-world suffix:
 * always empty — flat word
 * only.
 */
fun inputDeviceVibratorLoopLine(
    state: InputDeviceVibratorState,
): String = ""
