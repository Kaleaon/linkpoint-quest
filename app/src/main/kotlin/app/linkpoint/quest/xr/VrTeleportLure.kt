package app.linkpoint.quest.xr

import app.linkpoint.core.model.PendingOffer
import app.linkpoint.core.net.ImDialog
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Outgoing
import java.util.UUID

/**
 * M6 parity, step 47 — teleport lures: offer + answer
 * (docs/M6-TELEPORT-LURE.md).
 *
 * Pure Kotlin, no Android imports: a teleport lure — one
 * resident inviting us to teleport to where they are — is
 * the flat viewer's `PendingOffer.Lure`, and this file is
 * the shell-side shape around it. The wire already exists
 * in the vendored trunk (`Messages.startLure` /
 * `Messages.teleportLureRequest`, byte-identical to
 * linkpoint-base's — no SEAM entry is owed); this file is
 * only the log the session feed fills and the answer command
 * a reply composer hands the region connect.
 *
 * What a lure is: another resident's StartLure (Low 70)
 * arrives as an ImprovedInstantMessage with dialog
 * [ImDialog.LURE_USER] (22) — the simulator turns the
 * offerer's StartLure into that IM for us — and our answer
 * rides TeleportLureRequest (Low 71, flags 0) on the lure's
 * session id as the transaction id. The flat viewer's
 * `ViewerSession.offerTeleport` sends the StartLure with the
 * message "Join me"; step 79 lets the wearer type the
 * message first on the VR keyboard (docs/M6-TELEPORT-LURE.md)
 * — a blank draft sends "Join me" still, so the default
 * stands unless the wearer replaces it — and its
 * `acceptOffer` answers a
 * lure with TeleportLureRequest after starting a teleport
 * session; its `declineOffer` sends NOTHING for a lure —
 * declining is a local drop, not a message — and this shell
 * follows it exactly ([LureSend.toOutgoing] returns null
 * for a decline). Dialogs 23/24 ([ImDialog.ACCEPT_LURE] /
 * [ImDialog.DENY_LURE] — what the grid sends the *offerer*
 * when a lure they sent is answered) are ignored here, as
 * the flat viewer ignores them: the offerer already read
 * "OFFER SENT" on their own status line.
 *
 * It is not chat and never lands in any chat log: the
 * step-3 log ignores dialog 22, the group log ignores it,
 * the typing presence ignores it, the offer log ignores it,
 * the friend log ignores it (all harness-checked in their
 * steps), and this log ignores every other dialog. A lure
 * is keyed by its wire session id — the transaction id the
 * answer rides back on — never by the sender alone: two
 * lures from the same resident in different sessions are
 * two invitations, and the session is what the simulator
 * matches the answer to.
 *
 * The lure view + ACCEPT / DECLINE buttons land with this
 * step (docs/M6-TELEPORT-LURE.md) — the lure view is a
 * sub-view of the teleport view (the movement hub), reached
 * from its LURES button, badged with the unanswered count;
 * the offer rides the profile view's OFFER TELEPORT button
 * (M6 step 46's view — the profile is where the wearer
 * meets the resident). The flat status line names the latest
 * lure meanwhile (QuestVrActivity.lureLine). First run on a
 * Quest is still owed.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** At most this many teleport lures are kept; the oldest drops off. */
const val LURE_MAX_ENTRIES: Int = 20

/** The message a lure offer carries when the wearer sends one — the flat viewer's default. */
const val LURE_OFFER_MESSAGE: String = "Join me"

/**
 * The longest lure message the wire carries — the trunk's
 * `Messages.startLure` packs the message as `str1` with
 * `take(254)`, so a longer draft would lose its tail on the
 * wire; the keyboard trims to this cap as it is typed.
 */
const val LURE_MESSAGE_MAX_LENGTH: Int = 254

/**
 * The message an offered lure carries (M6, step 79): the
 * wearer's draft, or the flat viewer's "Join me" when the
 * draft is blank — a blank message is the default, never a
 * refusal, so a wearer who arms the offer and taps straight
 * through sends exactly what step 47 sent. Over-long drafts
 * truncate to the wire cap, so the message the wearer sees
 * is the message the grid gets.
 */
