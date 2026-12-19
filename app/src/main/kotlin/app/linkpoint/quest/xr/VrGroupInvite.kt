package app.linkpoint.quest.xr

import app.linkpoint.core.model.PendingOffer
import app.linkpoint.core.net.ImDialog
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Outgoing
import java.util.UUID

/**
 * M6 parity, step 51 — group invitations: receive + log +
 * accept / decline (docs/M6-GROUP-INVITES.md).
 *
 * Pure Kotlin, no Android imports: the pending group
 * invitations the session feed fills from
 * `Incoming.InstantMessage` dialog [ImDialog.GROUP_INVITATION]
 * (3), and the answer command a reply composer will hand the
 * region connect. The wire already exists in the vendored
 * trunk (`Messages.parse` decodes ImprovedInstantMessage with
 * any dialog, `Messages.parseGroupInvitationBucket` decodes
 * the invitation's bucket, and `Messages.instantMessage`
 * builds the answer); this file is only the shell-side shape
 * around it. The trunk's [PendingOffer.GroupInvite] is the
 * same invitation seen from the flat viewer's side (this
 * log's entries carry the same fields — the group id, the
 * inviting member's name, the message text, the fee, the
 * role id, the transaction id — plus the answer state).
 *
 * What a group invitation is: another resident inviting us
 * to join their group. The grid sends it as an
 * ImprovedInstantMessage with dialog 3, from the GROUP
 * itself: [fromId] is the group id and [fromName] the
 * inviting member's name as the grid sent it. The binary
 * bucket carries the membership fee and the role the invitee
 * would join with. It is not chat and never lands in any
 * chat log: the step-3 log ignores dialog 3, the group log
 * ignores it, the typing presence ignores it, the offer log
 * ignores it, the friend log ignores it, the lure log
 * ignores it (all harness-checked in their steps), and this
 * log ignores every other dialog. An invitation is keyed by
 * its wire session id — the transaction id the answer rides
 * back on — never by the group alone: two invitations to the
 * same group in different sessions are two invitations, and
 * the session is what the simulator matches the answer to.
 * An invitation that arrived offline carries no transaction
 * id (its session id is the zero UUID): the log keys it by
 * the group id instead, exactly the flat viewer's fallback.
 *
 * The answer follows the flat viewer's `ViewerSession
 * .respondToGroupInvite` (U-24), both halves of it. An
 * online invitation is answered with an ImprovedInstantMessage
 * to the group — dialog 35 accept / 36 decline — carrying
 * the literal from-name "name" and text "message", a quirk
 * LibreMetaverse's handler copies, so this shell keeps it.
 * An offline invitation has no transaction id to answer, so
 * its answer rides the AcceptGroupInvite / DeclineGroupInvite
 * capability instead: a `{group: <group id>}` LLSD POST, and
 * nothing when the region offers neither — the failure is
 * surfaced, never hidden. That half lives in the region
 * connect (`answerOfflineGroupInvite`), because it is an HTTP
 * POST, not a circuit send; this file's [GroupInviteSend]
 * only builds the online IM, and returns null for an offline
 * entry — there is no IM answer for one.
 *
 * The bucket: the trunk's `parseGroupInvitationBucket`
 * decodes `[S32 feeBE][UUID roleId?][U8 useOfflineCap?]` —
 * the fee, then the role id when the bucket carries one, then
 * the cap flag. The base decodes strictly 20 bytes (fee +
 * role) and drops anything else; the trunk's decoder is more
 * lenient — it also reads the 4-byte fee-only and 5-byte
 * fee+cap-flag shapes its own encoder produces — and this
 * shell consumes the trunk's decoder, never re-deriving it.
 * The one shape the shell still drops is a bucket shorter
 * than 4 bytes: it carries no fee at all, so there is nothing
 * to show and nothing to answer — the base drops it too. The
 * bucket's `useOfflineCap` flag does NOT drive the answer
 * path: the base keys offline on the transaction id (none) +
 * the IM's offline flag, and the grid's real invitations are
 * the 20-byte shape without the flag — the flag is the
 * trunk's own extension, and following it would answer a
 * live invitation over HTTP. The entry records the fee and
 * the role id only.
 *
 * Honesty rules, all harness-checked:
 * - Only dialog 3 counts. A 1:1 message, a group line, a
 *   typing notice, an inventory offer, a friendship offer,
 *   a lure — none of them is a group invitation, and none
 *   of them moves this log.
 * - An invitation from ourselves is ignored: we do not
 *   invite ourselves to a group, and one arriving back (a
 *   relay echo) is not a pending invitation.
 * - A blank sender reads as "Resident" — the same fallback
 *   the chat log, the nameplates, the offer log, the friend
 *   log and the lure log use — never a UUID fragment, never
 *   a name the grid did not give us. A re-invitation
 *   carrying a real name upgrades a "Resident" entry; a
 *   blank name never overwrites a real one.
 * - The invitation's text is the message the grid sent;
 *   when it is blank the entry still stands — the invitation
 *   is real, the text is only missing — and the display falls
 *   back to the sender's name alone, never an invented
 *   message.
 * - The group's NAME is not in the invitation: the grid
 *   sends the group's id, the inviter's name, the message,
 *   the fee and the role id — no display name. The view
 *   shows the inviter, the message and the fee, and never
 *   invents a group name; the name arrives through the
 *   group-profile lookup (step 52, docs/M6-GROUP-PROFILE.md
 *   — [VrGroupProfiles]), which asks the dataserver for it
 *   once per group per login and prefixes it on the rows and
 *   the detail once it lands. Until it lands the detail
 *   reads "GROUP: ..." and the rows read without a prefix —
 *   the invitation is real, the name is only missing.
 * - A re-invitation of an unanswered session replaces the
 *   entry (same invitation, possibly updated text); a
 *   re-invitation of an answered session is ignored — the
 *   answer stands, and answering twice would join twice.
 * - An entry's answer moves once: PENDING → ACCEPTED or
 *   DECLINED, and a second answer is a no-op in the model —
 *   the connect's send is the only place an answer goes out,
 *   and the activity marks the entry only after the send
 *   succeeds, so a failed send never reads as answered.
 * - The quest has no resident mute yet (the mute surface
 *   covers objects only — docs/M6-MUTE.md), so unlike the
 *   flat viewer this log does not filter invitations from
 *   muted residents: there is no muted-resident set to check
 *   against. When resident mute lands, this log gains the
 *   filter with it.
 *
 * The invite view + ACCEPT / DECLINE buttons land with this
 * step (docs/M6-GROUP-INVITES.md) — the invite view is a
 * sub-view of the group view (the groups hub), reached from
 * its INVITES button, badged with the unanswered count; the
 * flat status line names the latest invitation meanwhile
 * (QuestVrActivity.groupInviteLine). First run on a Quest is
 * still owed.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** At most this many group invitations are kept; the oldest drops off. */
