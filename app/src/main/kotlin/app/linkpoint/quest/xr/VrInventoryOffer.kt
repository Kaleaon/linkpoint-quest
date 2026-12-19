package app.linkpoint.quest.xr

import app.linkpoint.core.model.PendingOffer
import app.linkpoint.core.net.ImDialog
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Outgoing
import java.util.UUID

/**
 * M6 parity, step 8 — inventory offers: receive + log + accept /
 * decline (docs/M6-CHAT.md).
 *
 * Pure Kotlin, no Android imports: the pending inventory offers
 * the session feed fills from `Incoming.InstantMessage` dialogs
 * [ImDialog.INVENTORY_OFFERED] (4, from another resident) and
 * [ImDialog.TASK_INVENTORY_OFFERED] (9, from a scripted
 * in-world object), and the answer command a reply composer
 * will hand the region connect. The wire already exists in
 * the vendored trunk (`Messages.parse` decodes
 * ImprovedInstantMessage with any dialog,
 * `Messages.parseInventoryOfferBucket` reads the offer's
 * binary bucket — `[S8 assetType][UUID itemId?]` — and
 * `Messages.instantMessage` builds the answer); this file is
 * only the shell-side shape around it. The trunk's
 * [PendingOffer.InventoryOffer] is the same offer seen from
 * the flat viewer's side (this log's entries carry the same
 * fields, plus the answer state and the raw bucket the answer
 * echoes back).
 *
 * What an offer is: something another resident — or an object
 * — wants to give us, which needs an explicit answer. It is
 * not chat and never lands in any chat log: the step-3 log
 * ignores dialogs 4/9, the group log ignores them, the typing
 * presence ignores them (all harness-checked in their steps),
 * and this log ignores every other dialog. An offer is keyed
 * by its wire session id — the same session the answer rides
 * back on — never by the item id alone: two offers of
 * different items in one session are one offer, and the
 * session is what the simulator matches the answer to.
 *
 * Honesty rules, all harness-checked:
 * - Only dialogs 4 / 9 count. A 1:1 message, a group line, a
 *   typing notice, a friendship offer — none of them is an
 *   inventory offer, and none of them moves this log.
 * - An offer from ourselves is ignored: we do not answer our
 *   own offers, and one arriving back (a relay echo) is not a
 *   pending gift.
 * - A blank sender reads as "Resident" — the same fallback
 *   the chat log and the nameplates use (docs/M6-CHAT.md,
 *   docs/M5-SOCIAL.md) — never a UUID fragment, never a name
 *   the grid did not give us. A re-offer carrying a real name
 *   upgrades a "Resident" entry; a blank name never
 *   overwrites a real one.
 * - The item's name is the message text the grid sent; when
 *   it is blank the entry still stands — the offer is real,
 *   the name is only missing — and the display falls back to
 *   the asset-type label ("Texture", "Object", "Item", ...),
 *   never an invented name.
 * - A re-offer of an unanswered session replaces the entry
 *   (same offer, possibly updated text); a re-offer of an
 *   answered session is ignored — the answer stands, and
 *   answering twice would give the item twice.
 * - The answer echoes the offer's own binary bucket back,
 *   byte for byte — the simulator matches the answer to the
 *   offer by session id + bucket, so the shell never
 *   re-encodes what the grid sent (a bucketless offer is
 *   answered bucketless, not with a fabricated type byte).
 * - An entry's answer moves once: PENDING → ACCEPTED or
 *   DECLINED, and a second answer is a no-op in the model —
 *   the connect's send is the only place an answer goes out,
 *   and the activity marks the entry only after the send
 *   succeeds, so a failed send never reads as answered.
 *
 * The offer view + ACCEPT / DECLINE buttons landed as step 9
 * (docs/M6-CHAT.md, `VrOfferPanel.kt`) — the wearer answers
 * in VR now, and the unanswered count clears offer by offer
 * as the answers land. The flat status line names the latest
 * offer meanwhile (QuestVrActivity.offerLine). Friendship
 * offers (38) are their own model — step 10
 * (docs/M6-CHAT.md, `VrFriendshipOffer.kt`) — the wearer
 * answers in VR from the friend view in step 11.
 * First run on a Quest is still owed.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** At most this many offers are kept; the oldest drops off. */
const val OFFER_MAX_ENTRIES: Int = 20

/** Whether an offer is still waiting for an answer, and which answer it got. */
enum class OfferAnswerState {
    PENDING, ACCEPTED, DECLINED
}

/**
 * One pending inventory offer: who offered it, what they
 * called it, what kind of item it is, and whether it has
 * been answered. Immutable value — [VrOfferLog] holds it in
 * one volatile swap across the region scope and the UI
 * thread. The [bucket] is the offer's binary bucket exactly
 * as the grid sent it; the answer echoes it back verbatim.
 */
