package app.linkpoint.quest.audio

/**
 * M6 step 944 — the stream mute
 * state contract, pure decision
 * half
 * (docs/M6-STREAM-MUTE-STATE.md).
 *
 * Steps 921–943 claimed the system
 * contracts around the session —
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction, app standby bucket,
 * interactive screen, keyguard,
 * do-not-disturb, ringer mode,
 * Wi-Fi radio, microphone mute,
 * audio mode, Bluetooth SCO,
 * speakerphone, Bluetooth A2DP.
 * Whether the music stream is
 * muted at platform level was
 * still unclaimed: nothing read
 * AudioManager's isStreamMute
 * (surveyed by grep: no
 * isStreamMute anywhere in the
 * shell, tools or docs). While
 * the stream is muted, world
 * sound and parcel music are
 * silenced by the platform
 * however healthy every other
 * audio word reads, and the
 * shell had no word for the
 * cause. It is distinct from its
 * neighbours: volume (924) is
 * how loud — a zero there cannot
 * say whether the level was
 * turned down or the stream was
 * muted, and unmuting restores
 * the level mute preserved;
 * microphone mute (939) silences
 * voice going out, this silences
 * sound coming in; ringer mode
 * and do-not-disturb govern
 * ringing and notifications,
 * audio mode (940) is who holds
 * the path, and the SCO (941),
 * speakerphone (942) and A2DP
 * (943) words are routes — a
 * muted stream is silent on
 * every route. Scope is
 * STREAM_MUSIC only: every sound
 * this shell makes lands there
 * (USAGE_MEDIA and USAGE_GAME,
 * step 924; volumeControlStream
 * likewise), and no voice-call
 * stream is used, so reading
 * STREAM_VOICE_CALL would name a
 * stream nothing here plays on.
 *
 * The state surfaces, never
 * gates: the flat status line
 * always names it beside
 * Bluetooth A2DP, and the
 * in-world line speaks only
 * while the stream is muted.
 * The shell never changes the
 * mute — no setStreamMute, no
 * adjustStreamVolume; the mute
 * is the wearer's and the
 * platform's call. No receiver:
 * AudioManager publishes no
 * public stream-mute broadcast
 * (confirmed in the android-34
 * jar via javap — its ACTION_*
 * family covers becoming-noisy,
 * microphone mute, SCO,
 * speakerphone, headset and
 * HDMI, not stream mute), so
 * the read lands at create and
 * on resume, like audio mode
 * (940).
 *
 * An unread state (a refused
 * read) reads unknown and never
 * alarms. Unknown is not
 * unmuted.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The music stream mute, as the shell classifies it. */
enum class StreamMuteState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** isStreamMute: the platform silences the stream. */
    MUTED,

    /** The stream is not muted. */
    UNMUTED,
}

/**
 * Classify one platform read of
 * isStreamMute(STREAM_MUSIC).
 * The raw answer arrives as a
 * Boolean so this half stays
 * pure; null for a refused read
 * is UNKNOWN, never guessed at.
 * Confirmed in the android-34
 * jar via javap:
 * isStreamMute(int),
 * STREAM_MUSIC (3),
 * STREAM_VOICE_CALL (0, not
 * read — see above), and
 * setStreamMute /
 * adjustStreamVolume exist
 * (never called).
 */
fun streamMuteState(
    rawMuted: Boolean?,
): StreamMuteState = when (rawMuted) {
    true -> StreamMuteState.MUTED
    false -> StreamMuteState.UNMUTED
    null -> StreamMuteState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun streamMuteIsWarning(
    state: StreamMuteState,
): Boolean =
    state == StreamMuteState.MUTED

/**
 * The flat status line's
 * stream mute word, always shown.
 */
fun streamMuteStatusWord(
    state: StreamMuteState,
): String = when (state) {
    StreamMuteState.UNKNOWN -> "unknown"
    StreamMuteState.MUTED -> "muted"
    StreamMuteState.UNMUTED -> "unmuted"
}

/**
 * The in-world status suffix:
 * only a muted stream speaks.
 * UNMUTED and UNKNOWN say
 * nothing.
 */
fun streamMuteLoopLine(
    state: StreamMuteState,
): String = when (state) {
    StreamMuteState.MUTED ->
        " — STREAM MUTED"
    StreamMuteState.UNKNOWN,
    StreamMuteState.UNMUTED -> ""
}
