package app.linkpoint.quest.xr

import java.util.UUID

/**
 * The OpenSim stale-presence teleport retry (M6 step 149 —
 * docs/M6-TELEPORT-RETRY.md).
 *
 * Pure Kotlin, no Android imports: OpenSim can accept a teleport
 * (TeleportFinish) and then drop our connection into a region
 * that still holds a stale presence of ours — its arrival
 * authorisation is spent, so reconnecting cannot help, but
 * asking for the teleport again works at once. The base
 * (linkpoint-base `ViewerSession`, head `f251ca87`) keeps
 * exactly this: the last teleport request it sent
 * (`lastTeleportRequest`) with one retry left
 * (`teleportRetriesLeft`), and on a failed TeleportFinish
 * re-enter it re-sends the stored request once.
 *
 * What this file owns is the state + the rules; [RegionConnect]
 * owns the wire. A send stores the request (all four send
 * sites — teleport to coordinates / home / a landmark / an
 * accepted lure — go through the base's `sendTeleportRequest`
 * the same way); a same-region landing (TeleportLocal) or a
 * successful cross-region arrival clears it; a disconnect
 * clears it; a new send overwrites it. A retry is available
 * exactly while a request stands with a retry left.
 *
 * The shell-shaped difference from the base, stated plainly:
 * the base restores the previous circuit on a failed enter and
 * re-sends on it — this shell's `connect()` leaves no circuit
 * behind, so the retry re-enters the previous region first (a
 * fresh handshake on the old sim, which still holds our
 * presence — the UDP close never told it we left) and re-sends
 * the stored request there. Same observable behaviour — one
 * automatic re-send — different mechanism; the retry's fresh
 * TeleportFinish arrives on the old region's new event queue.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * How long a TeleportFinish re-enter waits for the destination
 * simulator when a retry stands (the base's
 * `TELEPORT_ARRIVAL_TIMEOUT_MS`): with a retry available, do
 * not wait the full handshake budget on a connection that is
 * not going to work — fail fast, then ask again.
 */
const val TELEPORT_ARRIVAL_TIMEOUT_MS: Long = 12_000L

/** How long the retry waits after a failed arrival before asking again (the base's 1 s delay). */
const val TELEPORT_RETRY_DELAY_MS: Long = 1_000L

/**
 * How long after a retry a TeleportFailed still counts as the
 * abandoned attempt's (the base's `STALE_FAILURE_WINDOW_MS`):
 * OpenSim reports the abandoned first attempt as failed before
 * it starts the one we re-requested (it handles the new request
 * only once the old transfer has timed out).
 */
const val STALE_FAILURE_WINDOW_MS: Long = 45_000L

/** How many automatic re-sends one teleport request gets (the base's rule: one). */
const val TELEPORT_RETRY_COUNT: Int = 1

/**
 * One teleport request, as its send-site parameters — enough to
 * rebuild the exact message the connect sent (the builders are
 * deterministic given the agent + session ids, so a rebuild is
 * the same bytes the base re-sends when it keeps the built
 * `Outgoing`). A lure accept stores only its session id: the
 * TeleportLureRequest carries nothing else (a decline sends
 * nothing, so nothing is ever stored for one).
 */
sealed interface TeleportRetryRequest {
    /** Teleport to coordinates in a region (TeleportLocationRequest). */
    data class Location(val regionHandle: Long, val x: Float, val y: Float, val z: Float) : TeleportRetryRequest {
        // The stored destination never
        // rides a toString (M6 step 526);
        // the retry state inherits this.
        override fun toString(): String =
            "Location(regionHandle=<redacted>, " +
                "x=<redacted>, y=<redacted>, " +
                "z=<redacted>)"
    }

    /** Teleport home (TeleportLandmarkRequest with the null landmark). */
    data object Home : TeleportRetryRequest

    /** Teleport to a landmark (TeleportLandmarkRequest carrying the item id). */
    data class Landmark(val itemId: UUID) : TeleportRetryRequest

    /** Accept a teleport lure (TeleportLureRequest on the lure's session id). */
    data class Lure(val lureSessionId: UUID) : TeleportRetryRequest
}