data class InventoryOfferEntry(
    /** The offer's wire session id — the offer's identity, and the session the answer rides. */
    val sessionId: UUID,
    /** Who offered it: the resident's agent id, or the object's id for a task offer. */
    val fromId: UUID,
    val fromName: String,
    /** The item's name as the grid sent it — blank when the grid sent none. */
    val text: String,
    /** The asset type from the bucket (-1 when the bucket carried none). */
    val assetType: Int,
    /** The item id from the bucket, or null when the bucket carried none. */
    val objectId: UUID?,
    /** True when the offer came from a scripted object (dialog 9), false from a resident (dialog 4). */
    val isTaskOffer: Boolean,
    /** The offer's binary bucket, exactly as received — echoed back by the answer. */
    val bucket: ByteArray,
    val answer: OfferAnswerState = OfferAnswerState.PENDING,
    /**
     * When the offer arrived, epoch millis (M6, step 174 —
     * docs/M6-OFFER-EXPORT.md): stamped by [VrOfferLog.
     * appendIncoming] at append time, 0 only for an entry
     * restored from a store written before this step, so the
     * export can date the line — never a stamped time it did
     * not observe. A re-offer refreshes it: the re-offer is a
     * new arrival.
     */
    val atEpochMs: Long = 0L,
) {
    /** "Texture", "Object", "Item", ... — the trunk's label for [assetType]. */
    val assetTypeLabel: String get() = PendingOffer.assetTypeLabelFor(assetType)

    /** The item's name, or the asset-type label when the grid sent no name. */
    fun displayText(): String = text.ifBlank { assetTypeLabel }

    /** "Pyn: a gift" — the sender plus the item, as the status line shows it. */
    fun describe(): String = "$fromName: ${displayText()}"

    /** True once the offer has been accepted or declined. */
    val isAnswered: Boolean get() = answer != OfferAnswerState.PENDING

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is InventoryOfferEntry) return false
        return sessionId == other.sessionId && fromId == other.fromId &&
            fromName == other.fromName && text == other.text &&
            assetType == other.assetType && objectId == other.objectId &&
            isTaskOffer == other.isTaskOffer && bucket.contentEquals(other.bucket) &&
            answer == other.answer && atEpochMs == other.atEpochMs
    }

    // The offer's text is private text addressed to the
    // wearer and the bucket is the wire payload echoed by
    // the answer: neither rides a toString into a log or
    // bug report (M6 step 506).
    override fun toString(): String =
        "InventoryOfferEntry(sessionId=$sessionId, " +
            "fromId=$fromId, fromName=<redacted>, " +
            "text=<redacted>, assetType=$assetType, " +
            "objectId=$objectId, " +
            "isTaskOffer=$isTaskOffer, " +
            "bucket=<redacted:${bucket.size}>, " +
            "answer=$answer, atEpochMs=$atEpochMs)"

    override fun hashCode(): Int {
        var result = sessionId.hashCode()
        result = 31 * result + fromId.hashCode()
        result = 31 * result + fromName.hashCode()
        result = 31 * result + text.hashCode()
        result = 31 * result + assetType
        result = 31 * result + (objectId?.hashCode() ?: 0)
        result = 31 * result + isTaskOffer.hashCode()
        result = 31 * result + bucket.contentHashCode()
        result = 31 * result + answer.hashCode()
        result = 31 * result + atEpochMs.hashCode()
        return result
    }
}

/**
 * The offer log: one entry per pending (or answered)
 * inventory offer, keyed by the wire session id, plus which
 * offer arrived last. Immutable value — every append returns
 * the new log, so the activity can hold it in one @Volatile
 * var across the region scope and the UI thread.
 */
