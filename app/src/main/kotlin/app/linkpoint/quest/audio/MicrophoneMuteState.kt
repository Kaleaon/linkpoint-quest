package app.linkpoint.quest.audio

/**
 * M6 step 939 — the microphone
 * mute state contract, pure
 * decision half
 * (docs/M6-MICROPHONE-MUTE-STATE.md).
 *
 * Steps 921–938 claimed the system
 * contracts around the session —
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction, app standby bucket,
 * interactive screen, keyguard,
 * do-not-disturb, ringer mode,
 * Wi-Fi radio. Whether the
 * platform microphone is muted
 * was still unclaimed: nothing
 * read AudioManager's
 * isMicrophoneMute or listened
 * for
 * ACTION_MICROPHONE_MUTE_CHANGED
 * (surveyed by grep: no
 * isMicrophoneMute /
 * ACTION_MICROPHONE_MUTE_CHANGED
 * anywhere in the shell, tools
 * or docs). With the microphone
 * muted at platform level, voice
 * would go nowhere and the shell
 * had no word for the cause. It
 * is distinct from its
 * neighbours: volume (924) is
 * how loud, ringer mode (937)
 * and do-not-disturb (936) are
 * what may sound; this is
 * whether the wearer's own voice
 * can leave at all.
 *
 * The state surfaces, never
 * gates: the flat status line
 * always names it beside Wi-Fi,
 * and the in-world line speaks
 * only while muted. The shell
 * never changes the mute — no
 * setMicrophoneMute; whether the
 * microphone is muted is the
 * wearer's call.
 *
 * An unread state (a refused
 * read) reads unknown and never
 * alarms. Unknown is not
 * unmuted.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The microphone mute state, as the shell classifies it. */
enum class MicrophoneMuteState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** isMicrophoneMute: voice goes nowhere. */
    MUTED,

    /** Not muted at platform level. */
    UNMUTED,
}

/**
 * Classify one platform read of
 * isMicrophoneMute. The raw
 * answer arrives as a Boolean
 * so this half stays pure; null
 * for a refused read is
 * UNKNOWN, never guessed at.
 * Confirmed in the android-34
 * jar via javap:
 * isMicrophoneMute(),
 * ACTION_MICROPHONE_MUTE_CHANGED,
 * and setMicrophoneMute exists
 * (never called).
 */
fun microphoneMuteState(
    rawMuted: Boolean?,
): MicrophoneMuteState = when (rawMuted) {
    true -> MicrophoneMuteState.MUTED
    false -> MicrophoneMuteState.UNMUTED
    null -> MicrophoneMuteState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun microphoneMuteIsWarning(
    state: MicrophoneMuteState,
): Boolean =
    state == MicrophoneMuteState.MUTED

/**
 * The flat status line's
 * Microphone word, always shown.
 */
fun microphoneMuteStatusWord(
    state: MicrophoneMuteState,
): String = when (state) {
    MicrophoneMuteState.UNKNOWN -> "unknown"
    MicrophoneMuteState.MUTED -> "muted"
    MicrophoneMuteState.UNMUTED -> "unmuted"
}

/**
 * The in-world status suffix:
 * only a muted microphone
 * speaks. UNMUTED and UNKNOWN
 * say nothing.
 */
fun microphoneMuteLoopLine(
    state: MicrophoneMuteState,
): String = when (state) {
    MicrophoneMuteState.MUTED ->
        " — MIC MUTED"
    MicrophoneMuteState.UNKNOWN,
    MicrophoneMuteState.UNMUTED -> ""
}
