package app.linkpoint.quest.haptics

/**
 * M6 step 1019 — the default
 * vibrator state contract, pure
 * decision half
 * (docs/M6-DEFAULT-VIBRATOR-STATE.md).
 *
 * Step 1018 named
 * VibratorManager.getDefaultVibrator
 * next. It was still unread
 * (grep confirmed,
 * case-insensitive). Honest
 * shape: it answers the
 * platform's default vibrator
 * object — so it can say
 * whether the manager hands
 * back a default object at
 * all, which neither the
 * enumeration word (step
 * 1018) nor the presence word
 * says. The object itself is
 * never stored or shown and
 * nothing is ever vibrated
 * through it: only the flat
 * word survives the read. A
 * handed-back object is
 * REPORTED. A refused read,
 * a missing service, a null
 * answer, or a device below
 * API 31 (VibratorManager
 * dates to API 31 in
 * api-versions.xml, above
 * minSdk 29, so the activity
 * read is guarded) is
 * UNKNOWN — never absent,
 * because no answer named
 * is not an empty answer.
 * No state speaks in-world:
 * every answer is an
 * ordinary platform answer —
 * flat word only, like the
 * vibrator ids word. The
 * shell never vibrates
 * anything and never refuses
 * a login over this word. No
 * listener: the read lands
 * at create and on resume.
 * Reading needs no
 * permission (VIBRATE gates
 * vibrating, not asking);
 * the manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until
 * a real Quest runs it.
 */

/** Default vibrator, as classified. */
enum class DefaultVibratorState {
    /** No read, refused, null, or below API 31. */
    UNKNOWN,

    /** The manager handed back a default object. */
    REPORTED,
}

/**
 * Classify one platform read
 * of the default vibrator.
 * True (an object was handed
 * back) is REPORTED; false
 * or null (refused read,
 * missing service, null
 * answer, below API 31) is
 * UNKNOWN, never absent. The
 * object is never stored or
 * shown.
 */
fun defaultVibratorState(
    reported: Boolean?,
): DefaultVibratorState = when (reported) {
    true -> DefaultVibratorState.REPORTED
    else -> DefaultVibratorState.UNKNOWN
}

/**
 * Whether the state earns
 * the in-world word: none —
 * flat word only.
 */
fun defaultVibratorIsNoted(
    state: DefaultVibratorState,
): Boolean = false

/** The flat status word, always shown. */
fun defaultVibratorStatusWord(
    state: DefaultVibratorState,
): String = when (state) {
    DefaultVibratorState.UNKNOWN -> "unknown"
    DefaultVibratorState.REPORTED -> "reported"
}

/**
 * The in-world suffix:
 * always empty — flat word
 * only.
 */
fun defaultVibratorLoopLine(
    state: DefaultVibratorState,
): String = ""
