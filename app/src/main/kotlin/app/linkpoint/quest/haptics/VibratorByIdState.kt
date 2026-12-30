package app.linkpoint.quest.haptics

/**
 * M6 step 1020 — the vibrator
 * by id state contract, pure
 * decision half
 * (docs/M6-VIBRATOR-BY-ID-STATE.md).
 *
 * Step 1019 named
 * VibratorManager.getVibrator
 * next, with an honesty check
 * first: it needs an id
 * argument, and no id may be
 * invented or guessed. The
 * honest shape enumerates
 * getVibratorIds() (step
 * 1018's read) and, only if
 * that enumeration is
 * non-empty, asks for the
 * first enumerated id — an id
 * the platform itself just
 * named. It was still unread
 * (grep confirmed,
 * case-insensitive; only
 * getVibratorIds hits). It
 * can say whether the manager
 * hands back an object for an
 * id it enumerated, which
 * neither the enumeration
 * word nor the default word
 * (step 1019) says. The
 * object, the id, and the
 * count are never stored or
 * shown and nothing is ever
 * vibrated through it: only
 * the flat word survives. A
 * handed-back object is
 * REPORTED. A refused read,
 * a missing service, a null
 * answer, an empty
 * enumeration, or a device
 * below API 31
 * (VibratorManager and
 * getVibrator(I) date to API
 * 31 in api-versions.xml,
 * above minSdk 29, so the
 * activity read is guarded)
 * is UNKNOWN — never absent,
 * because no answer named
 * is not an empty answer.
 * No state speaks in-world:
 * every answer is an
 * ordinary platform answer —
 * flat word only, like the
 * default vibrator word. The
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

/** Vibrator by enumerated id, as classified. */
enum class VibratorByIdState {
    /** No read, refused, null, empty ids, or below API 31. */
    UNKNOWN,

    /** The manager handed back an object for the first enumerated id. */
    REPORTED,
}

/**
 * Classify one platform read
 * of the vibrator for the
 * first enumerated id. True
 * (an object was handed
 * back) is REPORTED; false
 * or null (refused read,
 * missing service, null
 * answer, empty enumeration,
 * below API 31) is UNKNOWN,
 * never absent. The object,
 * id, and count are never
 * stored or shown.
 */
fun vibratorByIdState(
    reported: Boolean?,
): VibratorByIdState = when (reported) {
    true -> VibratorByIdState.REPORTED
    else -> VibratorByIdState.UNKNOWN
}

/**
 * Whether the state earns
 * the in-world word: none —
 * flat word only.
 */
fun vibratorByIdIsNoted(
    state: VibratorByIdState,
): Boolean = false

/** The flat status word, always shown. */
fun vibratorByIdStatusWord(
    state: VibratorByIdState,
): String = when (state) {
    VibratorByIdState.UNKNOWN -> "unknown"
    VibratorByIdState.REPORTED -> "reported"
}

/**
 * The in-world suffix:
 * always empty — flat word
 * only.
 */
fun vibratorByIdLoopLine(
    state: VibratorByIdState,
): String = ""
