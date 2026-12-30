package app.linkpoint.quest.input

/**
 * M6 step 1029 — the input
 * device vendor id state
 * contract, pure decision
 * half
 * (docs/M6-INPUT-DEVICE-VENDOR-ID-STATE.md).
 *
 * Step 1028 named
 * InputDevice.getVendorId
 * next. It was still unread
 * (grep confirmed; no
 * getVendorId or vendor id
 * hits in the shell).
 * getVendorId dates to
 * API 19 in
 * api-versions.xml,
 * below minSdk 29, so no
 * guard is needed. It
 * needs a device, and no
 * device may be invented:
 * the honest shape
 * enumerates
 * InputDevice.getDeviceIds()
 * and, only if non-empty,
 * asks getDevice(firstId)
 * for its vendor id — a
 * device the platform
 * itself just named. It
 * can say whether an
 * enumerated input device
 * hands back a non-zero
 * vendor id, which the
 * product id word (step 1028)
 * does not say. The
 * vendor id itself is
 * identity-ish and is
 * never stored
 * or shown: only whether
 * it came back non-zero
 * survives the read,
 * beside the device, the
 * id, and the count, which
 * are likewise never
 * stored or shown. A
 * handed-back non-zero
 * vendor id is REPORTED.
 * A refused read, a null
 * device, a zero vendor
 * id, or an empty enumeration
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

/** Input device vendor id, as classified. */
enum class InputDeviceVendorIdState {
    /** No read, refused, null, zero vendor id, or empty ids. */
    UNKNOWN,

    /** The first enumerated device handed back a non-zero vendor id. */
    REPORTED,
}

/**
 * Classify one platform read
 * of the first enumerated
 * input device's vendor
 * id. True (a non-zero
 * vendor id was handed
 * back) is REPORTED; false
 * or null (refused read,
 * null device, zero
 * vendor id, empty
 * enumeration) is UNKNOWN,
 * never absent. The
 * vendor id, device, id,
 * and count are never stored
 * or shown.
 */
fun inputDeviceVendorIdState(
    reported: Boolean?,
): InputDeviceVendorIdState = when (reported) {
    true -> InputDeviceVendorIdState.REPORTED
    else -> InputDeviceVendorIdState.UNKNOWN
}

/**
 * Whether the state earns
 * the in-world word: none —
 * flat word only.
 */
fun inputDeviceVendorIdIsNoted(
    state: InputDeviceVendorIdState,
): Boolean = false

/** The flat status word, always shown. */
fun inputDeviceVendorIdStatusWord(
    state: InputDeviceVendorIdState,
): String = when (state) {
    InputDeviceVendorIdState.UNKNOWN -> "unknown"
    InputDeviceVendorIdState.REPORTED -> "reported"
}

/**
 * The in-world suffix:
 * always empty — flat word
 * only.
 */
fun inputDeviceVendorIdLoopLine(
    state: InputDeviceVendorIdState,
): String = ""
