package app.linkpoint.quest.haptics

/**
 * M6 step 1007 — the vibrator
 * effect-support state contract,
 * pure decision half
 * (docs/M6-VIBRATOR-EFFECT-SUPPORT-STATE.md).
 *
 * Step 1006 named the remaining
 * Vibrator getters next.
 * Vibrator areAllEffectsSupported
 * was still unread (grep
 * confirmed, case-insensitive —
 * no hits). Honest shape: the
 * platform reports whether a set
 * of predefined effects is
 * supported, as an int code —
 * VIBRATION_EFFECT_SUPPORT_YES
 * (1), _NO (2), or _UNKNOWN (0).
 * The classifier takes that code
 * whole. A refused read, a
 * missing service, a device
 * below API 30 (the method dates
 * to API 30 in api-versions.xml,
 * above minSdk 29, so the
 * activity read is guarded), the
 * platform's own UNKNOWN code,
 * or any unrecognised code is
 * UNKNOWN, never unsupported.
 * No state speaks in-world:
 * either answer is an ordinary
 * platform answer — flat word
 * only, like the vibrator
 * amplitude word. The shell
 * never vibrates anything and
 * never refuses a login over
 * this word. No listener: the
 * read lands at create and on
 * resume. Reading needs no
 * permission (VIBRATE gates
 * vibrating, not asking); the
 * manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** Effect support, as classified. */
enum class VibratorEffectSupportState {
    /** No read, refused, or platform-unknown. */
    UNKNOWN,

    /** Platform reports support. */
    SUPPORTED,

    /** Platform reports none. */
    UNSUPPORTED,
}

/**
 * Classify one platform read.
 * Null (refused read, missing
 * service, below API 30) and
 * the platform UNKNOWN code (0)
 * are UNKNOWN, never
 * unsupported; unrecognised
 * codes are UNKNOWN too.
 */
fun vibratorEffectSupportState(
    code: Int?,
): VibratorEffectSupportState = when (code) {
    1 -> VibratorEffectSupportState.SUPPORTED
    2 -> VibratorEffectSupportState.UNSUPPORTED
    else -> VibratorEffectSupportState.UNKNOWN
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun vibratorEffectSupportIsNoted(
    state: VibratorEffectSupportState,
): Boolean = false

/** The flat status word, always shown. */
fun vibratorEffectSupportStatusWord(
    state: VibratorEffectSupportState,
): String = when (state) {
    VibratorEffectSupportState.UNKNOWN -> "unknown"
    VibratorEffectSupportState.SUPPORTED -> "supported"
    VibratorEffectSupportState.UNSUPPORTED -> "unsupported"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun vibratorEffectSupportLoopLine(
    state: VibratorEffectSupportState,
): String = ""
