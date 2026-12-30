package app.linkpoint.quest.haptics

/**
 * M6 step 1013 — the vibrator
 * effect-detail state
 * contract, pure decision half
 * (docs/M6-VIBRATOR-EFFECT-DETAIL-STATE.md).
 *
 * Step 1012 named the remaining
 * Vibrator per-item getters next.
 * Vibrator areEffectsSupported
 * was still unread (grep
 * confirmed, case-insensitive —
 * no hits). Honest shape: where
 * step 1007's areAllEffectsSupported
 * collapses the answer to one
 * code, this one answers per
 * effect — an int array in
 * probe order of
 * VIBRATION_EFFECT_SUPPORT_*
 * codes (UNKNOWN 0, YES 1,
 * NO 2, verified by javap) —
 * so it can say what the
 * collapsed word cannot: all,
 * some, or none of the probed
 * set. Unlike the primitive
 * detail, there IS a platform
 * UNKNOWN element, so any
 * element carrying it — or any
 * unrecognised code — makes
 * the whole read UNKNOWN,
 * never none and never some:
 * a partly-unknown answer is
 * not a partial-support answer.
 * A refused read, a missing
 * service, a device below
 * API 30 (the method dates to
 * API 30 in api-versions.xml,
 * above minSdk 29, so the
 * activity read is guarded),
 * an empty answer, or an
 * answer whose length does
 * not match the probed set
 * (the activity passes null
 * for that — a partial array
 * is never classified as if
 * it covered the whole set)
 * is likewise UNKNOWN; only
 * the platform's own all-NO
 * array is NONE. The probed
 * set is the same four effects
 * step 1007 probes (click,
 * tick, double click, heavy
 * click). Raw per-effect codes
 * and counts are never stored
 * or shown — only the
 * classified word. No state
 * speaks in-world: every
 * answer is an ordinary
 * platform answer — flat word
 * only, like the vibrator
 * primitive detail word. The
 * shell never vibrates
 * anything and never refuses
 * a login over this word. No
 * listener: the read lands at
 * create and on resume.
 * Reading needs no permission
 * (VIBRATE gates vibrating,
 * not asking); the manifest
 * is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** Effect detail, as classified. */
enum class VibratorEffectDetailState {
    /** No read, refused, or below API 30. */
    UNKNOWN,

    /** Every probed effect supported. */
    ALL,

    /** Some, not all, supported. */
    SOME,

    /** No probed effect supported. */
    NONE,
}

/**
 * Classify one platform read of
 * VIBRATION_EFFECT_SUPPORT_*
 * codes (UNKNOWN 0, YES 1,
 * NO 2). Null (refused read,
 * missing service, below
 * API 30, or a length-mismatched
 * partial array), empty, and
 * any element that is neither
 * YES nor NO are UNKNOWN,
 * never none; only all-NO
 * is NONE.
 */
fun vibratorEffectDetailState(
    codes: List<Int>?,
): VibratorEffectDetailState = when {
    codes.isNullOrEmpty() ->
        VibratorEffectDetailState.UNKNOWN
    codes.any { it != 1 && it != 2 } ->
        VibratorEffectDetailState.UNKNOWN
    codes.all { it == 1 } ->
        VibratorEffectDetailState.ALL
    codes.all { it == 2 } ->
        VibratorEffectDetailState.NONE
    else -> VibratorEffectDetailState.SOME
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun vibratorEffectDetailIsNoted(
    state: VibratorEffectDetailState,
): Boolean = false

/** The flat status word, always shown. */
fun vibratorEffectDetailStatusWord(
    state: VibratorEffectDetailState,
): String = when (state) {
    VibratorEffectDetailState.UNKNOWN -> "unknown"
    VibratorEffectDetailState.ALL -> "all"
    VibratorEffectDetailState.SOME -> "some"
    VibratorEffectDetailState.NONE -> "none"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun vibratorEffectDetailLoopLine(
    state: VibratorEffectDetailState,
): String = ""
