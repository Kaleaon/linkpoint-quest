package app.linkpoint.quest.input

/**
 * M6 step 1030 — the input
 * device keyboard type state
 * contract, pure decision
 * half
 * (docs/M6-INPUT-DEVICE-KEYBOARD-TYPE-STATE.md).
 *
 * Step 1029 named
 * InputDevice.getKeyboardType
 * next. It was still unread
 * (grep confirmed; no
 * getKeyboardType hits in
 * the shell).
 * getKeyboardType carries
 * no since entry in
 * api-versions.xml and its
 * class dates to API 9,
 * below minSdk 29, so no
 * guard is needed. It
 * needs a device, and no
 * device may be invented:
 * the honest shape
 * enumerates
 * InputDevice.getDeviceIds()
 * and, only if non-empty,
 * asks getDevice(firstId)
 * for its keyboard type — a
 * device the platform
 * itself just named. It
 * can say whether an
 * enumerated input device
 * hands back a recognised
 * keyboard type, which the
 * vendor id word (step 1029)
 * does not say. Unlike the
 * vendor and product ids,
 * where zero means unset,
 * zero here is a legitimate
 * reported value:
 * KEYBOARD_TYPE_NONE is 0,
 * KEYBOARD_TYPE_NON_ALPHABETIC
 * is 1, and
 * KEYBOARD_TYPE_ALPHABETIC
 * is 2 (javap -constants,
 * android-34). So reported
 * means the value handed
 * back is one of those
 * three known constants,
 * zero included; an
 * unrecognised value is
 * not a keyboard type this
 * shell can name. The
 * keyboard type value
 * itself is never stored
 * or shown: only whether
 * it came back recognised
 * survives the read,
 * beside the device, the
 * id, and the count, which
 * are likewise never
 * stored or shown. A
 * handed-back recognised
 * keyboard type is
 * REPORTED. A refused
 * read, a null device, an
 * unrecognised value, or
 * an empty enumeration is
 * UNKNOWN — never absent,
 * because no answer named
 * is not an empty answer.
 * No state speaks in-world:
 * flat word only. The shell
 * never registers a
 * listener and never
 * refuses a login over
 * this word. No listener:
 * the read lands at create
 * and on resume. Reading
 * needs no permission;
 * the manifest is
 * untouched.
 *
 * UNVERIFIED-ON-DEVICE until
 * a real Quest runs it.
 */

/** Input device keyboard type, as classified. */
enum class InputDeviceKeyboardTypeState {
    /** No read, refused, null, unrecognised, or empty ids. */
    UNKNOWN,

    /** The first enumerated device handed back a known keyboard type. */
    REPORTED,
}

/**
 * Classify one platform read
 * of the first enumerated
 * input device's keyboard
 * type. True (a recognised
 * keyboard type was handed
 * back — KEYBOARD_TYPE_NONE,
 * KEYBOARD_TYPE_NON_ALPHABETIC,
 * or KEYBOARD_TYPE_ALPHABETIC,
 * zero included) is
 * REPORTED; false or null
 * (refused read, null
 * device, unrecognised
 * value, empty enumeration)
 * is UNKNOWN, never absent.
 * The keyboard type value,
 * device, id, and count are
 * never stored or shown.
 */
fun inputDeviceKeyboardTypeState(
    reported: Boolean?,
): InputDeviceKeyboardTypeState = when (reported) {
    true -> InputDeviceKeyboardTypeState.REPORTED
    else -> InputDeviceKeyboardTypeState.UNKNOWN
}

/**
 * Whether the state earns
 * the in-world word: none —
 * flat word only.
 */
fun inputDeviceKeyboardTypeIsNoted(
    state: InputDeviceKeyboardTypeState,
): Boolean = false

/** The flat status word, always shown. */
fun inputDeviceKeyboardTypeStatusWord(
    state: InputDeviceKeyboardTypeState,
): String = when (state) {
    InputDeviceKeyboardTypeState.UNKNOWN -> "unknown"
    InputDeviceKeyboardTypeState.REPORTED -> "reported"
}

/**
 * The in-world suffix:
 * always empty — flat word
 * only.
 */
fun inputDeviceKeyboardTypeLoopLine(
    state: InputDeviceKeyboardTypeState,
): String = ""
