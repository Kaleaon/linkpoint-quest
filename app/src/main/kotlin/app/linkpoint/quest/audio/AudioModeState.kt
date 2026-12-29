package app.linkpoint.quest.audio

/**
 * M6 step 940 — the audio mode
 * state contract, pure decision
 * half (docs/M6-AUDIO-MODE-STATE.md).
 *
 * Steps 921–939 claimed the system
 * contracts around the session —
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction, app standby bucket,
 * interactive screen, keyguard,
 * do-not-disturb, ringer mode,
 * Wi-Fi radio, microphone mute.
 * Which audio mode the platform
 * is in was still unclaimed:
 * nothing read AudioManager's
 * mode (surveyed by grep: no
 * getMode / MODE_IN_CALL /
 * MODE_IN_COMMUNICATION anywhere
 * in the shell, tools or docs).
 * When another app or a call
 * holds the audio path in a
 * communication or call mode,
 * routing and levels change
 * under the session and the
 * shell had no word for the
 * cause. It is distinct from
 * its neighbours: volume (924)
 * is how loud, ringer mode (937)
 * and do-not-disturb (936) are
 * what may sound, microphone
 * mute (939) is whether the
 * wearer's voice can leave;
 * this is who holds the audio
 * path and in what shape.
 *
 * The state surfaces, never
 * gates: the flat status line
 * always names it beside
 * Microphone, and the in-world
 * line speaks only while the
 * mode is not normal. The shell
 * never changes the mode — no
 * setMode; the mode is the
 * platform's and the holding
 * app's call. There is no
 * mode-changed broadcast to
 * listen for, so the read is
 * taken at create and re-read
 * on resume.
 *
 * An unread state (a refused
 * read) reads unknown and never
 * alarms. Unknown is not
 * normal.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The audio mode, as the shell classifies it. */
enum class AudioModeState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** MODE_NORMAL: no call holds the audio path. */
    NORMAL,

    /** MODE_RINGTONE: a ring is sounding. */
    RINGTONE,

    /** MODE_IN_CALL: a telephony call holds the path. */
    IN_CALL,

    /** MODE_IN_COMMUNICATION: a VoIP-style call holds it. */
    IN_COMMUNICATION,

    /** MODE_CALL_SCREENING: a screening call holds it. */
    CALL_SCREENING,

    /** MODE_CALL_REDIRECT: a call is being redirected. */
    CALL_REDIRECT,

    /** MODE_COMMUNICATION_REDIRECT: likewise, VoIP side. */
    COMMUNICATION_REDIRECT,
}

/**
 * Classify one platform read of
 * the audio mode. The raw
 * answer arrives as an Int so
 * this half stays pure; null
 * for a refused read is
 * UNKNOWN, never guessed at.
 * Confirmed in the android-34
 * jar via javap: MODE_NORMAL 0,
 * MODE_RINGTONE 1, MODE_IN_CALL
 * 2, MODE_IN_COMMUNICATION 3,
 * MODE_CALL_SCREENING 4,
 * MODE_CALL_REDIRECT 5,
 * MODE_COMMUNICATION_REDIRECT 6,
 * MODE_CURRENT -1 and
 * MODE_INVALID -2 (both read
 * unknown here — neither is a
 * mode the path can be in),
 * getMode(), and setMode exists
 * (never called).
 */
fun audioModeState(
    rawMode: Int?,
): AudioModeState = when (rawMode) {
    0 -> AudioModeState.NORMAL
    1 -> AudioModeState.RINGTONE
    2 -> AudioModeState.IN_CALL
    3 -> AudioModeState.IN_COMMUNICATION
    4 -> AudioModeState.CALL_SCREENING
    5 -> AudioModeState.CALL_REDIRECT
    6 -> AudioModeState.COMMUNICATION_REDIRECT
    else -> AudioModeState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun audioModeIsWarning(
    state: AudioModeState,
): Boolean =
    state != AudioModeState.UNKNOWN &&
        state != AudioModeState.NORMAL

/**
 * The flat status line's
 * Audio mode word, always shown.
 */
fun audioModeStatusWord(
    state: AudioModeState,
): String = when (state) {
    AudioModeState.UNKNOWN -> "unknown"
    AudioModeState.NORMAL -> "normal"
    AudioModeState.RINGTONE -> "ringtone"
    AudioModeState.IN_CALL -> "in call"
    AudioModeState.IN_COMMUNICATION ->
        "in communication"
    AudioModeState.CALL_SCREENING ->
        "call screening"
    AudioModeState.CALL_REDIRECT ->
        "call redirect"
    AudioModeState.COMMUNICATION_REDIRECT ->
        "communication redirect"
}

/**
 * The in-world status suffix:
 * only a non-normal mode speaks.
 * NORMAL and UNKNOWN say
 * nothing.
 */
fun audioModeLoopLine(
    state: AudioModeState,
): String = when (state) {
    AudioModeState.RINGTONE ->
        " — AUDIO RINGTONE"
    AudioModeState.IN_CALL ->
        " — AUDIO IN CALL"
    AudioModeState.IN_COMMUNICATION ->
        " — AUDIO IN COMMUNICATION"
    AudioModeState.CALL_SCREENING ->
        " — AUDIO CALL SCREENING"
    AudioModeState.CALL_REDIRECT ->
        " — AUDIO CALL REDIRECT"
    AudioModeState.COMMUNICATION_REDIRECT ->
        " — AUDIO COMMUNICATION REDIRECT"
    AudioModeState.UNKNOWN,
    AudioModeState.NORMAL -> ""
}
