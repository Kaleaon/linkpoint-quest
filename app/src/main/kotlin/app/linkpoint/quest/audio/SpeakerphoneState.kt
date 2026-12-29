package app.linkpoint.quest.audio

/**
 * M6 step 942 — the speakerphone
 * audio state contract, pure
 * decision half
 * (docs/M6-SPEAKERPHONE-STATE.md).
 *
 * Steps 921–941 claimed the system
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
 * audio mode, Bluetooth SCO.
 * Whether communication audio is
 * routed to the speakerphone was
 * still unclaimed: nothing read
 * AudioManager's isSpeakerphoneOn
 * or listened for
 * ACTION_SPEAKERPHONE_STATE_CHANGED
 * (surveyed by grep: no
 * speakerphone anywhere in the
 * shell, tools or docs). While
 * speakerphone holds, voice chat
 * plays out loud where the room
 * can hear it and echo back into
 * the microphone, and the shell
 * had no word for the cause. It
 * is distinct from its neighbours:
 * Bluetooth SCO (941) is the
 * narrowband headset route, audio
 * mode (940) is who holds the
 * path, microphone mute (939) is
 * whether voice can leave,
 * volume (924) is how loud; this
 * is whether voice comes out of
 * the speaker for the room.
 * Music-active and wired-headset
 * were considered: the former
 * has no broadcast and cannot
 * tell this app's own parcel
 * music from another app's, and
 * the latter's plug broadcast is
 * already the becoming-noisy
 * contract's territory (922).
 *
 * The state surfaces, never
 * gates: the flat status line
 * always names it beside
 * Bluetooth SCO, and the in-world
 * line speaks only while
 * speakerphone is on. The shell
 * never changes the route — no
 * setSpeakerphoneOn; the route
 * is the platform's and the
 * holding app's call.
 *
 * An unread state (a refused
 * read) reads unknown and never
 * alarms. Unknown is not off.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The speakerphone route, as the shell classifies it. */
enum class SpeakerphoneState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** isSpeakerphoneOn: voice plays out loud. */
    ON,

    /** Speakerphone is not the voice route. */
    OFF,
}

/**
 * Classify one platform read of
 * isSpeakerphoneOn. The raw
 * answer arrives as a Boolean
 * so this half stays pure; null
 * for a refused read is
 * UNKNOWN, never guessed at.
 * Confirmed in the android-34
 * jar via javap:
 * isSpeakerphoneOn(),
 * ACTION_SPEAKERPHONE_STATE_CHANGED,
 * and setSpeakerphoneOn exists
 * (never called).
 */
fun speakerphoneState(
    rawOn: Boolean?,
): SpeakerphoneState = when (rawOn) {
    true -> SpeakerphoneState.ON
    false -> SpeakerphoneState.OFF
    null -> SpeakerphoneState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun speakerphoneIsWarning(
    state: SpeakerphoneState,
): Boolean =
    state == SpeakerphoneState.ON

/**
 * The flat status line's
 * speakerphone word, always shown.
 */
fun speakerphoneStatusWord(
    state: SpeakerphoneState,
): String = when (state) {
    SpeakerphoneState.UNKNOWN -> "unknown"
    SpeakerphoneState.ON -> "on"
    SpeakerphoneState.OFF -> "off"
}

/**
 * The in-world status suffix:
 * only a speakerphone-held route
 * speaks. OFF and UNKNOWN say
 * nothing.
 */
fun speakerphoneLoopLine(
    state: SpeakerphoneState,
): String = when (state) {
    SpeakerphoneState.ON ->
        " — SPEAKERPHONE ON"
    SpeakerphoneState.UNKNOWN,
    SpeakerphoneState.OFF -> ""
}
