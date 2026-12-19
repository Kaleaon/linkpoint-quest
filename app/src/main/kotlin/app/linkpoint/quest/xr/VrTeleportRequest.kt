package app.linkpoint.quest.xr

import app.linkpoint.core.net.ImDialog
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Outgoing
import java.util.UUID

/**
 * M6 parity, step 123 — teleport requests: ask to be
 * teleported + answer one (docs/M6-TELEPORT-REQUEST.md).
 *
 * Pure Kotlin, no Android imports: a teleport request is
 * the other half of the lure (docs/M6-TELEPORT-LURE.md).
 * The flat viewer offers a teleport from a resident's
 * profile — the RadarTeleportDialog's OFFER — and it also
 * *asks* to be teleported to a resident: the profile's
 * "Request teleport" opens the TeleportRequestPrompt, and
 * the text the wearer types rides an ImprovedInstantMessage
 * with dialog [ImDialog.REQUEST_LURE] (26) to the resident.
 * The official viewer's `LLAvatarActions
 * ::teleport_request_callback` (`indra/newview
 * /llavataractions.cpp`) sends it reliable, with FromGroup
 * false, Offline IM_ONLINE (0), ID the null UUID,
 * Timestamp NO_TIMESTAMP, ParentEstateID 0, RegionID null,
 * Position the agent's position, and an empty binary bucket
 * — and the flat viewer's `teleport_request_callback`
 * (`indra/newview/llviewermessage.cpp`) answers it with a
 * notification whose YES offers a lure back ("Join me in
 * <region>!") and whose NO sends nothing; a muted
 * requester is dropped before the notification is shown.
 * The vendored builder (`Messages.instantMessage`) already
 * carries the same shape — FromGroup false, Offline 0,
 * empty bucket, EstateBlock 0 — with Position zeros, the
 * same deviation the base carries on every IM send (proven
 * accepted by the grid), so this file is only the log the
 * session feed fills and the send command a reply composer
 * hands the region connect.
 *
 * It is not chat and never lands in any chat log: the
 * step-3 log ignores dialog 26, the group log ignores it,
 * the typing presence ignores it, the offer log ignores it,
 * the friend log ignores it, the lure log ignores it (all
 * harness-checked in their steps), and this log ignores
 * every other dialog. A request is keyed by its sender —
 * never by a session id: the official viewer sends the
 * request with ID the null UUID, so the wire session id
 * carries no identity at all, and a second request from
 * the same resident refreshes the first. A request's YES
 * rides the existing offer path — `offerTeleport` with the
 * flat viewer's "Join me" default (docs/M6-RADAR-OFFER.md)
 * — and its NO sends NOTHING, the official viewer's rule.
 *
 * The request view + YES / NO buttons land with this step
 * (docs/M6-TELEPORT-REQUEST.md) — the request view is a
 * sub-view of the teleport view (the movement hub), reached
 * from its REQUESTS button, badged with the unanswered
 * count; the ask rides the radar row's REQUEST button (the
 * step-112 offer's sibling) and the profile's composer row
 * is already full, so the ask stays radar-only. The flat
 * status line names the latest request meanwhile
 * (QuestVrActivity.requestLine). First run on a Quest is
 * still owed.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** At most this many teleport requests are kept; the oldest drops off. */
const val TELEPORT_REQUEST_MAX_ENTRIES: Int = 20

/**
 * The longest request message the wire carries — the
 * request rides `Messages.instantMessage`, which packs
 * the text as `str2` with `take(254)` on the lure's side
 * (`LURE_MESSAGE_MAX_LENGTH`), so a longer draft would
 * lose its tail on the wire; the keyboard trims to this
 * cap as it is typed.
 */
const val REQUEST_MESSAGE_MAX_LENGTH: Int = 254

/**
 * The message a teleport request carries (M6, step 123):
 * the wearer's draft, truncated to the wire cap — and
 * blank stays blank. The official viewer sends the
 * TeleportRequestPrompt's text as-is, with no default to
 * fall back to, so there is no flat default to borrow here
 * (unlike the lure's "Join me"): a wearer who arms the
 * request and taps straight through sends an empty
 * message, exactly what the prompt sends.
 */
