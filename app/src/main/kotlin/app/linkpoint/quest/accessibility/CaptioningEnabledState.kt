package app.linkpoint.quest.accessibility

/**
 * M6 step 1000 — the captioning
 * enabled state contract, pure
 * decision half
 * (docs/M6-CAPTIONING-ENABLED-STATE.md).
 *
 * Step 999 exhausted the
 * AccessibilityManager surface
 * except its service-list
 * getters, unread by design,
 * and named CaptioningManager
 * next; it was still unread
 * (grep confirmed,
 * case-insensitive — no hits).
 * Honest shape: the platform
 * reports whether captioning
 * is enabled for the wearer.
 * The classifier takes that
 * answer whole — true is
 * ENABLED, false is DISABLED.
 * A refused read or missing
 * service is UNKNOWN (null),
 * never disabled.
 * CaptioningManager.isEnabled
 * dates to API 19
 * (api-versions.xml), below
 * minSdk 29, so the activity
 * read needs no guard. No
 * state speaks in-world:
 * either answer is an ordinary
 * platform answer — flat word
 * only, like the tool request
 * word. The flat status always
 * names the state beside the
 * tool request. The shell
 * never changes captioning
 * behaviour and never refuses
 * a login over this word; the
 * caption style, locale and
 * font scale are never read.
 * No listener: the read lands
 * at create and on resume.
 * Reading needs no permission;
 * the manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** Captioning enabled, as classified. */
enum class CaptioningEnabledState {
    /** No read or a refused read. */
    UNKNOWN,

    /** Platform reports captioning enabled. */
    ENABLED,

    /** Platform reports captioning disabled. */
    DISABLED,
}

/**
 * Classify one platform read.
 * Null (refused read, missing
 * service) is UNKNOWN, never
 * disabled.
 */
fun captioningEnabledState(
    enabled: Boolean?,
): CaptioningEnabledState = when (enabled) {
    null -> CaptioningEnabledState.UNKNOWN
    true -> CaptioningEnabledState.ENABLED
    false -> CaptioningEnabledState.DISABLED
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun captioningEnabledIsNoted(
    state: CaptioningEnabledState,
): Boolean = false

/** The flat status word, always shown. */
fun captioningEnabledStatusWord(
    state: CaptioningEnabledState,
): String = when (state) {
    CaptioningEnabledState.UNKNOWN -> "unknown"
    CaptioningEnabledState.ENABLED -> "enabled"
    CaptioningEnabledState.DISABLED -> "disabled"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun captioningEnabledLoopLine(
    state: CaptioningEnabledState,
): String = ""
