package app.linkpoint.quest.input

/**
 * M6 step 1025 — the input
 * device descriptor state
 * contract, pure decision
 * half
 * (docs/M6-INPUT-DEVICE-DESCRIPTOR-STATE.md).
 *
 * Step 1024 named
 * InputDevice.getDescriptor
 * next. It was still unread
 * (grep confirmed; no
 * descriptor hits at all).
 * getDescriptor dates to
 * API 16 in
 * api-versions.xml, below
 * minSdk 29, so no guard
 * is needed. It needs a
 * device, and no device
 * may be invented: the
 * honest shape enumerates
 * InputDevice.getDeviceIds()
 * and, only if non-empty,
 * asks getDevice(firstId)
 * for its descriptor — a
 * device the platform
 * itself just named. It
 * can say whether an
 * enumerated input device
 * hands back a descriptor,
 * which the battery-state
 * word (step 1024) does not
 * say. The descriptor is
 * identity-ish, so it is
 * never stored or shown:
 * only whether it came back
 * non-null and non-empty
 * survives the read, beside
 * the device, the id, and
 * the count, which are
 * likewise never stored or
 * shown. A handed-back
 * non-empty descriptor is
 * REPORTED. A refused
 * read, a null device, a
 * null or empty descriptor,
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

/** Input device descriptor, as classified. */
enum class InputDeviceDescriptorState {
    /** No read, refused, null, empty descriptor, or empty ids. */
    UNKNOWN,

    /** The first enumerated device handed back a non-empty descriptor. */
    REPORTED,
}

/**
 * Classify one platform read
 * of the first enumerated
 * input device's descriptor.
 * True (a non-null,
 * non-empty descriptor was
 * handed back) is REPORTED;
 * false or null (refused
 * read, null device, null
 * or empty descriptor,
 * empty enumeration) is
 * UNKNOWN, never absent.
 * The descriptor, device,
 * id, and count are never
 * stored or shown.
 */
fun inputDeviceDescriptorState(
    reported: Boolean?,
): InputDeviceDescriptorState = when (reported) {
    true -> InputDeviceDescriptorState.REPORTED
    else -> InputDeviceDescriptorState.UNKNOWN
}

/**
 * Whether the state earns
 * the in-world word: none —
 * flat word only.
 */
fun inputDeviceDescriptorIsNoted(
    state: InputDeviceDescriptorState,
): Boolean = false

/** The flat status word, always shown. */
fun inputDeviceDescriptorStatusWord(
    state: InputDeviceDescriptorState,
): String = when (state) {
    InputDeviceDescriptorState.UNKNOWN -> "unknown"
    InputDeviceDescriptorState.REPORTED -> "reported"
}

/**
 * The in-world suffix:
 * always empty — flat word
 * only.
 */
fun inputDeviceDescriptorLoopLine(
    state: InputDeviceDescriptorState,
): String = ""
