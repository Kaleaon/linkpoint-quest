package app.linkpoint.quest.accessibility

/**
 * M6 step 1003 — the call
 * captioning state contract, pure
 * decision half
 * (docs/M6-CALL-CAPTIONING-STATE.md).
 *
 * Step 1002 read whether the
 * system-audio captioning UI is
 * enabled and named the remaining
 * CaptioningManager getters next;
 * isCallCaptioningEnabled was
 * still unread (grep confirmed,
 * case-insensitive — no hits).
 * Honest shape: the platform
 * reports whether call captioning
 * is enabled for the wearer, a
 * distinct answer from system-audio
 * captioning and its UI. The
 * classifier takes that answer
 * whole — true is ENABLED, false
 * is DISABLED. A refused read,
 * missing service, or a platform
 * below API 33 is UNKNOWN (null),
 * never disabled:
 * isCallCaptioningEnabled dates
 * to API 33 (api-versions.xml),
 * above minSdk 29, so the activity
 * read is guarded. No state speaks
 * in-world: either answer is an
 * ordinary platform answer — flat
 * word only, like the system audio
 * captioning UI word. The flat
 * status always names the state
 * beside it. The shell never
 * changes captioning behaviour and
 * never refuses a login over this
 * word; the caption style, locale
 * and font scale are never read.
 * No listener: the read lands at
 * create and on resume. Reading
 * needs no permission; the
 * manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** Call captioning, as classified. */
enum class CallCaptioningState {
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
fun callCaptioningState(
    enabled: Boolean?,
): CallCaptioningState = when (enabled) {
    null -> CallCaptioningState.UNKNOWN
    true -> CallCaptioningState.ENABLED
    false -> CallCaptioningState.DISABLED
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun callCaptioningIsNoted(
    state: CallCaptioningState,
): Boolean = false

/** The flat status word, always shown. */
fun callCaptioningStatusWord(
    state: CallCaptioningState,
): String = when (state) {
    CallCaptioningState.UNKNOWN -> "unknown"
    CallCaptioningState.ENABLED -> "enabled"
    CallCaptioningState.DISABLED -> "disabled"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun callCaptioningLoopLine(
    state: CallCaptioningState,
): String = ""
