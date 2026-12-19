package app.linkpoint.quest.xr

import app.linkpoint.core.model.PendingOffer
import app.linkpoint.core.net.ImDialog
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Outgoing
import java.util.UUID

/**
 * M6 parity, step 10 — friendship offers: receive + log +
 * accept / decline (docs/M6-CHAT.md).
 *
 * Pure Kotlin, no Android imports: the pending friendship
 * offers the session feed fills from `Incoming.InstantMessage`
 * dialog [ImDialog.FRIENDSHIP_OFFERED] (38), and the answer
 * command a reply composer will hand the region connect. The
 * wire already exists in the vendored trunk (`Messages.parse`
 * decodes ImprovedInstantMessage with any dialog, and
 * `Messages.acceptFriendship` / `Messages.declineFriendship`
 * build the answer); this file is only the shell-side shape
 * around it. The trunk's [PendingOffer.Friend] is the same
 * offer seen from the flat viewer's side (this log's entries
 * carry the same fields — the session id, the sender's name,
 * the message text — plus the answer state).
 *
 * What a friendship offer is: another resident asking to be
 * on our friends list, which needs an explicit answer. It is
 * not chat and never lands in any chat log: the step-3 log
 * ignores dialog 38, the group log ignores it, the typing
 * presence ignores it, the offer log ignores it (all
 * harness-checked in their steps), and this log ignores
 * every other dialog. An offer is keyed by its wire session
 * id — the transaction id the answer rides back on — never
 * by the sender alone: two offers from the same resident in
 * different sessions are two offers, and the session is what
 * the simulator matches the answer to.
 *
 * The answer is NOT an ImprovedInstantMessage: dialogs 39 /
 * 40 ([ImDialog.FRIENDSHIP_ACCEPTED] /
 * [ImDialog.FRIENDSHIP_DECLINED]) are what the grid sends the
 * *offerer* when an offer they sent is answered (the flat
 * viewer's `ViewerSession.onInstantMessage` reads them that
 * way — 39 adds the accepter to our friends list, 40 is only
 * a notice). The wearer's answer rides the low-priority
 * AcceptFriendship (297) / DeclineFriendship (298) messages
 * instead — the same two calls the flat viewer's
 * `acceptOffer` / `declineOffer` send — with the offer's
 * session id as the transaction id. Accepting also carries
 * the calling-card folder: the flat viewer files the card in
 * the inventory folder whose `typeDefault == 2`, falling
 * back to the inventory root, then to the zero UUID. The
 * shell reads that folder from the inventory skeleton now
 * (M6 step 12, docs/M6-INVENTORY.md —
 * `VrInventory.callingCardFolderId`, built from the login
 * reply), so the folder is a caller-supplied parameter
 * ([FriendSend.callingCardFolder], zero UUID when the caller
 * has no inventory) — the send is well-formed either way,
 * and the folder is the real one the grid sent, never
 * invented here.
 *
 * Honesty rules, all harness-checked:
 * - Only dialog 38 counts. A 1:1 message, a group line, a
 *   typing notice, an inventory offer — none of them is a
 *   friendship offer, and none of them moves this log.
 * - An offer from ourselves is ignored: we do not befriend
 *   ourselves, and one arriving back (a relay echo) is not
 *   a pending request.
 * - A blank sender reads as "Resident" — the same fallback
 *   the chat log, the nameplates and the offer log use
 *   (docs/M6-CHAT.md, docs/M5-SOCIAL.md) — never a UUID
 *   fragment, never a name the grid did not give us. A
 *   re-offer carrying a real name upgrades a "Resident"
 *   entry; a blank name never overwrites a real one.
 * - The offer's text is the message the grid sent (usually
 *   "<name> has offered you friendship"); when it is blank
 *   the entry still stands — the offer is real, the text is
 *   only missing — and the display falls back to the
 *   sender's name alone, never an invented message.
 * - A re-offer of an unanswered session replaces the entry
 *   (same offer, possibly updated text); a re-offer of an
 *   answered session is ignored — the answer stands, and
 *   answering twice would befriend twice.
 * - An entry's answer moves once: PENDING → ACCEPTED or
 *   DECLINED, and a second answer is a no-op in the model —
 *   the connect's send is the only place an answer goes out,
 *   and the activity marks the entry only after the send
 *   succeeds, so a failed send never reads as answered.
 *
 * Divergence noted, not copied: the flat viewer's
 * `onInstantMessage` lumps dialogs 38 and 41 in one arm
 * (a friendship offer and a typing-start notice share a
 * `system()` line). This shell keeps them separate — 41/42
 * belong to the typing presence step 7 built — so a typing
 * notice never reads as a friendship offer here.
 *
 * The friend view + ACCEPT / DECLINE buttons landed as step
 * 11 (docs/M6-CHAT.md) — the wearer answers in VR there,
 * and the unanswered count clears request by request as the
 * answers land. The flat status line names the latest offer
 * meanwhile (QuestVrActivity.friendLine). The outbound half
 * — offering friendship from VR — landed as step 80
 * (docs/M6-FRIEND-OFFER.md): the profile view's ADD FRIEND
 * sends the dialog-38 offer, and the grid's dialog-39/40
 * answers land here as [FriendshipAnswer] (39 adds the
 * accepter to the friends list, 40 is only a notice — the
 * flat viewer's `ViewerSession.onInstantMessage` reads them
 * that way, and this shell follows it). First run on a
 * Quest is still owed.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** At most this many friendship offers are kept; the oldest drops off. */
