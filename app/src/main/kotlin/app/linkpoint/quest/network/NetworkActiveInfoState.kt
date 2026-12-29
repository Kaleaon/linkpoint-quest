package app.linkpoint.quest.network

/**
 * M6 step 987 — the network
 * active-info state contract,
 * pure decision half
 * (docs/M6-NETWORK-ACTIVE-INFO-STATE.md).
 *
 * Step 986 read the legacy
 * background-data setting; the
 * platform's active-network
 * info was still unread —
 * nothing read
 * getActiveNetworkInfo (grep
 * confirmed, case-insensitive;
 * named only as a survey
 * candidate in step 984's
 * doc). Its sibling candidate
 * getProcessDefaultNetwork is
 * a deprecated alias of step
 * 980's bound network, so it
 * would duplicate that word;
 * this one is its own surface.
 * Honest shape: presence only
 * — the classifier takes a
 * Boolean, and the NetworkInfo
 * object itself (type,
 * subtype, names, reason,
 * extra info) is never read.
 * A null NetworkInfo from the
 * platform is ABSENT (arrives
 * as false); a refused read or
 * no connectivity service is
 * UNKNOWN (null), never
 * absent. The getter is
 * deprecated since API 29
 * (api-versions.xml) but still
 * present and answers a
 * one-shot read, like step
 * 986's setting; the read site
 * suppresses the deprecation.
 * Neither state speaks
 * in-world: present is
 * ordinary, and absent can be
 * ordinary during network
 * transitions while the other
 * network words already warn
 * — flat word only, like the
 * bound-network word. The flat
 * status always names the
 * state beside background
 * data. The shell never
 * changes networking and never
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

/** The active-network info, as classified. */
enum class NetworkActiveInfoState {
    /** No read, or a refused read. */
    UNKNOWN,

    /** Platform returned a NetworkInfo. */
    PRESENT,

    /** Platform returned null NetworkInfo. */
    ABSENT,
}

/**
 * Classify one platform read.
 * Null (refused read, no
 * connectivity service) is
 * UNKNOWN, never absent;
 * false (platform returned a
 * null NetworkInfo) is ABSENT.
 */
fun networkActiveInfoState(
    rawPresent: Boolean?,
): NetworkActiveInfoState = when (rawPresent) {
    null -> NetworkActiveInfoState.UNKNOWN
    true -> NetworkActiveInfoState.PRESENT
    false -> NetworkActiveInfoState.ABSENT
}

/**
 * Whether the state earns the
 * in-world word: none — flat
 * word only.
 */
fun networkActiveInfoIsNoted(
    state: NetworkActiveInfoState,
): Boolean = false

/** The flat status word, always shown. */
fun networkActiveInfoStatusWord(
    state: NetworkActiveInfoState,
): String = when (state) {
    NetworkActiveInfoState.UNKNOWN -> "unknown"
    NetworkActiveInfoState.PRESENT -> "present"
    NetworkActiveInfoState.ABSENT -> "absent"
}

/**
 * The in-world suffix: always
 * empty — flat word only.
 */
fun networkActiveInfoLoopLine(
    state: NetworkActiveInfoState,
): String = ""