fun requestMessageToSend(draft: String): String = draft.take(REQUEST_MESSAGE_MAX_LENGTH)

/** Whether a teleport request is still waiting for an answer, and which answer it got. */
enum class TeleportRequestAnswerState {
    PENDING, OFFERED, DECLINED
}

/**
 * One pending teleport request: who asks to come here,
 * what they wrote, and whether it has been answered.
 * Immutable value — [VrTeleportRequestLog] holds it in one
 * volatile swap across the region scope and the UI thread.
 * The [fromId] is the request's identity — the request's
 * wire session id is the null UUID, so the sender is the
 * only identity the wire carries.
 */
data class TeleportRequestEntry(
    /** Who asks: the resident's agent id. */
    val fromId: UUID,
    val fromName: String,
    /** The request's message text as the grid sent it — blank when the grid sent none. */
    val text: String,
    val answer: TeleportRequestAnswerState = TeleportRequestAnswerState.PENDING,
) {
    /** "Pyn" — the sender, or the request's text when the grid sent one, as the status line shows it. */
    fun describe(): String = if (text.isBlank()) fromName else "$fromName: $text"

    /** True once the request has been answered yes or no. */
    val isAnswered: Boolean get() = answer != TeleportRequestAnswerState.PENDING

    // The request's message is private text addressed to
    // the wearer: it never rides a toString into a log or
    // bug report (M6 step 505).
    override fun toString(): String =
        "TeleportRequestEntry(fromId=$fromId, " +
            "fromName=$fromName, text=<redacted>, " +
            "answer=$answer)"
}

/**
 * The teleport-request log: one entry per pending (or
 * answered) teleport request, keyed by the sender, plus
 * who asked last. Immutable value — every append returns
 * the new log, so the activity can hold it in one
 * @Volatile var across the region scope and the UI thread.
 */
