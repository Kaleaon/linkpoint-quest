package app.linkpoint.quest.input

/**
 * M6 step 1031 — the input device motion ranges state contract, pure
 * decision half (docs/M6-INPUT-DEVICE-MOTION-RANGES-STATE.md).
 *
 * Step 1030 named InputDevice.getMotionRanges next. It was still
 * unread (grep confirmed; no getMotionRanges hits in the shell).
 * getMotionRanges dates to API 12 in api-versions.xml, below minSdk
 * 29, so no guard is needed. It needs a device, and no device may be
 * invented: the honest shape enumerates InputDevice.getDeviceIds()
 * and, only if non-empty, asks getDevice(firstId) for its motion
 * ranges — a device the platform itself just named. It can say
 * whether an enumerated input device hands back its motion-range
 * list, which the keyboard type word (step 1030) does not say.
 * Unlike an empty descriptor or name, an empty list here is a
 * legitimate reported value: a device with no motion axes (a plain
 * keyboard, say) truthfully hands back no ranges, the same way
 * KEYBOARD_TYPE_NONE is a legitimate zero. So reported means a
 * non-null list was handed back, empty included; only a refused
 * read, a null device, a null list, or an empty enumeration is
 * UNKNOWN — never absent, because no answer named is not an empty
 * answer. The ranges themselves, their count, the device, and the
 * id are never stored or shown: only whether the list came back
 * survives the read. No state speaks in-world: flat word only. The
 * shell never registers a listener and never refuses a login over
 * this word. No listener: the read lands at create and on resume.
 * Reading needs no permission; the manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Input device motion ranges, as classified. */
enum class InputDeviceMotionRangesState {
    /** No read, refused, null device/list, or empty ids. */
    UNKNOWN,

    /** The first enumerated device handed back a motion-range list. */
    REPORTED,
}

/**
 * Classify one platform read of the first enumerated input device's
 * motion ranges. True (a non-null list was handed back, empty
 * included) is REPORTED; false or null (refused read, null device,
 * null list, empty enumeration) is UNKNOWN, never absent. The
 * ranges, their count, device, and id are never stored or shown.
 */
fun inputDeviceMotionRangesState(
    reported: Boolean?,
): InputDeviceMotionRangesState = when (reported) {
    true -> InputDeviceMotionRangesState.REPORTED
    else -> InputDeviceMotionRangesState.UNKNOWN
}

/** Whether the state earns the in-world word: none — flat word only. */
fun inputDeviceMotionRangesIsNoted(
    state: InputDeviceMotionRangesState,
): Boolean = false

/** The flat status word, always shown. */
fun inputDeviceMotionRangesStatusWord(
    state: InputDeviceMotionRangesState,
): String = when (state) {
    InputDeviceMotionRangesState.UNKNOWN -> "unknown"
    InputDeviceMotionRangesState.REPORTED -> "reported"
}

/** The in-world suffix: always empty — flat word only. */
fun inputDeviceMotionRangesLoopLine(
    state: InputDeviceMotionRangesState,
): String = ""
