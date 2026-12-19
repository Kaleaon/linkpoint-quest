package app.linkpoint.quest.xr

import app.linkpoint.core.net.Incoming
import java.util.UUID

/**
 * M6 parity, step 151 — invite a resident to a group from VR
 * (docs/M6-GROUP-INVITE-SEND.md).
 *
 * Pure Kotlin, no Android imports: the outbound half of group
 * invitations. The viewer could answer invitations since step
 * 51 (receive, log, ACCEPT / DECLINE) and could join a group
 * from the directory since step 117, but it could never send
 * one — a wearer running a group had no way to ask a resident
 * to join it. This file is the shell's shape of the base's
 * `ViewerSession.inviteToGroup`: one InviteGroupRequest (Low
 * 349) carrying the group + the one invitee with a starting
 * role, and the grid's InviteGroupResponse (Low 350) confirming
 * it was recorded.
 *
 * The resolution follows the step-104 friend-add shape, not a
 * new one: the wearer types the resident's name as the grid
 * spells it (first + last, the legacy full name), the shell
 * resolves it — the display-name cache first, then a
 * people-directory search with the exact legacy-name match —
 * and the invite goes out. The invite itself carries no
 * message: the grid's invitation is the ask, and the fee the
 * group charges is the invitee's, named on the confirmation
 * when the response carries one.
 *
 * The role is the base's default, the zero UUID (Everyone) —
 * the invite carries no role choice this step; picking a
 * starting role is a named later chunk, and the step-72 role
 * picker is the shape it would reuse. The grid is the
 * authority on whether the invite stands: the shell sends
 * once and names the response, never a local guess.
 *
 * Honesty rules, all harness-checked:
 * - A blank name searches nothing — the base's `searchPeople`
 *   requires non-empty after trim — and the keyboard caps the
 *   draft at the longest legacy full name (31 + 1 + 31), so
 *   the text the wearer sees is the text the grid gets.
 * - A search that never answers names the miss ("NO ANSWER")
 *   past the base's 15 s, and the pending search clears — a
 *   reply landing late for a cleared search is dropped by its
 *   query id, never invited on.
 * - A name the grid answers with no id behind it names the
 *   miss "NO PERSON ID" (M6 step 133 —
 *   docs/M6-PEOPLE-NULL-ID.md): the decode carries the
 *   null-id hit the base's way, the exact match skips it,
 *   and no resolution path — search or cache — ever invites
 *   the zero UUID.
 * - The invite's guards are the offer's: ourselves refused
 *   ("CANNOT INVITE YOURSELF", the connect refusing the
 *   send like the eject's self-guard), a listed member
 *   refused ("ALREADY A MEMBER" — the members store's
 *   listed join; the list can be partial past 255 members,
 *   so an unlisted member's invite still goes out and the
 *   grid's answer is the authority for them), and a send
 *   with nowhere to go says "NOT CONNECTED" and never reads
 *   as invited.
 * - A muted resident is NOT refused here: inviting is ours
 *   to send, and their answer completes an invite we sent —
 *   the step-80 rule, not a new arrival to suppress.
 * - The response is matched to the invite in flight by group
 *   + invitee: a response for another group, or another
 *   invitee, is dropped, never named as ours. Until it
 *   lands the status reads "INVITING <name>..." — the send
 *   is never claimed sent before the grid confirms it (the
 *   base posts "Group invitation sent" only on the reply).
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The longest name the VR keyboard types for a group invite — the longest legacy full name (31 + 1 + 31). */
const val GROUP_INVITE_NAME_MAX_LENGTH: Int = 63

/** The status line while a people search is in flight. */
const val GROUP_INVITE_STATUS_SEARCHING: String = "SEARCHING..."

/** The status line when a people search's reply never came — an error, the reply-failure name beside "NOT CONNECTED"'s send-failure name. */
const val GROUP_INVITE_STATUS_NO_ANSWER: String = "NO ANSWER"

/**
 * The status line when the typed name matched only a hit
 * with no id (M6 step 133 — docs/M6-PEOPLE-NULL-ID.md):
 * the grid answered the name, but with nobody to invite —
 * an error, the place / group "NO PLACE ID" /
 * "NO GROUP ID" refusal idiom.
 */
