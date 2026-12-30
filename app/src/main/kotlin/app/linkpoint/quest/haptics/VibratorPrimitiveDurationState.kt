package app.linkpoint.quest.haptics

/**
 * M6 step 1014 — the vibrator
 * primitive-duration state
 * contract, pure decision half
 * (docs/M6-VIBRATOR-PRIMITIVE-DURATION-STATE.md).
 *
 * Step 1013 named the last
 * Vibrator per-item getter
 * next. Vibrator
 * getPrimitiveDurations was
 * still unread (grep
 * confirmed, case-insensitive —
 * no hits). Honest shape: it
 * answers per primitive — an
 * int array in probe order of
 * durations in milliseconds,
 * zero for a primitive the
 * platform does not support —
 * so it can say what the
 * support words cannot: all,
 * some, or none of the probed
 * set carry a real duration.
 * A negative element is not a
 * duration at all, so any
 * negative makes the whole
 * read UNKNOWN, never none
 * and never some. A refused
 * read, a missing service, a
 * device below API 31 (the
 * method dates to API 31 in
 * api-versions.xml, above
 * minSdk 29, so the activity
 * read is guarded), an empty
 * answer, or an answer whose
 * length does not match the
 * probed set (the activity
 * passes null for that — a
 * partial array is never
 * classified as if it covered
 * the whole set) is likewise
 * UNKNOWN; only the
 * platform's own all-zero
 * array is NONE. The probed
 * set is the same five
 * primitives steps 1008 and
 * 1012 probe (click, tick,
 * quick rise, slow rise,
 * quick fall). Raw durations
 * and counts are never stored
 * or shown — only the
 * classified word. No state
 * speaks in-world: every
 * answer is an ordinary
 * platform answer — flat word
 * only, like the vibrator
 * effect detail word. The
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

/** Primitive duration, as classified. */
enum class VibratorPrimitiveDurationState {
    /** No read, refused, or below API 31. */
    UNKNOWN,

    /** Every probed primitive has a duration. */
    ALL,

    /** Some, not all, have a duration. */
    SOME,

    /** No probed primitive has a duration. */
    NONE,
}

/**
 * Classify one platform read of
 * primitive durations in
 * milliseconds (positive is a
 * real duration, zero is
 * unsupported). Null (refused
 * read, missing service, below
 * API 31, or a length-mismatched
 * partial array), empty, and
 * any negative element are
 * UNKNOWN, never none; only
 * all-zero is NONE.
 */
fun vibratorPrimitiveDurationState(
    durationsMs: List<Int>?,
): VibratorPrimitiveDurationState = when {
    durationsMs.isNullOrEmpty() ->
        VibratorPrimitiveDurationState.UNKNOWN
    durationsMs.any { it < 0 } ->
        VibratorPrimitiveDurationState.UNKNOWN
    durationsMs.all { it > 0 } ->
        VibratorPrimitiveDurationState.ALL
    durationsMs.all { it == 0 } ->
        VibratorPrimitiveDurationState.NONE
    else -> VibratorPrimitiveDurationState.SOME
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun vibratorPrimitiveDurationIsNoted(
    state: VibratorPrimitiveDurationState,
): Boolean = false

/** The flat status word, always shown. */
fun vibratorPrimitiveDurationStatusWord(
    state: VibratorPrimitiveDurationState,
): String = when (state) {
    VibratorPrimitiveDurationState.UNKNOWN -> "unknown"
    VibratorPrimitiveDurationState.ALL -> "all"
    VibratorPrimitiveDurationState.SOME -> "some"
    VibratorPrimitiveDurationState.NONE -> "none"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun vibratorPrimitiveDurationLoopLine(
    state: VibratorPrimitiveDurationState,
): String = ""
