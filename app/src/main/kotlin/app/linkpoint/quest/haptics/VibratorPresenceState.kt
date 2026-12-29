package app.linkpoint.quest.haptics

/**
 * M6 step 1005 — the vibrator
 * presence state contract, pure
 * decision half
 * (docs/M6-VIBRATOR-PRESENCE-STATE.md).
 *
 * Step 1004 named UiModeManager /
 * Vibrator getters as the next
 * unclaimed platform surface.
 * Vibrator hasVibrator was still
 * unread (grep confirmed,
 * case-insensitive — no hits).
 * Honest shape: the platform
 * reports whether the device has
 * a vibrator. The classifier takes
 * that answer whole — true is
 * PRESENT, false is ABSENT. A
 * refused read or a missing
 * service is UNKNOWN (null),
 * never absent: hasVibrator dates
 * to API 11 (api-versions.xml),
 * below minSdk 29, so the activity
 * read needs no guard. No state
 * speaks in-world: either answer
 * is an ordinary platform answer —
 * flat word only, like the location
 * services word. The flat status
 * always names the state beside
 * it. The shell never vibrates
 * anything and never refuses a
 * login over this word; no
 * amplitude, effect support or
 * vibration is ever read or
 * triggered — the boolean is the
 * whole surface.
 * No listener: the read lands at
 * create and on resume. Reading
 * needs no permission (VIBRATE
 * gates vibrating, not asking);
 * the manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** Vibrator presence, as classified. */
enum class VibratorPresenceState {
    /** No read or a refused read. */
    UNKNOWN,

    /** Platform reports a vibrator. */
    PRESENT,

    /** Platform reports none. */
    ABSENT,
}

/**
 * Classify one platform read.
 * Null (refused read, missing
 * service) is
 * UNKNOWN, never absent.
 */
fun vibratorPresenceState(
    present: Boolean?,
): VibratorPresenceState = when (present) {
    null -> VibratorPresenceState.UNKNOWN
    true -> VibratorPresenceState.PRESENT
    false -> VibratorPresenceState.ABSENT
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun vibratorPresenceIsNoted(
    state: VibratorPresenceState,
): Boolean = false

/** The flat status word, always shown. */
fun vibratorPresenceStatusWord(
    state: VibratorPresenceState,
): String = when (state) {
    VibratorPresenceState.UNKNOWN -> "unknown"
    VibratorPresenceState.PRESENT -> "present"
    VibratorPresenceState.ABSENT -> "absent"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun vibratorPresenceLoopLine(
    state: VibratorPresenceState,
): String = ""
