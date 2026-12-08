package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 78 — send typing notices from VR
 * (docs/M6-TYPING-SEND.md).
 *
 * Pure Kotlin, no Android imports: the outbound half of
 * the typing presence step 7 built the inbound half of
 * (docs/M6-CHAT.md, step 7) — the wearer's own typing,
 * announced to the peer while the VR keyboard is open on
 * an IM or group composer, so the peer's viewer shows
 * them typing the way ours shows the peer typing. The
 * wire is the base's `ViewerSession.sendTyping` /
 * `sendSessionTyping` (F247.1): an ImprovedInstantMessage
 * with dialog 41 (StartTyping) / 42 (StopTyping) and the
 * literal text "typing" — the official viewer's
 * `LLIMModel::sendTypingState` packs exactly that string
 * for both dialogs; the dialog byte is the whole signal
 * and the text is a fixed token, never shown. Fire-and-
 * forget — the grid drops typing for offline recipients
 * rather than storing it (OpenSim's offline filter), so
 * there is nothing to confirm.
 *
 * Step 7's doc said typing in group sessions does not
 * exist ("the grid's typing notices are 1:1") — that was
 * wrong for the send side: the base carries
 * `sendSessionTyping` beside `sendTyping`, addressing the
 * session the way its other traffic is addressed, so a
 * group session gets the same start / stop. The
 * correction lives in docs/M6-TYPING-SEND.md, and this
 * model covers both targets. The receive side still
 * treats a group-session typing notice as a 1:1 typing
 * presence keyed by the sender — the grid routes a
 * session typing notice to the session's members, and
 * each member's viewer shows the sender typing.
 *
 * The model only tracks one outbound typing episode:
 * which conversation it is in, whether a start is
 * currently out, and when the last start went out (step
 * 92 — docs/M6-TYPING-RESEND.md — so the frame loop can
 * refresh it before the peer's 15-second expiry clears
 * it). The send lives on the region connect
 * (`RegionConnect.sendTyping` / `sendSessionTyping`), and
 * the activity adopts the new value only when the start
 * went out — a start that never reached the grid is not
 * an episode, so a later stop would be a stop for a
 * start the peer never saw. An end is adopted regardless:
 * the episode is over locally the moment the keyboard
 * closes, whether the grid heard the stop or not, and
 * the peer's 15-second expiry (the receive model's
 * [TYPING_TIMEOUT_MS]) bounds a stale presence.
 *
 * Honesty rules, all harness-checked:
 * - One start per episode, refreshed while it lives
 *   (step 92 — docs/M6-TYPING-RESEND.md): beginning while
 *   already started on the same target sends nothing — the
 *   peer already sees us typing — and the frame loop's
 *   re-send (a second dialog-41 start to the same target,
 *   byte-identical to the first) refreshes the peer's
 *   15-second expiry instead, so a long episode never goes
 *   stale on their screen. The re-send is the tick's job,
 *   never `begin`'s: a re-begin on the same target keeps
 *   the original start time.
 * - A beginning on a different target while one is
 *   started restarts: the old target gets its stop first,
 *   then the new target gets its start — a peer never
 *   keeps a presence for a conversation we left.
 * - Ending while nothing is started sends nothing.
 * - Beginning with no target (no peer open, no session
 *   open) sends nothing — there is nobody to announce to.
 * - Arming, pending and confirming are one immutable
 *   value: the loop thread holds it in one var, so one
 *   write swaps the whole episode — no torn reads.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The literal text every typing notice carries — the base's fixed token, never shown. */
const val TYPING_NOTICE_TEXT: String = "typing"

/**
 * How long a typing start stays fresh on the peer's
 * screen before the re-send refreshes it (step 92):
 * inside the peer's 15-second expiry
 * ([TYPING_TIMEOUT_MS]) with 5 s of margin, so a long
 * episode never goes stale between re-sends. The
 * re-send is the same dialog-41 start the peer already
 * saw, so it only refreshes their timer.
 */
const val TYPING_RESEND_INTERVAL_MS: Long = 10_000L

/** One conversation our typing can be announced in. */
sealed interface TypingTarget {
    /** A 1:1 conversation with [peerId]. */
    data class OneToOne(val peerId: UUID) : TypingTarget

    /** A group session — the session id and the group id carried separately, the send's own rule. */
    data class Group(val sessionId: UUID, val groupId: UUID) : TypingTarget
}

/** What the activity must send for one model transition — or nothing. */
sealed interface TypingSendAction {
    /** Nothing to send — already in the wanted state. */
    object None : TypingSendAction

    /** Send a start (dialog 41) to [target]. */
    data class Start(val target: TypingTarget) : TypingSendAction

    /** Send a stop (dialog 42) to [target]. */
    data class Stop(val target: TypingTarget) : TypingSendAction

    /** Send a stop to [stopTarget], then a start to [startTarget]. */
    data class Restart(val stopTarget: TypingTarget, val startTarget: TypingTarget) : TypingSendAction
}

/**
 * The outbound typing episode: which conversation — if
 * any — a start is currently out for, and when the last
 * start went out (step 92 — docs/M6-TYPING-RESEND.md).
 * An immutable value; [EMPTY] is nothing started, the
 * fresh-login state. [lastStartSentAtMs] is 0 while
 * nothing is started; the frame loop's re-send refreshes
 * it only when the re-sent start went out, so a failed
 * re-send stays due and the next tick retries it.
 */
data class VrTypingSend(
    val target: TypingTarget? = null,
    val started: Boolean = false,
    val lastStartSentAtMs: Long = 0L,
) {
    companion object {
        val EMPTY: VrTypingSend = VrTypingSend()
    }

    /**
     * Begin typing in [target] at [nowMs]: nothing started
     * sends a start; already started on the same target
     * sends nothing and keeps the original start time —
     * the re-send is the frame loop's job, never this
     * one's; already started on another target restarts
     * (stop the old, start the new) and records the new
     * start's time. A null target sends nothing — there
     * is nobody to announce to.
     */
    fun begin(target: TypingTarget?, nowMs: Long): Pair<VrTypingSend, TypingSendAction> {
        if (target == null) return this to TypingSendAction.None
        return when {
            !started -> VrTypingSend(target, true, nowMs) to TypingSendAction.Start(target)
            this.target == target -> this to TypingSendAction.None
            else -> VrTypingSend(target, true, nowMs) to TypingSendAction.Restart(this.target!!, target)
        }
    }

    /**
     * End typing: a start out sends a stop to its target;
     * nothing started sends nothing.
     */
    fun end(): Pair<VrTypingSend, TypingSendAction> {
        if (!started) return this to TypingSendAction.None
        return EMPTY to TypingSendAction.Stop(target!!)
    }

    /**
     * Whether the live episode's start is due a refresh
     * at [nowMs]: started, with a start recorded, and
     * the interval since it went out elapsed. Nothing
     * started, or a start never recorded, is never due.
     */
    fun resendDue(nowMs: Long): Boolean =
        started && target != null && lastStartSentAtMs > 0L &&
            nowMs - lastStartSentAtMs >= TYPING_RESEND_INTERVAL_MS

    /**
     * Record that a re-sent start went out at [nowMs]:
     * the same target, still started, only the clock
     * refreshed. A no-op on an empty episode.
     */
    fun withResent(nowMs: Long): VrTypingSend =
        if (!started) this else copy(lastStartSentAtMs = nowMs)
}
