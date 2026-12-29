package app.linkpoint.quest.accessibility

/**
 * M6 step 1001 — the system audio
 * captioning state contract, pure
 * decision half
 * (docs/M6-SYSTEM-AUDIO-CAPTIONING-STATE.md).
 *
 * Step 1000 read whether captioning
 * is enabled and named the remaining
 * CaptioningManager getters next;
 * isSystemAudioCaptioningEnabled was
 * still unread (grep confirmed,
 * case-insensitive — no hits).
 * Honest shape: the platform
 * reports whether system-audio
 * captioning is enabled for the
 * wearer, a distinct answer from
 * captioning overall. The classifier
 * takes that answer whole — true is
 * ENABLED, false is DISABLED.
 * A refused read, missing service,
 * or a platform below API 33 is
 * UNKNOWN (null), never disabled:
 * isSystemAudioCaptioningEnabled
 * dates to API 33
 * (api-versions.xml), above
 * minSdk 29, so the activity read
 * is guarded. No state speaks
 * in-world: either answer is an
 * ordinary platform answer — flat
 * word only, like the captioning
 * word. The flat status always
 * names the state beside it. The
 * shell never changes captioning
 * behaviour and never refuses a
 * login over this word; the caption
 * style, locale and font scale are
 * never read. No listener: the read
 * lands at create and on resume.
 * Reading needs no permission; the
 * manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** System audio captioning, as classified. */
enum class SystemAudioCaptioningState {
    /** No read, a refused read, or below API 33. */
    UNKNOWN,

    /** Platform reports it enabled. */
    ENABLED,

    /** Platform reports it disabled. */
    DISABLED,
}

/**
 * Classify one platform read.
 * Null (refused read, missing
 * service, below API 33) is
 * UNKNOWN, never disabled.
 */
fun systemAudioCaptioningState(
    enabled: Boolean?,
): SystemAudioCaptioningState = when (enabled) {
    null -> SystemAudioCaptioningState.UNKNOWN
    true -> SystemAudioCaptioningState.ENABLED
    false -> SystemAudioCaptioningState.DISABLED
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun systemAudioCaptioningIsNoted(
    state: SystemAudioCaptioningState,
): Boolean = false

/** The flat status word, always shown. */
fun systemAudioCaptioningStatusWord(
    state: SystemAudioCaptioningState,
): String = when (state) {
    SystemAudioCaptioningState.UNKNOWN -> "unknown"
    SystemAudioCaptioningState.ENABLED -> "enabled"
    SystemAudioCaptioningState.DISABLED -> "disabled"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun systemAudioCaptioningLoopLine(
    state: SystemAudioCaptioningState,
): String = ""
