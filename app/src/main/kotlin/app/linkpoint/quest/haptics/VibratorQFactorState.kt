package app.linkpoint.quest.haptics

/**
 * M6 step 1015 — the vibrator
 * Q-factor state contract,
 * pure decision half
 * (docs/M6-VIBRATOR-Q-FACTOR-STATE.md).
 *
 * Step 1014 named the
 * remaining Vibrator getters
 * next. Vibrator getQFactor
 * was still unread (grep
 * confirmed, case-insensitive —
 * no hits). Honest shape: it
 * answers the actuator's
 * quality factor as a float,
 * NaN when the platform does
 * not know it — so it can say
 * whether the platform knows
 * its own actuator's damping,
 * which no earlier vibrator
 * word can. No threshold is
 * invented: a finite positive
 * value is REPORTED, and the
 * raw value is never stored
 * or shown. NaN (the
 * platform's own unknown),
 * zero or negative (not a
 * physical Q factor), and
 * infinite values are
 * UNKNOWN, never reported. A
 * refused read, a missing
 * service, or a device below
 * API 34 (the method dates
 * to API 34 in
 * api-versions.xml, above
 * minSdk 29, so the activity
 * read is guarded) is
 * likewise UNKNOWN. No state
 * speaks in-world: every
 * answer is an ordinary
 * platform answer — flat word
 * only, like the vibrator
 * primitive duration word.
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

/** Q factor, as classified. */
enum class VibratorQFactorState {
    /** No read, refused, NaN, or below API 34. */
    UNKNOWN,

    /** The platform reports a real Q factor. */
    REPORTED,
}

/**
 * Classify one platform read
 * of the Q factor. Null
 * (refused read, missing
 * service, below API 34),
 * NaN (the platform's own
 * unknown), non-finite, zero
 * and negative values are
 * UNKNOWN, never reported;
 * only a finite positive
 * value is REPORTED.
 */
fun vibratorQFactorState(
    qFactor: Float?,
): VibratorQFactorState = when {
    qFactor == null ->
        VibratorQFactorState.UNKNOWN
    !qFactor.isFinite() ->
        VibratorQFactorState.UNKNOWN
    qFactor <= 0f ->
        VibratorQFactorState.UNKNOWN
    else -> VibratorQFactorState.REPORTED
}

/**
 * Whether the state earns
 * the in-world word: none —
 * flat word only.
 */
fun vibratorQFactorIsNoted(
    state: VibratorQFactorState,
): Boolean = false

/** The flat status word, always shown. */
fun vibratorQFactorStatusWord(
    state: VibratorQFactorState,
): String = when (state) {
    VibratorQFactorState.UNKNOWN -> "unknown"
    VibratorQFactorState.REPORTED -> "reported"
}

/**
 * The in-world suffix:
 * always empty — flat word
 * only.
 */
fun vibratorQFactorLoopLine(
    state: VibratorQFactorState,
): String = ""
