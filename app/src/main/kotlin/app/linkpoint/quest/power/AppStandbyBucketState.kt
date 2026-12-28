package app.linkpoint.quest.power

/**
 * M6 step 933 — the app standby
 * bucket contract, pure decision
 * half
 * (docs/M6-APP-STANDBY-BUCKET-STATE.md).
 *
 * Steps 921–932 claimed the system
 * contracts around the session —
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver, background
 * restriction. Step 932's read is
 * binary: restricted or not. The
 * bucket behind it was still
 * unclaimed — nothing read
 * UsageStatsManager's
 * getAppStandbyBucket (surveyed by
 * grep: appStandbyBucket stood
 * only as a negative pin in the
 * step-932 harness and a docs
 * mention). The bucket is the
 * granularity the binary hides:
 * exempted, active, working set,
 * frequent, rare, restricted and
 * never say how hard the platform
 * defers this app's jobs, alarms
 * and network access while it is
 * not in the foreground, so a
 * deferral the wearer meets after
 * leaving for Horizon settings
 * carries its degree, not just a
 * yes/no at the far end. It is
 * distinct from every neighbour:
 * background restriction (932) is
 * the restricted verdict alone,
 * data saver (931) is a network
 * policy, doze (929) is the device
 * sleeping, power-save (927) is a
 * battery policy — this one grades
 * this app alone, and it can stand
 * at rare while all of them read
 * clear.
 *
 * The state surfaces, never gates:
 * the flat status line always
 * names it beside background, and
 * the in-world line speaks only
 * at restricted and never. Login
 * is not refused (foreground is
 * not what the bucket defers),
 * the circuit is never torn down,
 * and the shell never asks to be
 * moved up a bucket — no settings
 * intent, no exemption request,
 * no PACKAGE_USAGE_STATS; the
 * bucket is the wearer's /
 * platform's call, and reading
 * this app's own bucket needs no
 * permission.
 *
 * An unread state (a refused read,
 * or a value this build does not
 * know) reads unknown and never
 * alarms. Unknown is not active.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest
 * runs it.
 */

/** The app standby bucket, as the shell classifies it. */
enum class AppStandbyBucketState {
    /** No read has landed, or it could not answer. */
    UNKNOWN,

    /** Exempt from standby deferral entirely. */
    EXEMPTED,

    /** In active use; no standby deferral. */
    ACTIVE,

    /** Regularly used; mild deferral. */
    WORKING_SET,

    /** Used often but not daily; more deferral. */
    FREQUENT,

    /** Rarely used; heavy deferral. */
    RARE,

    /** Restricted by wearer/platform; severe deferral. */
    RESTRICTED,

    /** Never used; the heaviest deferral. */
    NEVER,
}

/**
 * Classify one platform read of
 * getAppStandbyBucket. The raw
 * answer arrives as an Int so
 * this half stays pure; null for
 * a refused read, and any value
 * this build does not know, is
 * UNKNOWN. The values are the
 * platform's: 10/20/30/40/45 are
 * the public STANDBY_BUCKET_*
 * constants in the android-34
 * jar; 5 (exempted) and 50
 * (never) are platform values the
 * read can return without a
 * public constant there.
 */
fun appStandbyBucketState(
    rawBucket: Int?,
): AppStandbyBucketState = when (rawBucket) {
    5 -> AppStandbyBucketState.EXEMPTED
    10 -> AppStandbyBucketState.ACTIVE
    20 -> AppStandbyBucketState.WORKING_SET
    30 -> AppStandbyBucketState.FREQUENT
    40 -> AppStandbyBucketState.RARE
    45 -> AppStandbyBucketState.RESTRICTED
    50 -> AppStandbyBucketState.NEVER
    else -> AppStandbyBucketState.UNKNOWN
}

/** Whether the state earns the in-world word. */
fun appStandbyBucketIsWarning(
    state: AppStandbyBucketState,
): Boolean =
    state == AppStandbyBucketState.RESTRICTED ||
        state == AppStandbyBucketState.NEVER

/**
 * The flat status line's standby
 * word, always shown.
 */
fun appStandbyBucketStatusWord(
    state: AppStandbyBucketState,
): String = when (state) {
    AppStandbyBucketState.UNKNOWN -> "unknown"
    AppStandbyBucketState.EXEMPTED -> "exempted"
    AppStandbyBucketState.ACTIVE -> "active"
    AppStandbyBucketState.WORKING_SET -> "working set"
    AppStandbyBucketState.FREQUENT -> "frequent"
    AppStandbyBucketState.RARE -> "rare"
    AppStandbyBucketState.RESTRICTED -> "restricted"
    AppStandbyBucketState.NEVER -> "never"
}

/**
 * The in-world status suffix: only
 * restricted and never speak, each
 * on its own word. Every milder
 * bucket and UNKNOWN say nothing.
 */
fun appStandbyBucketLoopLine(
    state: AppStandbyBucketState,
): String = when (state) {
    AppStandbyBucketState.RESTRICTED ->
        " — STANDBY RESTRICTED"
    AppStandbyBucketState.NEVER ->
        " — STANDBY NEVER"
    AppStandbyBucketState.UNKNOWN,
    AppStandbyBucketState.EXEMPTED,
    AppStandbyBucketState.ACTIVE,
    AppStandbyBucketState.WORKING_SET,
    AppStandbyBucketState.FREQUENT,
    AppStandbyBucketState.RARE -> ""
}