/**
 * The retry state: the last teleport request sent, how many
 * re-sends it still has, and the stale-failure window the
 * retry opened. Immutable — every transition returns a new
 * state, so the connect swaps one volatile var and the
 * harness reads the whole rule without a circuit.
 */
data class TeleportRetryState(
    /** The last teleport request sent, or null when none stands (fresh login, a landing, a disconnect). */
    val lastRequest: TeleportRetryRequest? = null,
    /** Re-sends left for [lastRequest] (1 after a send, 0 once spent — never negative). */
    val retriesLeft: Int = 0,
    /**
     * When the retry was spent, in epoch milliseconds
     * ([STALE_FAILURE_WINDOW_MS] before a send, so no
     * failure can read as stale before any retry).
     */
    val retriedAtMs: Long = -STALE_FAILURE_WINDOW_MS,
    /**
     * True from the retry's re-send until the simulator
     * announces the new attempt with a TeleportStart — a
     * TeleportFailed inside the window is the abandoned
     * attempt's, not the new one's.
     */
    val awaitingRetryStart: Boolean = false,
) {
    // The stored request never rides a
    // toString (M6 step 534): the state
    // word nested it whole, landmark /
    // lure ids included, though the
    // location word hides its spot.
    // Presence, retries and window stay.
    override fun toString(): String =
        "TeleportRetryState(" +
            "lastRequest=<redacted:${lastRequest != null}>, " +
            "retriesLeft=$retriesLeft, " +
            "retriedAtMs=$retriedAtMs, " +
            "awaitingRetryStart=$awaitingRetryStart)"

    companion object {
        /** No request stands, no retry left, no window open. */
        val EMPTY = TeleportRetryState()
    }

    /** A retry is available exactly while a request stands with a re-send left. */
    val retryAvailable: Boolean get() = lastRequest != null && retriesLeft > 0

    /**
     * The request a send stores (the base's `sendTeleportRequest`):
     * the request stands with a fresh retry, and any stale-failure
     * window from an earlier retry closes — a new request is a new
     * attempt, never the old one's continuation.
     */
    fun withSent(request: TeleportRetryRequest): TeleportRetryState =
        copy(lastRequest = request, retriesLeft = TELEPORT_RETRY_COUNT, awaitingRetryStart = false)

    /**
     * The retry spent (the base's TeleportFinish-failure arm): one
     * re-send fewer, the stale-failure window opening now. The
     * request stands — its fresh TeleportFinish is still to
     * come — so a second failure finds nothing left and reports
     * instead of retrying again.
     */
    fun withRetried(nowMs: Long): TeleportRetryState =
        copy(retriesLeft = (retriesLeft - 1).coerceAtLeast(0), retriedAtMs = nowMs, awaitingRetryStart = true)

    /** The request completed (a TeleportLocal or a successful arrival) or abandoned (a disconnect): nothing stands. */
    fun withCleared(): TeleportRetryState = EMPTY

    /** The simulator announced the new attempt (a TeleportStart after the retry): a later failure is the new attempt's. */
    fun withRetryStartSeen(): TeleportRetryState = copy(awaitingRetryStart = false)

    /**
     * Whether a TeleportFailed arriving now is the abandoned
     * attempt's (the base's stale-failure rule): the retry is
     * awaiting its start and the failure lands inside the
     * window the retry opened. Outside the window — or with no
     * retry awaiting — a failure is the live attempt's.
     */
    fun isStaleFailure(nowMs: Long): Boolean =
        awaitingRetryStart && nowMs - retriedAtMs < STALE_FAILURE_WINDOW_MS

    /**
     * How long a TeleportFinish re-enter waits for the
     * destination (the base's rule): the shortened arrival
     * budget while a retry stands, the full handshake budget
     * otherwise — a re-enter with nothing to fall back on
     * waits the whole budget, like any other connect.
     */
    fun arrivalTimeoutMs(handshakeTimeoutMs: Long): Long =
        if (retryAvailable) minOf(handshakeTimeoutMs, TELEPORT_ARRIVAL_TIMEOUT_MS) else handshakeTimeoutMs
}