fun lureMessageToSend(draft: String): String =
    if (draft.isBlank()) LURE_OFFER_MESSAGE else draft.take(LURE_MESSAGE_MAX_LENGTH)

/** Whether a teleport lure is still waiting for an answer, and which answer it got. */
enum class LureAnswerState {
    PENDING, ACCEPTED, DECLINED
}

/**
 * One pending teleport lure: who invited us, what they
 * wrote, and whether it has been answered. Immutable value —
 * [VrLureLog] holds it in one volatile swap across the
 * region scope and the UI thread. The [sessionId] is the
 * lure's wire session id — the offer's identity, and the
 * transaction the answer rides.
 */
data class TeleportLureEntry(
    /** The lure's wire session id — the lure's identity, and the transaction the answer rides. */
    val sessionId: UUID,
    /** Who invited us: the resident's agent id. */
    val fromId: UUID,
    val fromName: String,
    /** The lure's message text as the grid sent it — blank when the grid sent none. */
    val text: String,
    val answer: LureAnswerState = LureAnswerState.PENDING,
) {
    /** "Pyn" — the sender, or the lure's text when the grid sent one, as the status line shows it. */
    fun describe(): String = if (text.isBlank()) fromName else "$fromName: $text"

    /** True once the lure has been accepted or declined. */
    val isAnswered: Boolean get() = answer != LureAnswerState.PENDING

    // The lure's message is private text addressed to the
    // wearer: it never rides a toString into a log or bug
    // report (M6 step 505).
    override fun toString(): String =
        "TeleportLureEntry(sessionId=$sessionId, " +
            "fromId=$fromId, fromName=$fromName, " +
            "text=<redacted>, answer=$answer)"
}

/**
 * The teleport-lure log: one entry per pending (or
 * answered) teleport lure, keyed by the wire session id,
 * plus which lure arrived last. Immutable value — every
 * append returns the new log, so the activity can hold it in
 * one @Volatile var across the region scope and the UI
 * thread.
 */
data class VrLureLog(
    val entries: Map<UUID, TeleportLureEntry> = emptyMap(),
    /** The session id of the most recently appended lure, or null when the log is empty. */
    val latestSessionId: UUID? = null,
) {
    // The entries never ride a toString
    // (M6 step 534): the log word nested
    // every lure whole, sender names
    // included, though the entry word
    // hides its text. Count, latest id
    // and unanswered stay.
    override fun toString(): String =
        "VrLureLog(entries=<redacted:${entries.size}>, " +
            "latestSessionId=$latestSessionId, " +
            "totalUnanswered=$totalUnanswered)"

    /** Lures still waiting for an answer. */
    val totalUnanswered: Int get() = entries.values.count { !it.isAnswered }

    /** The latest lure, or null when the log is empty. */
    val latestEntry: TeleportLureEntry? get() = latestSessionId?.let { entries[it] }

    /** One lure, by its session id, or null when no such lure was ever logged. */
    fun entry(sessionId: UUID): TeleportLureEntry? = entries[sessionId]

    /**
     * One incoming teleport lure, from the decoded
     * [Incoming.InstantMessage]. Returns this log unchanged
     * when the dialog is not a lure, when the lure is from
     * ourselves, and when the session was already answered
     * (the answer stands). Otherwise records the lure —
     * replacing an unanswered entry for the same session, so
     * a re-lure refreshes it — and that session becomes the
     * latest. A blank sender reads as [CHAT_FALLBACK_SENDER];
     * a re-lure carrying a real name upgrades a "Resident"
     * entry, a blank name never overwrites a real one. The
     * log caps at [LURE_MAX_ENTRIES] entries, oldest dropped.
     */
    fun appendIncoming(m: Incoming.InstantMessage, ownAgentId: UUID?): VrLureLog {
        if (m.dialog != ImDialog.LURE_USER) return this
        if (ownAgentId != null && m.fromAgentId == ownAgentId) return this
        val existing = entries[m.sessionId]
        if (existing != null && existing.isAnswered) return this
        val fromName = when {
            m.fromName.isNotBlank() -> m.fromName
            existing != null -> existing.fromName
            else -> CHAT_FALLBACK_SENDER
        }
        val entry = TeleportLureEntry(
            sessionId = m.sessionId,
            fromId = m.fromAgentId,
            fromName = fromName,
            text = m.message,
        )
        val kept = (entries + (m.sessionId to entry))
            .entries.toList().takeLast(LURE_MAX_ENTRIES).associate { it.key to it.value }
        return copy(entries = kept, latestSessionId = m.sessionId)
    }

    /**
     * One lure answered: PENDING → ACCEPTED or DECLINED.
     * Returns this log unchanged when the session is unknown
     * or already answered — an answer moves once, and a
     * second answer is a no-op in the model — the connect's
     * send is the only place an answer goes out, and the
     * activity marks the entry only after the send succeeds,
     * so a failed send never reads as answered.
     */
    fun markAnswered(sessionId: UUID, accepted: Boolean): VrLureLog {
        val entry = entries[sessionId] ?: return this
        if (entry.isAnswered) return this
        val answered = entry.copy(
            answer = if (accepted) LureAnswerState.ACCEPTED else LureAnswerState.DECLINED,
        )
        return copy(entries = entries + (sessionId to answered))
    }

    /**
     * Drops every entry from one resident (M6 step 53
     * — docs/M6-MUTE-RESIDENT.md): muting them drops
     * their queued lures at once, so a muted
     * resident's unanswered lures never sit in the
     * view. The latest re-points at the newest
     * remaining entry (or null when none remain) —
     * never at a dropped one. A resident with no
     * entries returns this log unchanged.
     */
    fun withoutResident(residentId: UUID): VrLureLog {
        val kept = entries.filterValues { it.fromId != residentId }
        if (kept.size == entries.size) return this
        return copy(entries = kept, latestSessionId = kept.keys.lastOrNull())
    }

    /** The log emptied (a disconnect clears it — a new region is a new conversation). */
    fun clear(): VrLureLog = EMPTY

    companion object {
        val EMPTY = VrLureLog()
    }
}

