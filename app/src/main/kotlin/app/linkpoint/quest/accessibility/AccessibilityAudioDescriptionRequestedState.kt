package app.linkpoint.quest.accessibility

/**
 * M6 step 996 — the accessibility
 * audio description requested
 * state contract, pure decision
 * half
 * (docs/M6-ACCESSIBILITY-AUDIO-DESCRIPTION-REQUESTED-STATE.md).
 *
 * Step 995 continued the
 * AccessibilityManager surface
 * and named the remaining
 * getters; whether audio
 * description is requested was
 * still unread (grep confirmed,
 * case-insensitive — no hits).
 * Honest shape: the platform
 * says whether the user has
 * requested audio description,
 * and the classifier takes that
 * answer whole — requested or
 * not requested. A refused
 * read, missing service, or a
 * platform below API 33 is
 * UNKNOWN (null), never not
 * requested.
 * isAudioDescriptionRequested
 * dates to API 33
 * (api-versions.xml), above
 * minSdk 29, so the activity
 * read is guarded with
 * Build.VERSION.SDK_INT >= 33
 * and below that reads null.
 * No state speaks in-world:
 * requested and not requested
 * are both ordinary platform
 * answers — flat word only,
 * like the recommended timeout
 * word. The flat status always
 * names the state beside the
 * recommended timeout. The
 * shell never changes
 * accessibility behaviour and
 * never refuses a login over
 * this word; which services
 * run is never read. No
 * listener: the read lands at
 * create and on resume.
 * Reading needs no permission;
 * the manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** Audio description requested, as classified. */
enum class AccessibilityAudioDescriptionRequestedState {
    /** No read, a refused read, or below API 33. */
    UNKNOWN,

    /** Platform says audio description is not requested. */
    NOT_REQUESTED,

    /** Platform says audio description is requested. */
    REQUESTED,
}

/**
 * Classify one platform read.
 * Null (refused read, missing
 * service, below API 33) is
 * UNKNOWN, never not
 * requested; true is REQUESTED;
 * false is NOT_REQUESTED.
 */
fun accessibilityAudioDescriptionRequestedState(
    requested: Boolean?,
): AccessibilityAudioDescriptionRequestedState = when (requested) {
    null ->
        AccessibilityAudioDescriptionRequestedState.UNKNOWN
    true ->
        AccessibilityAudioDescriptionRequestedState.REQUESTED
    false ->
        AccessibilityAudioDescriptionRequestedState.NOT_REQUESTED
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun accessibilityAudioDescriptionRequestedIsNoted(
    state: AccessibilityAudioDescriptionRequestedState,
): Boolean = false

/** The flat status word, always shown. */
fun accessibilityAudioDescriptionRequestedStatusWord(
    state: AccessibilityAudioDescriptionRequestedState,
): String = when (state) {
    AccessibilityAudioDescriptionRequestedState.UNKNOWN -> "unknown"
    AccessibilityAudioDescriptionRequestedState.NOT_REQUESTED ->
        "not requested"
    AccessibilityAudioDescriptionRequestedState.REQUESTED -> "requested"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun accessibilityAudioDescriptionRequestedLoopLine(
    state: AccessibilityAudioDescriptionRequestedState,
): String = ""
