package app.linkpoint.quest.input

/**
 * M6 step 1028 — the input
 * device product id state
 * contract, pure decision
 * half
 * (docs/M6-INPUT-DEVICE-PRODUCT-ID-STATE.md).
 *
 * Step 1027 named
 * InputDevice.getProductId
 * next. It was still unread
 * (grep confirmed; no
 * getProductId or product id
 * hits in the shell).
 * getProductId dates to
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
 * for its product id — a
 * device the platform
 * itself just named. It
 * can say whether an
 * enumerated input device
 * hands back a non-zero
 * product id, which the
 * sources word (step 1027)
 * does not say. The
 * product id itself is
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
 * product id is REPORTED.
 * A refused read, a null
 * device, a zero product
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

/** Input device product id, as classified. */
enum class InputDeviceProductIdState {
    /** No read, refused, null, zero product id, or empty ids. */
    UNKNOWN,

    /** The first enumerated device handed back a non-zero product id. */
    REPORTED,
}

/**
 * Classify one platform read
 * of the first enumerated
 * input device's product
 * id. True (a non-zero
 * product id was handed
 * back) is REPORTED; false
 * or null (refused read,
 * null device, zero
 * product id, empty
 * enumeration) is UNKNOWN,
 * never absent. The
 * product id, device, id,
 * and count are never stored
 * or shown.
 */
fun inputDeviceProductIdState(
    reported: Boolean?,
): InputDeviceProductIdState = when (reported) {
    true -> InputDeviceProductIdState.REPORTED
    else -> InputDeviceProductIdState.UNKNOWN
}

/**
 * Whether the state earns
 * the in-world word: none —
 * flat word only.
 */
fun inputDeviceProductIdIsNoted(
    state: InputDeviceProductIdState,
): Boolean = false

/** The flat status word, always shown. */
fun inputDeviceProductIdStatusWord(
    state: InputDeviceProductIdState,
): String = when (state) {
    InputDeviceProductIdState.UNKNOWN -> "unknown"
    InputDeviceProductIdState.REPORTED -> "reported"
}

/**
 * The in-world suffix:
 * always empty — flat word
 * only.
 */
fun inputDeviceProductIdLoopLine(
    state: InputDeviceProductIdState,
): String = ""
