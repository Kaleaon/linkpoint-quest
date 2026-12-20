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
