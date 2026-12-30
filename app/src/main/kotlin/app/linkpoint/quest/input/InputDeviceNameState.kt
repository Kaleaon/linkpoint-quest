package app.linkpoint.quest.input

/**
 * M6 step 1026 — the input
 * device name state
 * contract, pure decision
 * half
 * (docs/M6-INPUT-DEVICE-NAME-STATE.md).
 *
 * Step 1025 named
 * InputDevice.getName
 * next. It was still unread
 * (grep confirmed; only
 * targetName hits, no
 * InputDevice name read).
 * getName carries no
 * since entry in
 * api-versions.xml (the
 * class dates to API 9),
 * below
 * minSdk 29, so no guard
 * is needed. It needs a
 * device, and no device
 * may be invented: the
 * honest shape enumerates
 * InputDevice.getDeviceIds()
 * and, only if non-empty,
 * asks getDevice(firstId)
 * for its name — a
 * device the platform
 * itself just named. It
 * can say whether an
 * enumerated input device
 * hands back a name,
 * which the descriptor
 * word (step 1025) does not
 * say. The name is
 * identity-ish, so it is
 * never stored or shown:
 * only whether it came back
 * non-null and non-empty
 * survives the read, beside
 * the device, the id, and
 * the count, which are
 * likewise never stored or
 * shown. A handed-back
 * non-empty name is
 * REPORTED. A refused
 * read, a null device, a
 * null or empty name,
 * or an empty enumeration
 * is UNKNOWN — never
 * absent, because no
 * answer named is not an
 * empty answer. No state
 * speaks in-world: flat
 * word only. The shell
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

/** Input device name, as classified. */
enum class InputDeviceNameState {
    /** No read, refused, null, empty name, or empty ids. */
    UNKNOWN,

    /** The first enumerated device handed back a non-empty name. */
    REPORTED,
}

/**
 * Classify one platform read
 * of the first enumerated
 * input device's name.
 * True (a non-null,
 * non-empty name was
 * handed back) is REPORTED;
 * false or null (refused
 * read, null device, null
 * or empty name,
 * empty enumeration) is
 * UNKNOWN, never absent.
 * The name, device,
 * id, and count are never
 * stored or shown.
 */
fun inputDeviceNameState(
    reported: Boolean?,
): InputDeviceNameState = when (reported) {
    true -> InputDeviceNameState.REPORTED
    else -> InputDeviceNameState.UNKNOWN
}

/**
 * Whether the state earns
 * the in-world word: none —
 * flat word only.
 */
fun inputDeviceNameIsNoted(
    state: InputDeviceNameState,
): Boolean = false

/** The flat status word, always shown. */
fun inputDeviceNameStatusWord(
    state: InputDeviceNameState,
): String = when (state) {
    InputDeviceNameState.UNKNOWN -> "unknown"
    InputDeviceNameState.REPORTED -> "reported"
}

/**
 * The in-world suffix:
 * always empty — flat word
 * only.
 */
fun inputDeviceNameLoopLine(
    state: InputDeviceNameState,
): String = ""
