package app.linkpoint.quest.input

/**
 * M6 step 1027 — the input
 * device sources state
 * contract, pure decision
 * half
 * (docs/M6-INPUT-DEVICE-SOURCES-STATE.md).
 *
 * Step 1026 named
 * InputDevice.getSources
 * next. It was still unread
 * (grep confirmed; no
 * getSources or sources
 * hits in the shell).
 * getSources carries no
 * since entry in
 * api-versions.xml (the
 * class dates to API 9),
 * below minSdk 29, so no
 * guard is needed. It
 * needs a device, and no
 * device may be invented:
 * the honest shape
 * enumerates
 * InputDevice.getDeviceIds()
 * and, only if non-empty,
 * asks getDevice(firstId)
 * for its sources — a
 * device the platform
 * itself just named. It
 * can say whether an
 * enumerated input device
 * hands back a non-zero
 * sources mask, which the
 * name word (step 1026)
 * does not say. The mask
 * itself is never stored
 * or shown: only whether
 * it came back non-zero
 * survives the read,
 * beside the device, the
 * id, and the count, which
 * are likewise never
 * stored or shown. A
 * handed-back non-zero
 * mask is REPORTED. A
 * refused read, a null
 * device, a zero mask,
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

/** Input device sources, as classified. */
enum class InputDeviceSourcesState {
    /** No read, refused, null, zero mask, or empty ids. */
    UNKNOWN,

    /** The first enumerated device handed back a non-zero mask. */
    REPORTED,
}

/**
 * Classify one platform read
 * of the first enumerated
 * input device's sources.
 * True (a non-zero mask was
 * handed back) is REPORTED;
 * false or null (refused
 * read, null device, zero
 * mask, empty enumeration)
 * is UNKNOWN, never absent.
 * The mask, device, id, and
 * count are never stored
 * or shown.
 */
fun inputDeviceSourcesState(
    reported: Boolean?,
): InputDeviceSourcesState = when (reported) {
    true -> InputDeviceSourcesState.REPORTED
    else -> InputDeviceSourcesState.UNKNOWN
}

/**
 * Whether the state earns
 * the in-world word: none —
 * flat word only.
 */
fun inputDeviceSourcesIsNoted(
    state: InputDeviceSourcesState,
): Boolean = false

/** The flat status word, always shown. */
fun inputDeviceSourcesStatusWord(
    state: InputDeviceSourcesState,
): String = when (state) {
    InputDeviceSourcesState.UNKNOWN -> "unknown"
    InputDeviceSourcesState.REPORTED -> "reported"
}

/**
 * The in-world suffix:
 * always empty — flat word
 * only.
 */
fun inputDeviceSourcesLoopLine(
    state: InputDeviceSourcesState,
): String = ""
