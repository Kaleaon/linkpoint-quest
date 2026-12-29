package app.linkpoint.quest.network

/**
 * M6 step 970 — the network
 * private-DNS state contract,
 * pure decision half
 * (docs/M6-NETWORK-PRIVATE-DNS-STATE.md).
 *
 * Step 969 claimed the DNS
 * server count off
 * LinkProperties; whether
 * private DNS (DNS-over-TLS)
 * is actually active on the
 * link was still unread —
 * nothing called
 * isPrivateDnsActive (grep
 * confirmed). It matters
 * beside step 969: a strict
 * private-DNS hostname that
 * fails validation can leave
 * resolution broken while the
 * server list looks fine, and
 * an active encrypted resolver
 * is worth naming when login
 * name lookups misbehave.
 *
 * Honest shape, mirroring the
 * positive-note steps: only
 * the boolean is read, never
 * the private-DNS server name
 * (getPrivateDnsServerName is
 * deliberately not called).
 * Active is a positive note
 * in-world; inactive is
 * ordinary — off, opportunistic
 * fallback, and strict failure
 * are indistinguishable from
 * this one boolean, so
 * inactive never warns and
 * never claims a fault. No
 * read is unknown, never
 * inactive. The flat status
 * always names the state
 * beside network dns. The
 * shell never changes DNS
 * settings and never refuses
 * a login over this word. No
 * receiver: the read lands at
 * create and on resume.
 * Reading rides step 923's
 * ACCESS_NETWORK_STATE; the
 * manifest is untouched. The
 * method is confirmed via
 * javap in android-34.
 *
 * UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** The active network's private DNS, as classified. */
enum class NetworkPrivateDnsState {
    /** No read has landed, or it carried no answer. */
    UNKNOWN,

    /** Private DNS is active: a positive note. */
    ACTIVE,

    /** Not active: ordinary, silent, proves nothing. */
    NOT_ACTIVE,
}

/**
 * Classify one platform read.
 * True is ACTIVE, false
 * NOT_ACTIVE; null (refused
 * read, no active network, no
 * link properties) is UNKNOWN,
 * never guessed at.
 */
fun networkPrivateDnsState(
    rawPrivateDnsActive: Boolean?,
): NetworkPrivateDnsState =
    when (rawPrivateDnsActive) {
        true -> NetworkPrivateDnsState.ACTIVE
        false -> NetworkPrivateDnsState.NOT_ACTIVE
        null -> NetworkPrivateDnsState.UNKNOWN
    }

/**
 * Whether the state earns the
 * in-world word: a positive
 * note, not a warning — only
 * active speaks; inactive and
 * unknown are silent.
 */
fun networkPrivateDnsIsNoted(
    state: NetworkPrivateDnsState,
): Boolean =
    state == NetworkPrivateDnsState.ACTIVE

/** The flat status word, always shown. */
fun networkPrivateDnsStatusWord(
    state: NetworkPrivateDnsState,
): String = when (state) {
    NetworkPrivateDnsState.UNKNOWN -> "unknown"
    NetworkPrivateDnsState.ACTIVE ->
        "private dns active"
    NetworkPrivateDnsState.NOT_ACTIVE ->
        "private dns off"
}

/**
 * The in-world suffix: only
 * active private DNS speaks,
 * as a positive note.
 */
fun networkPrivateDnsLoopLine(
    state: NetworkPrivateDnsState,
): String = when (state) {
    NetworkPrivateDnsState.ACTIVE ->
        " — NETWORK PRIVATE DNS"
    NetworkPrivateDnsState.UNKNOWN,
    NetworkPrivateDnsState.NOT_ACTIVE -> ""
}
