package app.linkpoint.quest.haptics

/**
 * M6 step 1017 — the vibrator
 * id state contract, pure
 * decision half
 * (docs/M6-VIBRATOR-ID-STATE.md).
 *
 * Step 1016 named Vibrator
 * getId next. It was still
 * unread (grep confirmed,
 * case-insensitive — no
 * haptics claim). Honest
 * shape: it answers the
 * vibrator's platform id as
 * an int — so it can say
 * whether the platform
 * identifies this vibrator,
 * which no earlier vibrator
 * word can. The raw id is
 * an identifier, so it is
 * never stored or shown:
 * only the flat word
 * survives the read. A
 * non-negative id (zero is
 * the ordinary default
 * vibrator) is REPORTED; a
 * negative id names no
 * vibrator and is UNKNOWN,
 * never reported. A refused
 * read, a missing service,
 * or a device below API 31
 * (the method dates to
 * API 31 in
 * api-versions.xml, above
 * minSdk 29, so the activity
 * read is guarded) is
 * likewise UNKNOWN. No state
 * speaks in-world: every
 * answer is an ordinary
 * platform answer — flat word
 * only, like the vibrator
 * resonant frequency word.
 * The shell never vibrates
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

/** Vibrator id, as classified. */
enum class VibratorIdState {
    /** No read, refused, negative, or below API 31. */
    UNKNOWN,

    /** The platform reports a real vibrator id. */
    REPORTED,
}

/**
 * Classify one platform read
 * of the vibrator id. Null
 * (refused read, missing
 * service, below API 31) and
 * negative values are
 * UNKNOWN, never reported;
 * only a non-negative id is
 * REPORTED. The raw id is
 * never stored or shown.
 */
fun vibratorIdState(
    id: Int?,
): VibratorIdState = when {
    id == null ->
        VibratorIdState.UNKNOWN
    id < 0 ->
        VibratorIdState.UNKNOWN
    else -> VibratorIdState.REPORTED
}

/**
 * Whether the state earns
 * the in-world word: none —
 * flat word only.
 */
fun vibratorIdIsNoted(
    state: VibratorIdState,
): Boolean = false

/** The flat status word, always shown. */
fun vibratorIdStatusWord(
    state: VibratorIdState,
): String = when (state) {
    VibratorIdState.UNKNOWN -> "unknown"
    VibratorIdState.REPORTED -> "reported"
}

/**
 * The in-world suffix:
 * always empty — flat word
 * only.
 */
fun vibratorIdLoopLine(
    state: VibratorIdState,
): String = ""