const val FRIEND_MAX_ENTRIES: Int = 20

/** Whether a friendship offer is still waiting for an answer, and which answer it got. */
enum class FriendAnswerState {
    PENDING, ACCEPTED, DECLINED
}

/**
 * One pending friendship offer: who offered it, what they
 * wrote, and whether it has been answered. Immutable value —
 * [VrFriendLog] holds it in one volatile swap across the
 * region scope and the UI thread. The [sessionId] is the
 * offer's wire session id — the transaction id the answer
 * rides back on.
 */
data class FriendshipOfferEntry(
    /** The offer's wire session id — the offer's identity, and the transaction the answer rides. */
    val sessionId: UUID,
    /** Who offered it: the resident's agent id. */
    val fromId: UUID,
    val fromName: String,
    /** The offer's message text as the grid sent it — blank when the grid sent none. */
    val text: String,
    val answer: FriendAnswerState = FriendAnswerState.PENDING,
    /**
     * When the offer arrived, epoch millis (M6, step 174 —
     * docs/M6-OFFER-EXPORT.md): stamped by [VrFriendLog.
     * appendIncoming] at append time, 0 only for an entry
     * restored from a store written before this step, so the
     * export can date the line — never a stamped time it did
     * not observe. A re-offer refreshes it: the re-offer is a
     * new arrival.
     */
    val atEpochMs: Long = 0L,
) {
    /** "Pyn" — the sender, or the offer's text when the grid sent one, as the status line shows it. */
    fun describe(): String = if (text.isBlank()) fromName else "$fromName: $text"

    /** True once the offer has been accepted or declined. */
    val isAnswered: Boolean get() = answer != FriendAnswerState.PENDING

    // The offer's message is private text addressed to the
    // wearer: it never rides a toString into a log or bug
    // report (M6 step 504); step 520 stands the sender's
    // name as redacted presence too
    // (docs/M6-BUILD-FRIENDS-SECRET-TOSTRING.md).
    override fun toString(): String =
        "FriendshipOfferEntry(sessionId=$sessionId, " +
            "fromId=$fromId, " +
            "fromName=<redacted:${fromName.isNotBlank()}>, " +
            "text=<redacted>, answer=$answer, " +
            "atEpochMs=$atEpochMs)"
}

/**
 * The friendship-offer log: one entry per pending (or
 * answered) friendship offer, keyed by the wire session id,
 * plus which offer arrived last. Immutable value — every
 * append returns the new log, so the activity can hold it in
 * one @Volatile var across the region scope and the UI
 * thread.
 */
