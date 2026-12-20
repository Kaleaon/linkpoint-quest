package app.linkpoint.quest.xr

/**
 * Canonical integer parsing for the native JNI wire (M6 step 580).
 *
 * Every integer field the native side sends is built with
 * `std::to_string` — the canonical decimal form: no sign on a
 * positive, no leading zeros, "-0" never, ASCII digits only. The
 * Kotlin parsers accept far more ("+5", "007", "-0", non-ASCII
 * decimal digits), so a field in any of those spellings is wire
 * no honest native side sent, and reads as absent — the same
 * null every native parser already treats as malformed (or, for
 * the optional result-code fields, as no code). The empty field
 * stays null, so the optional-code call sites keep their shape.
 * Canonical fields, negatives and the Int/Long extremes
 * included, pass through bit-for-bit. The stored-field twin of
 * this rule is step 579 (`parseStoredIntOrNull`).
 */
internal fun parseNativeIntOrNull(field: String): Int? {
    val value = field.toIntOrNull() ?: return null
    return value.takeIf { it.toString() == field }
}

internal fun parseNativeLongOrNull(field: String): Long? {
    val value = field.toLongOrNull() ?: return null
    return value.takeIf { it.toString() == field }
}

/**
 * Canonical float parsing for the native JNI wire (M6 step 581),
 * the float twin of the integer rule above.
 *
 * Every float field the native side sends is also built with
 * `std::to_string`, which for a float is the `%f` form: an
 * optional minus, an integer part with no leading zeros ("0"
 * itself excepted), a point, and exactly six fraction digits —
 * "0.500000", "-0.032000", "-0.000000" for a negative zero or a
 * tiny negative that rounds to it. The Kotlin parsers accept
 * far more ("0.5", "1", "+1.000000", ".500000", "1e0", hex
 * floats, "1.0f", surrounding whitespace, "NaN", "Infinity"),
 * so a field in any of those spellings is wire no honest
 * native side sent, and reads as absent — the same null every
 * native float site already treats as malformed. The sites
 * keep their finite / Float-range checks (steps 552–554): a
 * canonical-shaped field with a huge integer part still parses
 * to Infinity and is refused there. Canonical fields pass
 * through bit-for-bit, negative zero included.
 */
private fun isNativeFloatForm(field: String): Boolean {
    var i = 0
    if (i < field.length && field[i] == '-') i++
    val intStart = i
    while (i < field.length && field[i] in '0'..'9') i++
    if (i == intStart) return false
    if (i - intStart > 1 && field[intStart] == '0') return false
    if (i >= field.length || field[i] != '.') return false
    i++
    val fracStart = i
    while (i < field.length && field[i] in '0'..'9') i++
    return i == field.length && i - fracStart == 6
}

internal fun parseNativeDoubleOrNull(field: String): Double? =
    if (isNativeFloatForm(field)) field.toDoubleOrNull() else null

internal fun parseNativeFloatOrNull(field: String): Float? =
    if (isNativeFloatForm(field)) field.toFloatOrNull() else null

/**
 * Canonical flag parsing for the native JNI wire (M6 step 582),
 * the flag twin of the number rules above.
 *
 * Every two-valued flag field the native side sends is exactly
 * "1" or "0" (the JNI `flag_string` / ternary form). The parsers
 * read them as `field == "1"`, so any other spelling — "2",
 * "true", "", " 1", "0.000000" — silently aliased false: wire
 * no honest native side sent reading as a real not-render, an
 * invalid gaze / controller / hand / body pose, or an unknown
 * extension list, instead of the malformed result every other
 * garbage field produces (the face sample's valid flag already
 * refused this way). Null here is that malformed form; each
 * site routes it to its existing malformed path. Canonical
 * "1" / "0" pass bit-for-bit.
 */
internal fun parseNativeFlagOrNull(field: String): Boolean? = when (field) {
    "1" -> true
    "0" -> false
    else -> null
}

/**
 * Canonical tri-state flag parsing for the native JNI wire
 * (M6 step 583), the tri-state twin of the flag rule above.
 *
 * The capture flags — session attach (eight fields), sample
 * create (four), face create (two) — are exactly "1", "0", or
 * "" (unknown / not attempted): the JNI `flag_string(known,
 * value)`, `created_flag(enabled, created)`, and face-create
 * forms emit nothing else. The parsers read anything else as
 * null too, so "2", "true", " 1", or "01" silently aliased
 * the documented unknown — wire no honest native side sent
 * reading as an unreported capture capability instead of the
 * malformed result every other garbage field produces. The
 * wrapper keeps unknown (a real value, [value] null) distinct
 * from malformed (this function returning null); each site
 * routes malformed to its existing malformed path. Canonical
 * "1" / "0" / "" pass bit-for-bit.
 */
internal class NativeTriStateFlag(val value: Boolean?)

internal fun parseNativeTriStateFlagOrNull(
    field: String,
): NativeTriStateFlag? = when (field) {
    "1" -> NativeTriStateFlag(true)
    "0" -> NativeTriStateFlag(false)
    "" -> NativeTriStateFlag(null)
    else -> null
}