/**
 * The lures in list order: the lure that arrived last
 * first, then the rest newest-created first. The log holds no
 * per-lure timestamp, so "newest-created" is the map's
 * insertion order reversed — a lure is created by its first
 * arrival, so insertion order is first-arrival order. An empty
 * log lists nothing.
 */
fun VrLureLog.listedLures(): List<TeleportLureEntry> {
    val ordered = entries.values.toList()
    if (ordered.isEmpty()) return ordered
    val latest = latestSessionId?.let { entries[it] }
    val rest = ordered.filter { it.sessionId != latestSessionId }.asReversed()
    return if (latest != null) listOf(latest) + rest else rest
}

/**
 * One teleport-lure answer: the lure, and whether the
 * wearer accepts it. An accept is a reliable low-priority
 * TeleportLureRequest (Low 71, flags 0) on the lure's
 * session id as the transaction id — the flat viewer's
 * `acceptOffer` sends exactly that, after starting a
 * teleport session (the shell's teleport listeners —
 * TeleportStart / Progress / Failed / Local, plus the event
 * queue's TeleportFinish — carry the move from there). A
 * decline sends NOTHING: the flat viewer's `declineOffer`
 * sends no message for a lure, so [toOutgoing] returns
 * null for one — the decline is a local drop, and the
 * connect reports it as sent without touching the circuit.
 */
data class LureSend(
    val lure: TeleportLureEntry,
    val accept: Boolean,
) {
    /** The TeleportLureRequest for an accept (reliable), or null for a decline — no wire message. */
    fun toOutgoing(agentId: UUID, sessionId: UUID): Outgoing? {
        return if (accept) {
            Messages.teleportLureRequest(agentId, sessionId, lure.sessionId)
        } else {
            null
        }
    }
}

/** The trunk's view of this lure, for the flat viewer's shape: the same id, sender and text. */
fun TeleportLureEntry.toPendingOffer(): PendingOffer.Lure =
    PendingOffer.Lure(id = sessionId, fromName = fromName, text = text, fromAgentId = fromId)