data class VrFriendLog(
    val entries: Map<UUID, FriendshipOfferEntry> = emptyMap(),
    /** The session id of the most recently appended offer, or null when the log is empty. */
    val latestSessionId: UUID? = null,
) {
    /** Offers still waiting for an answer. */
    val totalUnanswered: Int get() = entries.values.count { !it.isAnswered }

    // M6 step 520: the generated toString
    // printed the offer map whole; it
    // stands as a redacted count, latest
    // session id and unanswered count stay
    // (docs/M6-BUILD-FRIENDS-SECRET-TOSTRING.md).
    override fun toString(): String =
        "VrFriendLog(entries=<redacted:${entries.size}>, " +
            "latestSessionId=$latestSessionId, " +
            "totalUnanswered=$totalUnanswered)"

    /** The latest offer, or null when the log is empty. */
    val latestEntry: FriendshipOfferEntry? get() = latestSessionId?.let { entries[it] }

    /** One offer, by its session id, or null when no such offer was ever logged. */
    fun entry(sessionId: UUID): FriendshipOfferEntry? = entries[sessionId]

    /**
     * One incoming friendship offer, from the decoded
     * [Incoming.InstantMessage]. Returns this log unchanged
     * when the dialog is not a friendship offer, when the
     * offer is from ourselves, and when the session was
     * already answered (the answer stands). Otherwise records
     * the offer — replacing an unanswered entry for the same
     * session, so a re-offer refreshes it — and that session
     * becomes the latest. A blank sender reads as
     * [CHAT_FALLBACK_SENDER]; a re-offer carrying a real name
     * upgrades a "Resident" entry, a blank name never
     * overwrites a real one. The log caps at
     * [FRIEND_MAX_ENTRIES] entries, oldest dropped.
     */
    fun appendIncoming(
        m: Incoming.InstantMessage,
        ownAgentId: UUID?,
        nowMs: Long = System.currentTimeMillis(),
    ): VrFriendLog {
        if (m.dialog != ImDialog.FRIENDSHIP_OFFERED) return this
        if (ownAgentId != null && m.fromAgentId == ownAgentId) return this
        val existing = entries[m.sessionId]
        if (existing != null && existing.isAnswered) return this
        val fromName = when {
            m.fromName.isNotBlank() -> m.fromName
            existing != null -> existing.fromName
            else -> CHAT_FALLBACK_SENDER
        }
        val entry = FriendshipOfferEntry(
            sessionId = m.sessionId,
            fromId = m.fromAgentId,
            fromName = fromName,
            text = m.message,
            atEpochMs = nowMs,
        )
        val kept = (entries + (m.sessionId to entry))
            .entries.toList().takeLast(FRIEND_MAX_ENTRIES).associate { it.key to it.value }
        return copy(entries = kept, latestSessionId = m.sessionId)
    }

    /**
     * One offer answered: PENDING → ACCEPTED or DECLINED.
     * Returns this log unchanged when the session is unknown
     * or already answered — an answer moves once, and a
     * second answer is a no-op in the model.
     */
    fun markAnswered(sessionId: UUID, accepted: Boolean): VrFriendLog {
        val entry = entries[sessionId] ?: return this
        if (entry.isAnswered) return this
        val answered = entry.copy(
            answer = if (accepted) FriendAnswerState.ACCEPTED else FriendAnswerState.DECLINED,
        )
        return copy(entries = entries + (sessionId to answered))
    }

    /**
     * Drops every entry from one resident (M6 step 53
     * — docs/M6-MUTE-RESIDENT.md): muting them drops
     * their queued friendship offers at once, so a
     * muted resident's unanswered offers never sit in
     * the view. The latest re-points at the newest
     * remaining entry (or null when none remain) —
     * never at a dropped one. A resident with no
     * entries returns this log unchanged.
     */
    fun withoutResident(residentId: UUID): VrFriendLog {
        val kept = entries.filterValues { it.fromId != residentId }
        if (kept.size == entries.size) return this
        return copy(entries = kept, latestSessionId = kept.keys.lastOrNull())
    }

    /** The log emptied (a disconnect clears it — a new region is a new conversation). */
    fun clear(): VrFriendLog = EMPTY

    companion object {
        val EMPTY = VrFriendLog()
    }
}

/**
 * One friendship-offer answer: the offer, and whether the
 * wearer accepts it. The answer is a low-priority message on
 * the offer's session id as the transaction id — NOT an
 * ImprovedInstantMessage (dialogs 39/40 are what the grid
 * sends the offerer, not what we send): AcceptFriendship
 * (297) carrying the calling-card folder, or
 * DeclineFriendship (298) carrying nothing but the
 * transaction. [callingCardFolder] is the inventory folder
 * the card is filed in — the flat viewer's chain is the
 * folder with `typeDefault == 2`, then the inventory root,
 * then the zero UUID; the activity supplies the inventory
 * skeleton's resolution of it (M6 step 12,
 * docs/M6-INVENTORY.md — `VrInventory
 * .callingCardFolderId`), and the parameter defaults to the
 * zero UUID for a caller with no inventory.
 */