const val GROUP_INVITE_MAX_ENTRIES: Int = 20

/** Whether a group invitation is still waiting for an answer, and which answer it got. */
enum class GroupInviteAnswerState {
    PENDING, ACCEPTED, DECLINED
}

/**
 * One pending group invitation: which group, who invited
 * us, what they wrote, what joining costs, and whether it
 * has been answered. Immutable value — [VrGroupInviteLog]
 * holds it in one volatile swap across the region scope and
 * the UI thread. The [sessionId] is the log key — the
 * invitation's wire session id (the transaction id the
 * answer rides back on) when the grid sent one, or the group
 * id when the invitation arrived offline with no transaction
 * id (the flat viewer's fallback). [transactionId] is the
 * transaction id itself, or null for an offline invitation —
 * the online answer rides it, and there is no IM answer
 * without it.
 */
data class GroupInviteEntry(
    /** The log key — the transaction id, or the group id when the invitation arrived offline. */
    val sessionId: UUID,
    /** The group we are invited to join: the IM's from-agent id. */
    val groupId: UUID,
    /** The inviting member's name as the grid sent it — "Resident" when the grid sent none. */
    val fromName: String,
    /** The invitation's message text as the grid sent it — blank when the grid sent none. */
    val text: String,
    /** The membership fee in L$, from the invitation's bucket (0 is free). */
    val fee: Int,
    /** The role id the invitee would join with, from the bucket — null when the bucket carries none. */
    val roleId: UUID?,
    /** The transaction id the online answer rides — null when the invitation arrived offline. */
    val transactionId: UUID?,
    /** True when the invitation arrived offline (no transaction id, the IM's offline flag set). */
    val offline: Boolean,
    val answer: GroupInviteAnswerState = GroupInviteAnswerState.PENDING,
    /**
     * When the invitation arrived, epoch millis (M6, step 174
     * — docs/M6-OFFER-EXPORT.md): stamped by
     * [VrGroupInviteLog.appendIncoming] at append time, 0 only
     * for an entry restored from a store written before this
     * step, so the export can date the line — never a stamped
     * time it did not observe. A re-offer refreshes it: the
     * re-offer is a new arrival.
     */
    val atEpochMs: Long = 0L,
) {
    /**
     * "Pyn" — the inviter, or the invitation's text when the
     * grid sent one, as the status line shows it — prefixed
     * with the group's name when [groupName] is known (step
     * 52: "Furries - Pyn: join us"), so the wearer knows
     * which group the invitation is for. The dash is ASCII:
     * the panel font carries no em-dash.
     */
    fun describe(groupName: String? = null): String {
        val who = if (text.isBlank()) fromName else "$fromName: $text"
        return if (groupName.isNullOrBlank()) who else "$groupName - $who"
    }

    /** "L$ 300" — or "FREE" when joining costs nothing — as the invite view shows it. */
    fun feeLine(): String = if (fee > 0) "L$ $fee" else "FREE"

    /** True once the invitation has been accepted or declined. */
    val isAnswered: Boolean get() = answer != GroupInviteAnswerState.PENDING

    // The invitation's text is private text addressed to
    // the wearer: it never rides a toString into a log or
    // bug report (M6 step 507).
    override fun toString(): String =
        "GroupInviteEntry(sessionId=$sessionId, " +
            "groupId=$groupId, fromName=<redacted>, " +
            "text=<redacted>, fee=$fee, " +
            "roleId=$roleId, " +
            "transactionId=$transactionId, " +
            "offline=$offline, answer=$answer, " +
            "atEpochMs=$atEpochMs)"
}

