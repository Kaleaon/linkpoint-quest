package app.linkpoint.quest.haptics

/**
 * M6 step 1018 — the vibrator
 * ids state contract, pure
 * decision half
 * (docs/M6-VIBRATOR-IDS-STATE.md).
 *
 * Step 1017 named
 * VibratorManager.getVibratorIds
 * next. It was still unread
 * (grep confirmed,
 * case-insensitive). Honest
 * shape: it answers every
 * vibrator id the platform
 * enumerates as an int array
 * — so it can say whether
 * the platform enumerates
 * none, one, or several
 * vibrators, which the
 * single-vibrator id word
 * (step 1017) cannot. The
 * raw ids are identifiers,
 * so they are never stored
 * or shown, and the exact
 * count beyond one is never
 * shown either: only the
 * flat bucket word survives
 * the read. An empty array
 * is NONE, one id is SINGLE,
 * more than one is MULTIPLE.
 * A negative or repeated id
 * names no honest
 * enumeration and is
 * UNKNOWN, never none. A
 * refused read, a missing
 * service, or a device below
 * API 31 (VibratorManager
 * dates to API 31 in
 * api-versions.xml, above
 * minSdk 29, so the activity
 * read is guarded) is
 * likewise UNKNOWN. No state
 * speaks in-world: every
 * answer is an ordinary
 * platform answer — flat
 * word only, like the
 * vibrator id word. The
 * shell never vibrates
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

/** Vibrator ids, as classified. */
enum class VibratorIdsState {
    /** No read, refused, malformed, or below API 31. */
    UNKNOWN,

    /** The platform enumerates no vibrator. */
    NONE,

    /** The platform enumerates one vibrator. */
    SINGLE,

    /** The platform enumerates several vibrators. */
    MULTIPLE,
}

/**
 * Classify one platform read
 * of the vibrator ids. Null
 * (refused read, missing
 * service, below API 31) and
 * malformed arrays (a
 * negative or repeated id)
 * are UNKNOWN, never none;
 * empty is NONE, one id is
 * SINGLE, more is MULTIPLE.
 * The raw ids and the exact
 * count beyond one are
 * never stored or shown.
 */
fun vibratorIdsState(
    ids: IntArray?,
): VibratorIdsState = when {
    ids == null ->
        VibratorIdsState.UNKNOWN
    ids.any { it < 0 } ->
        VibratorIdsState.UNKNOWN
    ids.distinct().size != ids.size ->
        VibratorIdsState.UNKNOWN
    ids.isEmpty() ->
        VibratorIdsState.NONE
    ids.size == 1 ->
        VibratorIdsState.SINGLE
    else -> VibratorIdsState.MULTIPLE
}

/**
 * Whether the state earns
 * the in-world word: none —
 * flat word only.
 */
fun vibratorIdsIsNoted(
    state: VibratorIdsState,
): Boolean = false

/** The flat status word, always shown. */
fun vibratorIdsStatusWord(
    state: VibratorIdsState,
): String = when (state) {
    VibratorIdsState.UNKNOWN -> "unknown"
    VibratorIdsState.NONE -> "none"
    VibratorIdsState.SINGLE -> "single"
    VibratorIdsState.MULTIPLE -> "multiple"
}

/**
 * The in-world suffix:
 * always empty — flat word
 * only.
 */
fun vibratorIdsLoopLine(
    state: VibratorIdsState,
): String = ""