data class FriendSend(
    val offer: FriendshipOfferEntry,
    val accept: Boolean,
    val callingCardFolder: UUID = UUID(0, 0),
) {
    /** The AcceptFriendship / DeclineFriendship message for this answer (reliable). */
    fun toOutgoing(agentId: UUID, sessionId: UUID): Outgoing {
        return if (accept) {
            Messages.acceptFriendship(agentId, sessionId, offer.sessionId, callingCardFolder)
        } else {
            Messages.declineFriendship(agentId, sessionId, offer.sessionId)
        }
    }

    // M6 step 520: the nested offer stands
    // through its own redacted word; the
    // accept flag and folder id stay
    // (docs/M6-BUILD-FRIENDS-SECRET-TOSTRING.md).
    override fun toString(): String =
        "FriendSend(offer=$offer, accept=$accept, " +
            "callingCardFolder=$callingCardFolder)"
}

/**
 * The message a friendship offer carries when the wearer
 * sends one with no typed message — the flat viewer's
 * `ViewerSession.sendFriendRequest` default, verbatim.
 */
const val FRIEND_REQUEST_DEFAULT_MESSAGE: String = "Would you like to be my friend?"

/**
 * The longest friendship-request message the shell types —
 * the lure's cap (M6 step 79), one rule for both typed offer
 * messages. The wire itself would carry more (the IM text
 * rides `str2`, 65535 bytes), so this is a UI decision, not
 * a wire limit: the keyboard trims to this cap as it is
 * typed, so the message the wearer sees is the message the
 * grid gets.
 */
const val FRIEND_REQUEST_MAX_LENGTH: Int = 254

/**
 * The message an offered friendship carries (M6, step 80):
 * the wearer's draft, or the flat viewer's "Would you like
 * to be my friend?" when the draft is blank — a blank
 * message is the default, never a refusal, so a wearer who
 * arms the offer and taps straight through sends exactly
 * what the flat viewer sends. Over-long drafts truncate to
 * the typed-message cap, so the message the wearer sees is
 * the message the grid gets.
 */
fun friendRequestMessageToSend(draft: String): String =
    if (draft.isBlank()) FRIEND_REQUEST_DEFAULT_MESSAGE else draft.take(FRIEND_REQUEST_MAX_LENGTH)

/**
 * The rights a fresh friendship starts with (M6, step 105 —
 * docs/M6-FRIEND-OFFER-RIGHTS.md): SEE ONLINE only, granted
 * both ways at creation. The dialog-38 offer carries no
 * rights payload on the wire — the flat viewer's
 * `ViewerSession.onInstantMessage` records a dialog-39
 * answer with `rightsGiven = rightsHas =
 * FriendRights.SEE_ONLINE` (LibreMetaverse's accept arm;
 * OpenSim stores CanSeeOnline both ways at creation), and
 * this shell's `VrFriends.withAcceptedFriend` records the
 * same pair. The offer flows name this set so the wearer
 * sees what an offer asks for before answering or sending
 * one: the wire never carries it, the UI does. Changing the
 * set after the friendship exists is the rights editor's
 * job (step 88, GrantUserRights), never the offer's.
 */
const val FRESH_FRIENDSHIP_RIGHTS: Int = FRIEND_RIGHT_SEE_ONLINE

/** The fresh-friendship rights as words — "SEE ONLINE". */
fun freshFriendshipRightsWords(): String = friendRightsWords(FRESH_FRIENDSHIP_RIGHTS)

/**
 * The rights line on the inbound offer detail — "RIGHTS:
 * SEE ONLINE" — naming the right accepting grants (both
 * ways). The same line stands while the offer is answered:
 * an accepted offer's rights ARE this set (the grid granted
 * them at creation), a declined offer's would have been.
 */
fun friendOfferRightsLine(): String = "RIGHTS: ${freshFriendshipRightsWords()}"

/**
 * The send confirmation for an offer we send — "REQUEST
 * SENT - SEE ONLINE ON ACCEPT" — naming the right the
 * offer carries, so the wearer sees it the moment the offer
 * leaves. The hyphen is the panel font's "-" (the 5×7 font
 * has no em-dash — anything else maps to a space).
 */
