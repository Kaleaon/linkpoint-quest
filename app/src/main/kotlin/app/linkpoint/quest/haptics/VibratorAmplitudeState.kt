package app.linkpoint.quest.haptics

/**
 * M6 step 1006 — the vibrator
 * amplitude-control state
 * contract, pure decision half
 * (docs/M6-VIBRATOR-AMPLITUDE-STATE.md).
 *
 * Step 1005 named the remaining
 * Vibrator getters next.
 * Vibrator hasAmplitudeControl
 * was still unread (grep
 * confirmed, case-insensitive —
 * no hits). Honest shape: the
 * platform reports whether the
 * vibrator supports amplitude
 * control. The classifier takes
 * that answer whole — true is
 * SUPPORTED, false is
 * UNSUPPORTED. A refused read
 * or a missing service is
 * UNKNOWN (null), never
 * unsupported: hasAmplitudeControl
 * dates to API 26
 * (api-versions.xml), below
 * minSdk 29, so the activity
 * read needs no guard. No state
 * speaks in-world: either answer
 * is an ordinary platform answer —
 * flat word only, like the
 * vibrator presence word. The
 * flat status always names the
 * state beside it. The shell
 * never vibrates anything and
 * never refuses a login over
 * this word; no effect support
 * or vibration is ever read or
 * triggered — the boolean is
 * the whole surface.
 * No listener: the read lands
 * at create and on resume.
 * Reading needs no permission
 * (VIBRATE gates vibrating, not
 * asking); the manifest is
 * untouched.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** Amplitude control, as classified. */
enum class VibratorAmplitudeState {
    /** No read or a refused read. */
    UNKNOWN,

    /** Platform reports support. */
    SUPPORTED,

    /** Platform reports none. */
    UNSUPPORTED,
}

/**
 * Classify one platform read.
 * Null (refused read, missing
 * service) is UNKNOWN, never
 * unsupported.
 */
fun vibratorAmplitudeState(
    supported: Boolean?,
): VibratorAmplitudeState = when (supported) {
    null -> VibratorAmplitudeState.UNKNOWN
    true -> VibratorAmplitudeState.SUPPORTED
    false -> VibratorAmplitudeState.UNSUPPORTED
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun vibratorAmplitudeIsNoted(
    state: VibratorAmplitudeState,
): Boolean = false

/** The flat status word, always shown. */
fun vibratorAmplitudeStatusWord(
    state: VibratorAmplitudeState,
): String = when (state) {
    VibratorAmplitudeState.UNKNOWN -> "unknown"
    VibratorAmplitudeState.SUPPORTED -> "supported"
    VibratorAmplitudeState.UNSUPPORTED -> "unsupported"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun vibratorAmplitudeLoopLine(
    state: VibratorAmplitudeState,
): String = ""
