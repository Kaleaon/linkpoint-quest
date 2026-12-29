package app.linkpoint.quest.haptics

/**
 * M6 step 1008 — the vibrator
 * primitive-support state
 * contract, pure decision half
 * (docs/M6-VIBRATOR-PRIMITIVE-SUPPORT-STATE.md).
 *
 * Step 1007 named the remaining
 * Vibrator getters next.
 * Vibrator
 * areAllPrimitivesSupported was
 * still unread (grep confirmed,
 * case-insensitive — no hits).
 * Honest shape: unlike
 * areAllEffectsSupported's int
 * code, this one answers a plain
 * boolean — are all the named
 * composition primitives
 * supported, yes or no; there is
 * no platform UNKNOWN answer, so
 * the classifier takes a nullable
 * boolean whole. A refused read,
 * a missing service, or a device
 * below API 30 (the method and
 * VibrationEffect.Composition
 * date to API 30 in
 * api-versions.xml, above
 * minSdk 29, so the activity
 * read is guarded) is UNKNOWN,
 * never unsupported; only the
 * platform's own false is
 * UNSUPPORTED. The probed set is
 * the API 30 primitives (click,
 * tick, quick rise, slow rise,
 * quick fall); the API 31
 * additions (thud, spin, low
 * tick) are not probed, so an
 * API 30 device is never marked
 * unsupported for primitives it
 * predates. No state speaks
 * in-world: either answer is an
 * ordinary platform answer —
 * flat word only, like the
 * vibrator effects word. The
 * shell never vibrates anything
 * and never refuses a login over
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

/** Primitive support, as classified. */
enum class VibratorPrimitiveSupportState {
    /** No read, refused, or below API 30. */
    UNKNOWN,

    /** Platform reports support. */
    SUPPORTED,

    /** Platform reports none. */
    UNSUPPORTED,
}

/**
 * Classify one platform read.
 * Null (refused read, missing
 * service, below API 30) is
 * UNKNOWN, never unsupported;
 * only false is UNSUPPORTED.
 */
fun vibratorPrimitiveSupportState(
    supported: Boolean?,
): VibratorPrimitiveSupportState = when (supported) {
    true -> VibratorPrimitiveSupportState.SUPPORTED
    false -> VibratorPrimitiveSupportState.UNSUPPORTED
    null -> VibratorPrimitiveSupportState.UNKNOWN
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun vibratorPrimitiveSupportIsNoted(
    state: VibratorPrimitiveSupportState,
): Boolean = false

/** The flat status word, always shown. */
fun vibratorPrimitiveSupportStatusWord(
    state: VibratorPrimitiveSupportState,
): String = when (state) {
    VibratorPrimitiveSupportState.UNKNOWN -> "unknown"
    VibratorPrimitiveSupportState.SUPPORTED -> "supported"
    VibratorPrimitiveSupportState.UNSUPPORTED -> "unsupported"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun vibratorPrimitiveSupportLoopLine(
    state: VibratorPrimitiveSupportState,
): String = ""