/**
 * The group-invitation log: one entry per pending (or
 * answered) group invitation, keyed by the wire session id
 * (or the group id for an offline invitation), plus which
 * invitation arrived last. Immutable value — every append
 * returns the new log, so the activity can hold it in one
 * @Volatile var across the region scope and the UI thread.
 */
data class VrGroupInviteLog(
    val entries: Map<UUID, GroupInviteEntry> = emptyMap(),
    /** The session id of the most recently appended invitation, or null when the log is empty. */
    val latestSessionId: UUID? = null,
) {
    // M6 step 521: names / messages / status never
    // ride a toString into a log or bug report.
    override fun toString(): String =
        "VrGroupInviteLog(entries=<redacted:${entries.size}>, " +
            "latestSessionId=$latestSessionId, " +
            "totalUnanswered=$totalUnanswered)"

    /** Invitations still waiting for an answer. */
    val totalUnanswered: Int get() = entries.values.count { !it.isAnswered }

    /** The latest invitation, or null when the log is empty. */
    val latestEntry: GroupInviteEntry? get() = latestSessionId?.let { entries[it] }

    /** One invitation, by its session id (or group id for an offline one), or null when no such invitation was ever logged. */
    fun entry(sessionId: UUID): GroupInviteEntry? = entries[sessionId]

    /**
     * One incoming group invitation, from the decoded
     * [Incoming.InstantMessage]. Returns this log unchanged
     * when the dialog is not a group invitation, when the
     * invitation is from ourselves, when the bucket is too
     * short to carry a fee (under 4 bytes — malformed, the
     * base drops it too), and when the session was already
     * answered (the answer stands). Otherwise records the
     * invitation — replacing an unanswered entry for the same
     * session, so a re-invitation refreshes it — and that
     * session becomes the latest. A blank sender reads as
     * [CHAT_FALLBACK_SENDER]; a re-invitation carrying a real
     * name upgrades a "Resident" entry, a blank name never
     * overwrites a real one. The log caps at
     * [GROUP_INVITE_MAX_ENTRIES] entries, oldest dropped.
     */
    fun appendIncoming(
        m: Incoming.InstantMessage,
        ownAgentId: UUID?,
        nowMs: Long = System.currentTimeMillis(),
    ): VrGroupInviteLog {
        if (m.dialog != ImDialog.GROUP_INVITATION) return this
        if (ownAgentId != null && m.fromAgentId == ownAgentId) return this
        if (m.binaryBucket.size < 4) return this
        val transactionId = m.sessionId.takeIf { it != UUID(0, 0) }
        val key = transactionId ?: m.fromAgentId
        val existing = entries[key]
        if (existing != null && existing.isAnswered) return this
        val parsed = Messages.parseGroupInvitationBucket(m.binaryBucket)
        val fromName = when {
            m.fromName.isNotBlank() -> m.fromName
            existing != null -> existing.fromName
            else -> CHAT_FALLBACK_SENDER
        }
        val entry = GroupInviteEntry(
            sessionId = key,
            groupId = m.fromAgentId,
            fromName = fromName,
            text = m.message,
            fee = parsed.membershipFee,
            roleId = parsed.roleId,
            transactionId = transactionId,
            offline = transactionId == null && m.offline != 0,
            atEpochMs = nowMs,
        )
        val kept = (entries + (key to entry))
            .entries.toList().takeLast(GROUP_INVITE_MAX_ENTRIES).associate { it.key to it.value }
        return copy(entries = kept, latestSessionId = key)
    }

    /**
     * One invitation answered: PENDING → ACCEPTED or
     * DECLINED. Returns this log unchanged when the session
     * is unknown or already answered — an answer moves once,
     * and a second answer is a no-op in the model.
     */
    fun markAnswered(sessionId: UUID, accepted: Boolean): VrGroupInviteLog {
        val entry = entries[sessionId] ?: return this
        if (entry.isAnswered) return this
        val answered = entry.copy(
            answer = if (accepted) GroupInviteAnswerState.ACCEPTED else GroupInviteAnswerState.DECLINED,
        )
        return copy(entries = entries + (sessionId to answered))
    }

    /** The log emptied (a disconnect clears it — a new region is a new conversation). */
    fun clear(): VrGroupInviteLog = EMPTY

    companion object {
        val EMPTY = VrGroupInviteLog()
    }
}