const val GROUP_INVITE_STATUS_NO_PERSON_ID: String = "NO PERSON ID"

/**
 * The status line while an invite is in flight — the name
 * the wearer typed, so the wait names who it is for. The
 * renderer uppercases it, like every status line.
 */
fun groupInviteInvitingLine(name: String): String = "INVITING $name..."

/**
 * The status line when the grid confirms the invitation was
 * recorded — the base's `ViewerSession` system line, "Group
 * invitation sent", in the panel's voice. A group that
 * charges a joining fee names it: the fee is the invitee's,
 * paid on accepting, so the inviter sees it before the
 * invitee is asked. A zero fee reads as no fee, never as
 * "FEE L$ 0".
 */
fun groupInviteSentLine(membershipFee: Int): String =
    if (membershipFee > 0) "INVITE SENT - FEE L$ $membershipFee" else "INVITE SENT"

/**
 * One people search in flight for a group invite: the query
 * id the grid answers under, the group the invite is for,
 * the typed name it carries, and when it went out.
 * Immutable value — the activity holds it in one @Volatile
 * var across the region scope (which clears it when the
 * reply lands) and the loop thread (which writes it when
 * the search goes out and applies the reply — and ages the
 * search out — on the frame tick), so one write swaps the
 * whole value — no torn reads. The group rides with it so
 * a reply landing after the wearer opened another group's
 * members view can never invite into the wrong group.
 */
data class GroupInviteSearch(
    val queryId: UUID,
    val groupId: UUID,
    val name: String,
    val sentAtMs: Long,
) {
    // The name is text the wearer typed: it never rides a
    // toString (M6 step 507).
    override fun toString(): String =
        "GroupInviteSearch(queryId=$queryId, " +
            "groupId=$groupId, name=<redacted>, " +
            "sentAtMs=$sentAtMs)"
}

/**
 * One people-search reply, resolved for a group invite: the
 * group the invite is for, the typed name it answers and the
 * exact match's id, or null when no hit carried the name —
 * plus whether the name matched only null-id hits (M6 step
 * 133), so the tick can name that miss "NO PERSON ID"
 * instead of "NO MATCH". The region scope stashes it in one
 * @Volatile var when the reply lands, and the loop thread's
 * frame tick applies it — the invite itself, and the status
 * line it writes, stay loop-thread work, the way the
 * friend-add tick owns its status line.
 */
data class GroupInviteReply(
    val groupId: UUID,
    val name: String,
    val matchId: UUID?,
    val matchHasNoId: Boolean = false,
) {
    // The name is the typed name the reply answers: it
    // never rides a toString (M6 step 507).
    override fun toString(): String =
        "GroupInviteReply(groupId=$groupId, " +
            "name=<redacted>, matchId=$matchId, " +
            "matchHasNoId=$matchHasNoId)"
}

/**
 * One group invite in flight: the group and the invitee the
 * grid's response must name back. The activity holds it in
 * one @Volatile var across the region scope (which stashes
 * the response when it lands) and the loop thread (which
 * writes it when the send goes out and applies the response
 * on the frame tick), so one write swaps the whole value —
 * no torn reads.
 */
data class GroupInviteSent(
    val groupId: UUID,
    val inviteeId: UUID,
)

/**
 * True once a search has gone unanswered past the timeout:
 * the frame loop's per-frame tick ages the pending search
 * out at 15 s (the base's `searchPeople` timeout, the same
 * bound the friend-add search rides — one rule for both
 * people searches), so a reply that never comes names the
 * miss instead of claiming the search is still running. A
 * search still inside its window keeps narrating, and no
 * search never times out.
 */
fun groupInviteTimedOut(search: GroupInviteSearch?, nowMs: Long): Boolean =
    search != null && nowMs - search.sentAtMs >= FRIEND_ADD_SEARCH_TIMEOUT_MS

/**
 * True when the grid's invitation response answers the
 * invite in flight: the group and the invitee both match.
 * A response for another group, or another invitee, is not
 * ours — the grid only answers invites we sent, but the
 * match is the guard, never the assumption — and no invite
 * in flight matches nothing.
 */
fun groupInviteResponseMatches(response: Incoming.GroupInviteResponse, sent: GroupInviteSent?): Boolean =
    sent != null && response.groupId == sent.groupId && response.inviteeId == sent.inviteeId
