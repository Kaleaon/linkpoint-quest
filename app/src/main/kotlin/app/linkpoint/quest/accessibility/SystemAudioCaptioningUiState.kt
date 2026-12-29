package app.linkpoint.quest.accessibility

/**
 * M6 step 1002 — the system audio
 * captioning UI state contract, pure
 * decision half
 * (docs/M6-SYSTEM-AUDIO-CAPTIONING-UI-STATE.md).
 *
 * Step 1001 read whether system-audio
 * captioning is enabled and named the
 * remaining CaptioningManager getters
 * next; isSystemAudioCaptioningUiEnabled
 * was still unread (grep confirmed,
 * case-insensitive — no hits).
 * Honest shape: the platform
 * reports whether the system-audio
 * captioning UI is enabled for the
 * wearer, a distinct answer from
 * system-audio captioning itself.
 * The classifier takes that answer
 * whole — true is ENABLED, false
 * is DISABLED. A refused read,
 * missing service, or a platform
 * below API 33 is UNKNOWN (null),
 * never disabled:
 * isSystemAudioCaptioningUiEnabled
 * dates to API 33
 * (api-versions.xml), above
 * minSdk 29, so the activity read
 * is guarded. No state speaks
 * in-world: either answer is an
 * ordinary platform answer — flat
 * word only, like the system audio
 * captioning word. The flat status
 * always names the state beside it.
 * The shell never changes captioning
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

/** System audio captioning UI, as classified. */
enum class SystemAudioCaptioningUiState {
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
fun systemAudioCaptioningUiState(
    enabled: Boolean?,
): SystemAudioCaptioningUiState = when (enabled) {
    null -> SystemAudioCaptioningUiState.UNKNOWN
    true -> SystemAudioCaptioningUiState.ENABLED
    false -> SystemAudioCaptioningUiState.DISABLED
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun systemAudioCaptioningUiIsNoted(
    state: SystemAudioCaptioningUiState,
): Boolean = false

/** The flat status word, always shown. */
fun systemAudioCaptioningUiStatusWord(
    state: SystemAudioCaptioningUiState,
): String = when (state) {
    SystemAudioCaptioningUiState.UNKNOWN -> "unknown"
    SystemAudioCaptioningUiState.ENABLED -> "enabled"
    SystemAudioCaptioningUiState.DISABLED -> "disabled"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun systemAudioCaptioningUiLoopLine(
    state: SystemAudioCaptioningUiState,
): String = ""
