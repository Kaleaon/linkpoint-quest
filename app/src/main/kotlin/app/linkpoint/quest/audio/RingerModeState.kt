package app.linkpoint.quest.audio

/**
 * M6 step 937 — the ringer-mode
 * contract, pure decision half
 * (docs/M6-RINGER-MODE-STATE.md).
 *
 * Steps 921–936 claimed the system
 * contracts around the session —
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction, app standby bucket,
 * interactive screen, keyguard,
 * do-not-disturb. Whether the
 * ringer mode lets ring and
 * notification sounds sound,
 * vibrate, or stay silent was
 * still unclaimed: nothing read
 * AudioManager.ringerMode or
 * listened for
 * RINGER_MODE_CHANGED_ACTION
 * (surveyed by grep: no
 * ringerMode / RINGER_MODE
 * anywhere in the shell, tools or
 * docs). With the ringer silent
 * or on vibrate, alerts the
 * wearer expects — an IM chime, a
 * script dialog's sound — never
 * sound, and the shell had no
 * word for the cause. It is
 * distinct from its neighbours:
 * volume (924) is how loud, DND
 * (936) is whether interruptions
 * may sound at all, this is
 * whether ring/notification
 * sounds sound, vibrate, or stay
 * silent.
 *
 * The state surfaces, never gates:
 * the flat status line always
 * names it beside DND, and the
 * in-world line speaks only while
 * silent or on vibrate. The shell
 * never sets the mode — no
 * setRingerMode; whether the
 * ringer sounds is the wearer's
 * call.
 *
 * An unread state (a refused read,
 * or any value this shell does
 * not know) reads unknown and
 * never alarms. Unknown is not
 * normal.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The ringer mode, as the shell classifies it. */
enum class RingerModeState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** RINGER_MODE_SILENT: no sound, no vibrate. */
    SILENT,

    /** RINGER_MODE_VIBRATE: vibrate, no sound. */
    VIBRATE,

    /** RINGER_MODE_NORMAL: sounds may sound. */
    NORMAL,
}

/**
 * Classify one platform read of
 * ringerMode. The raw answer
 * arrives as an Int so this half
 * stays pure; null for a refused
 * read and any value this shell
 * does not know are UNKNOWN.
 * Constants confirmed in the
 * android-34 jar via javap:
 * SILENT 0, VIBRATE 1, NORMAL 2.
 */
fun ringerModeState(
    rawMode: Int?,
): RingerModeState = when (rawMode) {
    0 -> RingerModeState.SILENT
    1 -> RingerModeState.VIBRATE
    2 -> RingerModeState.NORMAL
    else -> RingerModeState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun ringerModeIsWarning(
    state: RingerModeState,
): Boolean =
    state == RingerModeState.SILENT ||
        state == RingerModeState.VIBRATE

/**
 * The flat status line's ringer
 * word, always shown.
 */
fun ringerModeStatusWord(
    state: RingerModeState,
): String = when (state) {
    RingerModeState.UNKNOWN -> "unknown"
    RingerModeState.SILENT -> "silent"
    RingerModeState.VIBRATE -> "vibrate"
    RingerModeState.NORMAL -> "normal"
}

/**
 * The in-world status suffix: only
 * a silent or vibrate ringer
 * speaks, each on its own word.
 * NORMAL and UNKNOWN say nothing.
 */
fun ringerModeLoopLine(
    state: RingerModeState,
): String = when (state) {
    RingerModeState.SILENT ->
        " — RINGER SILENT"
    RingerModeState.VIBRATE ->
        " — RINGER VIBRATE"
    RingerModeState.UNKNOWN,
    RingerModeState.NORMAL -> ""
}