data class VrOfferLog(
    val entries: Map<UUID, InventoryOfferEntry> = emptyMap(),
    /** The session id of the most recently appended offer, or null when the log is empty. */
    val latestSessionId: UUID? = null,
) {
    // M6 step 521: names / messages / status never
    // ride a toString into a log or bug report.
    override fun toString(): String =
        "VrOfferLog(entries=<redacted:${entries.size}>, " +
            "latestSessionId=$latestSessionId, " +
            "totalUnanswered=$totalUnanswered)"

    /** Offers still waiting for an answer. */
    val totalUnanswered: Int get() = entries.values.count { !it.isAnswered }

    /** The latest offer, or null when the log is empty. */
    val latestEntry: InventoryOfferEntry? get() = latestSessionId?.let { entries[it] }

    /** One offer, by its session id, or null when no such offer was ever logged. */
    fun entry(sessionId: UUID): InventoryOfferEntry? = entries[sessionId]

    /**
     * One incoming inventory offer, from the decoded
     * [Incoming.InstantMessage]. Returns this log unchanged
     * when the dialog is not an inventory offer, when the
     * offer is from ourselves, and when the session was
     * already answered (the answer stands). Otherwise records
     * the offer — replacing an unanswered entry for the same
     * session, so a re-offer refreshes it — and that session
     * becomes the latest. A blank sender reads as
     * [CHAT_FALLBACK_SENDER]; a re-offer carrying a real name
     * upgrades a "Resident" entry, a blank name never
     * overwrites a real one. The log caps at
     * [OFFER_MAX_ENTRIES] entries, oldest dropped. The
     * arrival time rides the entry ([InventoryOfferEntry.
     * atEpochMs], M6 step 174) — [nowMs] defaults to the
     * clock and exists so the harness can pin it, the
     * ChatLine / GroupLine idiom.
     */
    fun appendIncoming(
        m: Incoming.InstantMessage,
        ownAgentId: UUID?,
        nowMs: Long = System.currentTimeMillis(),
    ): VrOfferLog {
        if (m.dialog != ImDialog.INVENTORY_OFFERED && m.dialog != ImDialog.TASK_INVENTORY_OFFERED) return this
        if (ownAgentId != null && m.fromAgentId == ownAgentId) return this
        val existing = entries[m.sessionId]
        if (existing != null && existing.isAnswered) return this
        val parsed = Messages.parseInventoryOfferBucket(m.binaryBucket)
        val fromName = when {
            m.fromName.isNotBlank() -> m.fromName
            existing != null -> existing.fromName
            else -> CHAT_FALLBACK_SENDER
        }
        val entry = InventoryOfferEntry(
            sessionId = m.sessionId,
            fromId = m.fromAgentId,
            fromName = fromName,
            text = m.message,
            assetType = parsed.assetType,
            objectId = parsed.objectId,
            isTaskOffer = m.dialog == ImDialog.TASK_INVENTORY_OFFERED,
            bucket = m.binaryBucket.copyOf(),
            atEpochMs = nowMs,
        )
        val kept = (entries + (m.sessionId to entry))
            .entries.toList().takeLast(OFFER_MAX_ENTRIES).associate { it.key to it.value }
        return copy(entries = kept, latestSessionId = m.sessionId)
    }

    /**
     * One offer answered: PENDING → ACCEPTED or DECLINED.
     * Returns this log unchanged when the session is unknown
     * or already answered — an answer moves once, and a
     * second answer is a no-op in the model.
     */
    fun markAnswered(sessionId: UUID, accepted: Boolean): VrOfferLog {
        val entry = entries[sessionId] ?: return this
        if (entry.isAnswered) return this
        val answered = entry.copy(
            answer = if (accepted) OfferAnswerState.ACCEPTED else OfferAnswerState.DECLINED,
        )
        return copy(entries = entries + (sessionId to answered))
    }

    /**
     * Drops every entry from one resident (M6 step 53
     * — docs/M6-MUTE-RESIDENT.md): muting them drops
     * their queued inventory offers at once, so a
     * muted resident's unanswered offers never sit in
     * the view. The latest re-points at the newest
     * remaining entry (or null when none remain) —
     * never at a dropped one. A resident with no
     * entries returns this log unchanged.
     */
    fun withoutResident(residentId: UUID): VrOfferLog {
        val kept = entries.filterValues { it.fromId != residentId }
        if (kept.size == entries.size) return this
        return copy(entries = kept, latestSessionId = kept.keys.lastOrNull())
    }

    /** The log emptied (a disconnect clears it — a new region is a new conversation). */
    fun clear(): VrOfferLog = EMPTY

    companion object {
        val EMPTY = VrOfferLog()
    }
}

/**
 * One inventory-offer answer: the offer, and whether the
 * wearer accepts it. The answer is an ImprovedInstantMessage
 * to the offerer (the resident, or the object for a task
 * offer) on the offer's session id, carrying the offer's own
 * binary bucket back — dialog 5 / 6 for a resident offer,
 * 10 / 11 for a task offer — with an empty message text: the
 * dialog and the bucket are the answer.
 */
data class OfferSend(
    val offer: InventoryOfferEntry,
    val accept: Boolean,
) {
    // M6 step 521: names / messages / status never
    // ride a toString into a log or bug report.
    override fun toString(): String =
        "OfferSend(offer=$offer, accept=$accept)"

    /** The ImprovedInstantMessage for this answer (reliable, dialog 5/6 or 10/11). */
    fun toOutgoing(agentId: UUID, sessionId: UUID, fromName: String): Outgoing {
        val dialog = when {
            offer.isTaskOffer && accept -> ImDialog.TASK_INVENTORY_ACCEPTED
            offer.isTaskOffer -> ImDialog.TASK_INVENTORY_DECLINED
            accept -> ImDialog.INVENTORY_ACCEPTED
            else -> ImDialog.INVENTORY_DECLINED
        }
        return Messages.instantMessage(
            agentId, sessionId, fromName, offer.fromId, "",
            dialog = dialog, sessionIdForIm = offer.sessionId, binaryBucket = offer.bucket,
        )
    }
}