data class VrTeleportRequestLog(
    val entries: Map<UUID, TeleportRequestEntry> = emptyMap(),
    /** The agent id of the most recently appended request, or null when the log is empty. */
    val latestFromId: UUID? = null,
) {
    // The entries never ride a toString
    // (M6 step 534): the log word nested
    // every request whole, sender names
    // included, though the entry word
    // hides its text. Count, latest id
    // and unanswered stay.
    override fun toString(): String =
        "VrTeleportRequestLog(" +
            "entries=<redacted:${entries.size}>, " +
            "latestFromId=$latestFromId, " +
            "totalUnanswered=$totalUnanswered)"

    /** Requests still waiting for an answer. */
    val totalUnanswered: Int get() = entries.values.count { !it.isAnswered }

    /** The latest request, or null when the log is empty. */
    val latestEntry: TeleportRequestEntry? get() = latestFromId?.let { entries[it] }

    /** One request, by its sender, or null when no such request was ever logged. */
    fun entry(fromId: UUID): TeleportRequestEntry? = entries[fromId]

    /**
     * One incoming teleport request, from the decoded
     * [Incoming.InstantMessage]. Returns this log unchanged
     * when the dialog is not a request, when the request is
     * from ourselves, and when the sender's request was
     * already answered (the answer stands). Otherwise
     * records the request — replacing an unanswered entry
     * from the same sender, so a re-request refreshes it —
     * and that sender becomes the latest. A blank sender
     * reads as [CHAT_FALLBACK_SENDER]; a re-request
     * carrying a real name upgrades a "Resident" entry, a
     * blank name never overwrites a real one. The log caps
     * at [TELEPORT_REQUEST_MAX_ENTRIES] entries, oldest
     * dropped.
     */
    fun appendIncoming(m: Incoming.InstantMessage, ownAgentId: UUID?): VrTeleportRequestLog {
        if (m.dialog != ImDialog.REQUEST_LURE) return this
        if (ownAgentId != null && m.fromAgentId == ownAgentId) return this
        val existing = entries[m.fromAgentId]
        if (existing != null && existing.isAnswered) return this
        val fromName = when {
            m.fromName.isNotBlank() -> m.fromName
            existing != null -> existing.fromName
            else -> CHAT_FALLBACK_SENDER
        }
        val entry = TeleportRequestEntry(
            fromId = m.fromAgentId,
            fromName = fromName,
            text = m.message,
        )
        val kept = (entries + (m.fromAgentId to entry))
            .entries.toList().takeLast(TELEPORT_REQUEST_MAX_ENTRIES).associate { it.key to it.value }
        return copy(entries = kept, latestFromId = m.fromAgentId)
    }

    /**
     * One request answered: PENDING → OFFERED or DECLINED.
     * Returns this log unchanged when the sender is unknown
     * or already answered — an answer moves once, and a
     * second answer is a no-op in the model — the connect's
     * send is the only place an answer goes out, and the
     * activity marks the entry only after the send succeeds,
     * so a failed send never reads as answered.
     */
    fun markAnswered(fromId: UUID, offered: Boolean): VrTeleportRequestLog {
        val entry = entries[fromId] ?: return this
        if (entry.isAnswered) return this
        val answered = entry.copy(
            answer = if (offered) TeleportRequestAnswerState.OFFERED else TeleportRequestAnswerState.DECLINED,
        )
        return copy(entries = entries + (fromId to answered))
    }

    /**
     * Drops every entry from one resident (M6 step 53
     * — docs/M6-MUTE-RESIDENT.md): muting them drops
     * their queued requests at once, so a muted
     * resident's unanswered requests never sit in the
     * view. The latest re-points at the newest
     * remaining entry (or null when none remain) —
     * never at a dropped one. A resident with no
     * entries returns this log unchanged.
     */
    fun withoutResident(residentId: UUID): VrTeleportRequestLog {
        val kept = entries.filterValues { it.fromId != residentId }
        if (kept.size == entries.size) return this
        return copy(entries = kept, latestFromId = kept.keys.lastOrNull())
    }

    /** The log emptied (a disconnect clears it — a new region is a new conversation). */
    fun clear(): VrTeleportRequestLog = EMPTY

    companion object {
        val EMPTY = VrTeleportRequestLog()
    }
}

/**
 * The requests in list order: the request that arrived
 * last first, then the rest newest-created first. The log
 * holds no per-request timestamp, so "newest-created" is
 * the map's insertion order reversed — a request is created
 * by its first arrival, so insertion order is first-arrival
 * order. An empty log lists nothing.
 */
fun VrTeleportRequestLog.listedRequests(): List<TeleportRequestEntry> {
    val ordered = entries.values.toList()
    if (ordered.isEmpty()) return ordered
    val latest = latestFromId?.let { entries[it] }
    val rest = ordered.filter { it.fromId != latestFromId }.asReversed()
    return if (latest != null) listOf(latest) + rest else rest
}

/**
 * One teleport request to send: the resident to ask, and
 * the message to carry. The request rides a reliable
 * ImprovedInstantMessage with dialog [ImDialog.REQUEST_LURE]
 * (26) and the null UUID as its session id — the official
 * viewer's `teleport_request_callback` sends exactly that
 * (ID the null UUID, Offline IM_ONLINE, FromGroup false,
 * an empty binary bucket). The message is the wearer's
 * draft as-is — blank stays blank, the prompt's rule — so
 * [requestMessageToSend] is the only shaping the send
 * does.
 */
data class TeleportRequestSend(
    val toId: UUID,
    val message: String,
) {
    /** The dialog-26 ImprovedInstantMessage for this request (reliable). */
    fun toOutgoing(agentId: UUID, sessionId: UUID, fromName: String): Outgoing {
        return Messages.instantMessage(
            agentId, sessionId, fromName, toId, message,
            dialog = ImDialog.REQUEST_LURE,
            sessionIdForIm = UUID(0, 0),
        )
    }

    // The unsent request message never rides a toString
    // (M6 step 505).
    override fun toString(): String =
        "TeleportRequestSend(toId=$toId, " +
            "message=<redacted>)"
}
