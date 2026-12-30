package app.linkpoint.quest.haptics

/**
 * M6 step 1012 — the vibrator
 * primitive-detail state
 * contract, pure decision half
 * (docs/M6-VIBRATOR-PRIMITIVE-DETAIL-STATE.md).
 *
 * Step 1011 named the remaining
 * Vibrator per-item getters next.
 * Vibrator arePrimitivesSupported
 * was still unread (grep
 * confirmed, case-insensitive —
 * no hits). Honest shape: where
 * step 1008's areAllPrimitivesSupported
 * collapses the answer to one
 * boolean, this one answers per
 * primitive — a boolean array in
 * probe order — so it can say
 * what the collapsed word
 * cannot: all, some, or none of
 * the probed set. There is no
 * platform UNKNOWN element, so
 * the classifier takes a nullable
 * list whole. A refused read, a
 * missing service, a device
 * below API 30 (the method and
 * VibrationEffect.Composition
 * date to API 30 in
 * api-versions.xml, above
 * minSdk 29, so the activity
 * read is guarded), an empty
 * answer, or an answer whose
 * length does not match the
 * probed set (the activity
 * passes null for that — a
 * partial array is never
 * classified as if it covered
 * the whole set) is UNKNOWN,
 * never none; only the
 * platform's own all-false array
 * is NONE. The probed set is
 * the same API 30 primitives
 * step 1008 probes (click, tick,
 * quick rise, slow rise, quick
 * fall); the API 31 additions
 * (thud, spin, low tick) are not
 * probed. Raw per-primitive
 * answers and counts are never
 * stored or shown — only the
 * classified word. No state
 * speaks in-world: every answer
 * is an ordinary platform
 * answer — flat word only, like
 * the vibrator primitives word.
 * The shell never vibrates
 * anything and never refuses a
 * login over this word. No
 * listener: the read lands at
 * create and on resume. Reading
 * needs no permission (VIBRATE
 * gates vibrating, not asking);
 * the manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** Primitive detail, as classified. */
enum class VibratorPrimitiveDetailState {
    /** No read, refused, or below API 30. */
    UNKNOWN,

    /** Every probed primitive supported. */
    ALL,

    /** Some, not all, supported. */
    SOME,

    /** No probed primitive supported. */
    NONE,
}

/**
 * Classify one platform read.
 * Null (refused read, missing
 * service, below API 30, or a
 * length-mismatched partial
 * array) and empty are UNKNOWN,
 * never none; only all-false
 * is NONE.
 */
fun vibratorPrimitiveDetailState(
    supported: List<Boolean>?,
): VibratorPrimitiveDetailState = when {
    supported.isNullOrEmpty() ->
        VibratorPrimitiveDetailState.UNKNOWN
    supported.all { it } ->
        VibratorPrimitiveDetailState.ALL
    supported.none { it } ->
        VibratorPrimitiveDetailState.NONE
    else -> VibratorPrimitiveDetailState.SOME
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun vibratorPrimitiveDetailIsNoted(
    state: VibratorPrimitiveDetailState,
): Boolean = false

/** The flat status word, always shown. */
fun vibratorPrimitiveDetailStatusWord(
    state: VibratorPrimitiveDetailState,
): String = when (state) {
    VibratorPrimitiveDetailState.UNKNOWN -> "unknown"
    VibratorPrimitiveDetailState.ALL -> "all"
    VibratorPrimitiveDetailState.SOME -> "some"
    VibratorPrimitiveDetailState.NONE -> "none"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun vibratorPrimitiveDetailLoopLine(
    state: VibratorPrimitiveDetailState,
): String = ""
