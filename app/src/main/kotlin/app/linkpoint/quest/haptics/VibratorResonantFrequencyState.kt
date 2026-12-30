package app.linkpoint.quest.haptics

/**
 * M6 step 1016 — the vibrator
 * resonant-frequency state
 * contract, pure decision half
 * (docs/M6-VIBRATOR-RESONANT-FREQUENCY-STATE.md).
 *
 * Step 1015 named the
 * remaining Vibrator getter
 * next. Vibrator
 * getResonantFrequency was
 * still unread (grep
 * confirmed, case-insensitive —
 * only the naming note in
 * the Q-factor doc). Honest
 * shape: it answers the
 * actuator's resonant
 * frequency as a float, NaN
 * when the platform does
 * not know it — so it can say
 * whether the platform knows
 * its own actuator's resonant
 * frequency, which no earlier
 * vibrator word can. No
 * threshold is invented: a
 * finite positive value is
 * REPORTED, and the raw
 * value is never stored
 * or shown. NaN (the
 * platform's own unknown),
 * zero or negative (not a
 * physical resonant
 * frequency), and infinite
 * values are UNKNOWN, never
 * reported. A refused read,
 * a missing service, or a
 * device below API 34 (the
 * method dates to API 34 in
 * api-versions.xml, above
 * minSdk 29, so the activity
 * read is guarded) is
 * likewise UNKNOWN. No state
 * speaks in-world: every
 * answer is an ordinary
 * platform answer — flat word
 * only, like the vibrator
 * Q factor word. The shell
 * never vibrates anything
 * and never refuses a login
 * over this word. No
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

/** Resonant frequency, as classified. */
enum class VibratorResonantFrequencyState {
    /** No read, refused, NaN, or below API 34. */
    UNKNOWN,

    /** The platform reports a real resonant frequency. */
    REPORTED,
}

/**
 * Classify one platform read
 * of the resonant frequency.
 * Null (refused read, missing
 * service, below API 34),
 * NaN (the platform's own
 * unknown), non-finite, zero
 * and negative values are
 * UNKNOWN, never reported;
 * only a finite positive
 * value is REPORTED.
 */
fun vibratorResonantFrequencyState(
    resonantFrequency: Float?,
): VibratorResonantFrequencyState = when {
    resonantFrequency == null ->
        VibratorResonantFrequencyState.UNKNOWN
    !resonantFrequency.isFinite() ->
        VibratorResonantFrequencyState.UNKNOWN
    resonantFrequency <= 0f ->
        VibratorResonantFrequencyState.UNKNOWN
    else -> VibratorResonantFrequencyState.REPORTED
}

/**
 * Whether the state earns
 * the in-world word: none —
 * flat word only.
 */
fun vibratorResonantFrequencyIsNoted(
    state: VibratorResonantFrequencyState,
): Boolean = false

/** The flat status word, always shown. */
fun vibratorResonantFrequencyStatusWord(
    state: VibratorResonantFrequencyState,
): String = when (state) {
    VibratorResonantFrequencyState.UNKNOWN -> "unknown"
    VibratorResonantFrequencyState.REPORTED -> "reported"
}

/**
 * The in-world suffix:
 * always empty — flat word
 * only.
 */
fun vibratorResonantFrequencyLoopLine(
    state: VibratorResonantFrequencyState,
): String = ""