/**
 * One group-invitation answer: the invitation, and whether
 * the wearer accepts it. The online answer is an
 * ImprovedInstantMessage to the group — dialog 35 accept /
 * 36 decline — on the invitation's session id as the
 * transaction id, carrying the literal from-name "name" and
 * text "message": the flat viewer's `respondToGroupInvite`
 * sends exactly that (LibreMetaverse's handler copies the
 * quirk), so this shell keeps it. An offline invitation has
 * no transaction id, so there is no IM answer for it — [toOutgoing]
 * returns null, and the region connect answers it over the
 * AcceptGroupInvite / DeclineGroupInvite capability instead
 * (`answerOfflineGroupInvite`).
 */
data class GroupInviteSend(
    val invite: GroupInviteEntry,
    val accept: Boolean,
) {
    // M6 step 521: names / messages / status never
    // ride a toString into a log or bug report.
    override fun toString(): String =
        "GroupInviteSend(invite=$invite, accept=$accept)"

    /** The accept / decline IM for this answer (reliable), or null when the invitation arrived offline. */
    fun toOutgoing(agentId: UUID, sessionId: UUID): Outgoing? {
        val transactionId = invite.transactionId ?: return null
        return Messages.instantMessage(
            agentId, sessionId, "name", invite.groupId, "message",
            dialog = if (accept) ImDialog.GROUP_INVITATION_ACCEPT else ImDialog.GROUP_INVITATION_DECLINE,
            sessionIdForIm = transactionId,
        )
    }
}
