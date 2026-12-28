package app.linkpoint.quest.power

/**
 * M6 step 932 — the background-
 * restricted contract, pure
 * decision half
 * (docs/M6-BACKGROUND-RESTRICTED-STATE.md).
 *
 * Steps 921–931 claimed the system
 * contracts around the session —
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver. Background
 * restriction was still unclaimed:
 * nothing read
 * ActivityManager.isBackgroundRestricted
 * (surveyed by grep: no
 * isBackgroundRestricted /
 * appStandbyBucket anywhere in the
 * shell, tools or docs). That is
 * the platform's per-app verdict —
 * the wearer (or the platform, for
 * an app it judges abusive) placed
 * this app in the restricted
 * standby bucket, so its
 * background work, jobs and network
 * access are severely deferred
 * while it is not in the
 * foreground. It is distinct from
 * every neighbour: data saver
 * (931) is a network policy, doze
 * (929) is the device sleeping,
 * power-save (927) is a battery
 * policy — this one is about this
 * app alone, and it can stand
 * while all three read clear.
 * Foreground use is not what it
 * restricts, so a session in the
 * headset runs; what stalls is
 * everything the shell would do
 * after the wearer leaves for
 * Horizon settings, with no word
 * for the cause.
 *
 * The state surfaces, never gates:
 * the flat status line always
 * names it beside data saver, and
 * the in-world line speaks only
 * while restricted. Login is not
 * refused (foreground is not what
 * restriction defers), the circuit
 * is never torn down, and the
 * shell never asks to be let out
 * — no settings intent, no
 * exemption request; the bucket
 * is the wearer's/platform's call.
 *
 * An unread state (a refused
 * read) reads unknown and never
 * alarms. Unknown is not
 * unrestricted.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The background-restricted state, as the shell classifies it. */
enum class BackgroundRestrictedState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** The platform has not restricted this app's background work. */
    UNRESTRICTED,

    /** This app is in the restricted standby bucket. */
    RESTRICTED,
}

/**
 * Classify one platform read of
 * isBackgroundRestricted. The raw
 * answer arrives as a Boolean so
 * this half stays pure; null for
 * a refused read is UNKNOWN.
 */
fun backgroundRestrictedState(
    rawRestricted: Boolean?,
): BackgroundRestrictedState = when (rawRestricted) {
    true -> BackgroundRestrictedState.RESTRICTED
    false -> BackgroundRestrictedState.UNRESTRICTED
    null -> BackgroundRestrictedState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun backgroundRestrictedIsWarning(
    state: BackgroundRestrictedState,
): Boolean =
    state == BackgroundRestrictedState.RESTRICTED

/**
 * The flat status line's
 * background word, always shown.
 */
fun backgroundRestrictedStatusWord(
    state: BackgroundRestrictedState,
): String = when (state) {
    BackgroundRestrictedState.UNKNOWN -> "unknown"
    BackgroundRestrictedState.UNRESTRICTED ->
        "unrestricted"
    BackgroundRestrictedState.RESTRICTED -> "restricted"
}

/**
 * The in-world status suffix: only
 * restricted speaks. UNRESTRICTED
 * and UNKNOWN say nothing.
 */
fun backgroundRestrictedLoopLine(
    state: BackgroundRestrictedState,
): String = when (state) {
    BackgroundRestrictedState.RESTRICTED ->
        " — BACKGROUND RESTRICTED"
    BackgroundRestrictedState.UNKNOWN,
    BackgroundRestrictedState.UNRESTRICTED -> ""
}