fun friendRequestSentLine(): String = "REQUEST SENT - ${freshFriendshipRightsWords()} ON ACCEPT"

/**
 * The armed status for an offer we are about to send —
 * "REQUEST: <message> - SEE ONLINE ON ACCEPT" — naming the
 * message and the right together, so the wearer sees both
 * before the second tap sends the offer. [message] is the
 * resolved message to send (the default for a blank draft),
 * never the raw draft.
 */
fun friendRequestArmedLine(message: String): String =
    "REQUEST: $message - ${freshFriendshipRightsWords()} ON ACCEPT"

/**
 * One friendship offer we send: who it goes to, what it
 * says, and the name it carries as ours. The offer is a
 * reliable ImprovedInstantMessage, dialog
 * [ImDialog.FRIENDSHIP_OFFERED] (38) — the flat viewer's
 * `ViewerSession.sendFriendRequest` sends exactly this —
 * with the message trimmed (the base trims; a blank message
 * never reaches here, the activity resolves it to the
 * default first). The IM session id is a fresh random UUID
 * per offer — the transaction id the grid matches the
 * answer to — never the deterministic 1:1 session id, so
 * the offer can never land in a chat thread: the 1:1 log
 * keys its threads by that id, and a friendship offer on
 * it would read as a message in the thread.
 */
data class FriendRequestSend(
    val toId: UUID,
    val message: String,
    val fromName: String,
) {
    /** The ImprovedInstantMessage for this offer (reliable, dialog 38). */
    fun toOutgoing(agentId: UUID, sessionId: UUID): Outgoing {
        return Messages.instantMessage(
            agentId, sessionId, fromName, toId, message.trim(),
            dialog = ImDialog.FRIENDSHIP_OFFERED,
            sessionIdForIm = UUID.randomUUID(),
        )
    }

    // The unsent offer message never rides a toString
    // (M6 step 504); step 520 stands the sender's name
    // as redacted presence too
    // (docs/M6-BUILD-FRIENDS-SECRET-TOSTRING.md).
    override fun toString(): String =
        "FriendRequestSend(toId=$toId, " +
            "message=<redacted>, " +
            "fromName=<redacted:${fromName.isNotBlank()}>)"
}

/**
 * The grid's answer to a friendship offer we sent: who
 * answered, and whether they accepted. Dialogs
 * [ImDialog.FRIENDSHIP_ACCEPTED] (39) / [ImDialog
 * .FRIENDSHIP_DECLINED] (40) are what the grid sends the
 * *offerer* — the flat viewer's `ViewerSession
 * .onInstantMessage` reads them that way (39 adds the
 * accepter to our friends list, 40 is only a notice) — so
 * this shell reads them the same way, and nothing else is
 * an answer: a 1:1 message, a group line, a typing notice,
 * an inventory offer, a fresh friendship offer — none of
 * them answers an offer we sent.
 */
data class FriendshipAnswer(
    /** Who answered: the resident's agent id. */
    val fromId: UUID,
    /** The name the grid carried for them, blank when it sent none. */
    val fromName: String,
    /** True when they accepted (dialog 39), false when they declined (dialog 40). */
    val accepted: Boolean,
) {
    // M6 step 520: the answerer's name
    // stands as redacted presence; id and
    // accepted flag stay
    // (docs/M6-BUILD-FRIENDS-SECRET-TOSTRING.md).
    override fun toString(): String =
        "FriendshipAnswer(fromId=$fromId, " +
            "fromName=<redacted:${fromName.isNotBlank()}>, " +
            "accepted=$accepted)"
}

/**
 * The friendship answer in a decoded [Incoming
 * .InstantMessage], or null when the dialog is not an answer
 * to an offer we sent. A blank sender reads as
 * [CHAT_FALLBACK_SENDER] — the same fallback the chat log,
 * the nameplates and the offer log use — never a UUID
 * fragment, never a name the grid did not give us.
 */
fun friendshipAnswerOf(m: Incoming.InstantMessage): FriendshipAnswer? {
    val accepted = when (m.dialog) {
        ImDialog.FRIENDSHIP_ACCEPTED -> true
        ImDialog.FRIENDSHIP_DECLINED -> false
        else -> return null
    }
    return FriendshipAnswer(
        fromId = m.fromAgentId,
        fromName = m.fromName.ifBlank { CHAT_FALLBACK_SENDER },
        accepted = accepted,
    )
}
