package app.linkpoint.quest.network

/**
 * M6 step 986 — the network
 * background-data state
 * contract, pure decision half
 * (docs/M6-NETWORK-BACKGROUND-DATA-STATE.md).
 *
 * Step 985 read the preferred
 * network type; the platform's
 * legacy background-data
 * setting was still unread —
 * nothing read
 * getBackgroundDataSetting
 * (grep confirmed,
 * case-insensitive; named only
 * as a survey candidate in
 * step 984's doc). It matters
 * beside the preference word:
 * a disallowed background-data
 * setting explains stalled
 * background sync that a
 * routing reading would not
 * show. Honest shape: the
 * platform boolean is
 * classified whole — true
 * allowed, false disallowed —
 * and a refused or absent
 * read is UNKNOWN, never
 * guessed at. The getter is
 * deprecated since API 15
 * (api-versions.xml, since
 * API 3) but still present
 * and answers a one-shot
 * read, like step 985's
 * preference; the read site
 * suppresses the deprecation.
 * Disallowed speaks in-world
 * (it can starve background
 * work); allowed is ordinary
 * and silent, unknown never
 * guesses. The flat status
 * always names the state
 * beside network preference.
 * The shell never changes
 * networking and never
 * refuses a login over this
 * word. No receiver: the read
 * lands at create and on
 * resume. Reading rides step
 * 923's ACCESS_NETWORK_STATE;
 * the manifest is untouched.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** The background-data setting, as classified. */
enum class NetworkBackgroundDataState {
    /** No read, or a refused read. */
    UNKNOWN,

    /** Background data allowed (true). */
    ALLOWED,

    /** Background data disallowed (false). */
    DISALLOWED,
}

/**
 * Classify one platform read.
 * Null (refused read, no
 * connectivity service) is
 * UNKNOWN, never disallowed.
 */
fun networkBackgroundDataState(
    rawAllowed: Boolean?,
): NetworkBackgroundDataState = when (rawAllowed) {
    null -> NetworkBackgroundDataState.UNKNOWN
    true -> NetworkBackgroundDataState.ALLOWED
    false -> NetworkBackgroundDataState.DISALLOWED
}

/**
 * Whether the state earns the
 * in-world word: disallowed
 * only — allowed is ordinary,
 * unknown must not guess.
 */
fun networkBackgroundDataIsNoted(
    state: NetworkBackgroundDataState,
): Boolean =
    state == NetworkBackgroundDataState.DISALLOWED

/** The flat status word, always shown. */
fun networkBackgroundDataStatusWord(
    state: NetworkBackgroundDataState,
): String = when (state) {
    NetworkBackgroundDataState.UNKNOWN -> "unknown"
    NetworkBackgroundDataState.ALLOWED -> "allowed"
    NetworkBackgroundDataState.DISALLOWED -> "disallowed"
}

/**
 * The in-world suffix: only
 * disallowed speaks.
 */
fun networkBackgroundDataLoopLine(
    state: NetworkBackgroundDataState,
): String = when (state) {
    NetworkBackgroundDataState.DISALLOWED ->
        " — BACKGROUND DATA OFF"
    NetworkBackgroundDataState.UNKNOWN,
    NetworkBackgroundDataState.ALLOWED -> ""
}
