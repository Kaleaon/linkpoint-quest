package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 169 — delete an object from the inspector
 * (docs/M6-OBJECT-DELETE.md).
 *
 * The inspector could buy an object (step 95), pay one
 * (step 109), take the wearer's own objects (step 167) and
 * take a copy of another's (step 168), but a worn-out build
 * the wearer owns could only be taken back into inventory —
 * never thrown away where it stands. This step closes the
 * derez family: the inspector gains a DELETE button for an
 * object the wearer owns, sending the grid's DeRezObject
 * with the trash destination, and the object's leaving the
 * world snapshot confirms it — the same confirmation the
 * take rides, because the grid sends no reply for a derez.
 *
 * The wire is the trunk's already-vendored `Messages
 * .deRezObject` (reliable DeRezObject, Low 291) — verified
 * field-for-field against Lumiya's `SLAgentCircuit
 * .DerezObject` by step 167, and the destination verified
 * against Lumiya's `ObjectDerezDialog$DerezAction` this
 * step: its Delete action carries DRD_TRASH (6) behind the
 * `derez_confirm_delete` question ("Delete this object?"),
 * while Take carries 4 and TakeCopy carries 1 — the three
 * actions of Lumiya's derez dialog, now all three in the
 * inspector. The enum's full table is 0 save, 1 acquire, 2
 * task inventory, 3 attachment, 4 take, 5 god inventory, 6
 * trash, 7 attachment-to-inventory, 8 attachment-exists, 9
 * return to owner, 10 return to last owner. No trunk file
 * changed, so no SEAM entry is owed. Lumiya's `DerezObject`
 * shape is the take's: AgentData AgentID / SessionID /
 * GroupID (the active group, zero when none — the buy's
 * rule), then Destination (the trash code below),
 * DestinationID (the zero UUID — Lumiya's `new UUID(0L,
 * 0L)`, the builder's default), a fresh random
 * TransactionID, PacketCount 1, PacketNumber 0, then one
 * ObjectData block carrying the object's LOCAL id.
 *
 * The local id is the current region's: the DeRezObject
 * wire carries the object's LOCAL id, not its full id,
 * and local ids are region-scoped — a tap's local id goes
 * stale on a region crossing, and a delete to a stale id
 * would delete the wrong object. So the send resolves the
 * local id fresh from the live world snapshot
 * (`viewerSession.snapshotProvider`, the frame loop's own
 * source) by the object's full id at send time, and
 * refuses with "OBJECT GONE" when the snapshot no longer
 * carries it — the object left the region, or the wearer
 * crossed since the tap — sending nothing. The buy's and
 * the take's rule, shared: the activity owns the
 * resolution, the connect owns only the send.
 *
 * The confirmation is the object leaving the world: the
 * grid sends no reply for a delete (there is no
 * TransactionInfo to match, the buy's way), so the frame
 * tick watches the live snapshot — the sim derezzes the
 * object, its KillObject drops the id from the snapshot,
 * and the tick confirms "DELETED <name>". A crossing drops
 * the pending delete silently: the new region's snapshot
 * never carries the old region's id, so confirming there
 * would read a move as a delete, and the delete's fate in
 * the old region is unknowable from here — the wearer taps
 * DELETE again there if the object still stands. A
 * disconnect drops it the same way: a stale snapshot
 * confirms nothing. One delete is in flight at a time —
 * the confirmation match needs it — and a delete in flight
 * does not block a buy or a gift: the delete confirms on
 * the snapshot, the others on their replies, so they cannot
 * confuse each other. A take in flight on the same object
 * at the same time is the one edge the tick cannot tell
 * apart: both confirm on the same snapshot drop, because
 * the grid sends no per-action reply — the wearer sees
 * both lines, and the object is gone either way.
 *
 * The button is a two-tap arm (the delete / remove /
 * leave / buy / take arms' shape): DELETE arms it
 * ("DELETE — TAP AGAIN" on the status line, the button lit
 * and its label carrying "?"), a second tap confirms and
 * sends. BACK, REFRESH, closing the inspector, opening
 * another object's inspector, or a fresh login disarm it —
 * a refresh re-asks the properties, so an armed confirm
 * must not outlive the ownership it was armed on. The arm
 * carries only the object id: there is no price to arm
 * at, and the send resolves the local id at confirm time.
 *
 * The button shows exactly while the wearer owns the
 * object (`entry.ownerId == selfId`) — the take's rule,
 * shared: ownership is the delete rule the grid enforces,
 * and the inspect record carries the owner id, so no new
 * fetch rides it. An object owned by someone else never
 * shows DELETE, however its masks read: deleting what is
 * not ours is not a button that refuses, it is a button
 * that is not there. DELETE rides TAKE's presence — the
 * band only has a slot for it beside TAKE (below): the
 * two share the ownership rule, so DELETE never shows
 * without TAKE beside it, and never competes with TAKE
 * COPY, which is others-only. While DELETE shows the band
 * thirds — REFRESH / TAKE / DELETE — and quarters while
 * PAY shows too — REFRESH / TAKE / DELETE / PAY — the
 * halves of step 95 and the thirds of step 109 and the
 * quarters of step 168, one more step in the same
 * progression: TAKE keeps its slot (the buy slot), DELETE
 * takes the slot PAY takes when TAKE shows alone, and PAY
 * moves to the fourth quarter when all three show.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The DeRezObject destination for deleting into the trash (Lumiya's DRD_TRASH). */
const val DELETE_DESTINATION: Int = 6

/**
 * True exactly while [entry] carries an object the wearer
 * owns — the owner id is our own id. A null entry (no
 * record yet, or a failed request) never shows DELETE, and
 * neither does an object owned by someone else, however
 * its masks read. The take's rule, shared: DELETE and
 * TAKE stand or fall on the same ownership.
 */
fun deleteVisible(entry: ObjectInspectEntry?, selfId: UUID?): Boolean =
    entry != null && selfId != null && entry.ownerId == selfId

/**
 * The DELETE button's label — "DELETE", or "DELETE?"
 * while the arm is pending (the take's label rule: the
 * label never promises a tap the arm will not make).
 */
fun deleteLabel(pending: Boolean): String = if (pending) "DELETE?" else "DELETE"

/** What a tap on the DELETE button means while the delete arm is considered. */
sealed interface ObjectDeleteTap {
    /** The arm is off — the tap is not a delete tap; unreachable while DELETE shows, kept for the arm's shape. */
    object NotArmed : ObjectDeleteTap
    /** First tap on this object — it is now pending; a second tap on it confirms. */
    data class FirstTap(val objectId: UUID) : ObjectDeleteTap
    /** Second tap on the pending object — the activity sends the delete for it. */
    data class Confirm(val objectId: UUID) : ObjectDeleteTap
}

/**
 * The delete arm: whether DELETE is latched, and which
 * object id — if any — is waiting for its confirming
 * second tap. An immutable value; [EMPTY] is disarmed with
 * nothing pending, the fresh-login state. The DELETE
 * button arms and pends in one tap (there is no separate
 * latch button, unlike the friends list's REMOVE): a first
 * tap arms it, a second tap on the same object confirms,
 * a tap on a different object re-targets it. The take
 * arm's shape, shared: the two actions are one family
 * (one wire, two destinations), so their arms match.
 */
data class ObjectDeleteArm(
    val armed: Boolean = false,
    val pendingId: UUID? = null,
) {
    companion object {
        val EMPTY: ObjectDeleteArm = ObjectDeleteArm()
    }

    /** Drop the arm outright — closing the view, a fresh login, a refresh, a sent delete. */
    fun disarm(): ObjectDeleteArm = EMPTY

    /** Clear only the pending mark — BACK, or leaving the view. The arm itself stands. */
    fun clearPending(): ObjectDeleteArm = copy(pendingId = null)

    /**
     * One tap on the DELETE button: disarmed arms it and
     * pends this object; the pending object confirms on
     * its second tap; any other object becomes the pending
     * one.
     */
    fun tap(objectId: UUID): Pair<ObjectDeleteArm, ObjectDeleteTap> =
        when {
            !armed -> copy(armed = true, pendingId = objectId) to
                ObjectDeleteTap.FirstTap(objectId)
            pendingId == objectId -> copy(armed = true, pendingId = objectId) to
                ObjectDeleteTap.Confirm(objectId)
            else -> copy(armed = true, pendingId = objectId) to
                ObjectDeleteTap.FirstTap(objectId)
        }
}

/**
 * One delete in flight — the object, the name as the wearer
 * saw it when they confirmed (the confirmation line's name
 * source — the inspector cache may have moved on by the
 * time the snapshot drops the id), and the region handle
 * the send went out in (the crossing guard: a new region's
 * snapshot never carries the old region's id). The take's
 * record, shared in shape.
 */
data class PendingDelete(
    val objectId: UUID,
    val name: String,
    val regionHandle: Long,
) {
    // The deleted object's name never rides a toString
    // (M6 step 513).
    override fun toString(): String =
        "PendingDelete(objectId=$objectId, " +
            "name=<redacted>, " +
            "regionHandle=$regionHandle)"
}

/** What one delete notice means on the flat status line, if anything. */
sealed interface DeleteNotice {
    /** No delete notice stands — the line reads "". */
    data object None : DeleteNotice
    /** Our delete confirmed: the object left the world snapshot. */
    data class Confirmed(val name: String) : DeleteNotice {
        // The deleted object's name never rides
        // a toString (M6 step 513).
        override fun toString(): String =
            "Confirmed(name=<redacted>)"
    }
}

/**
 * The flat status line's text for a classified delete
 * notice — null when there is none to show. The
 * confirmation names the object the wearer deleted (a
 * blank name reads "OBJECT", never a blank line).
 */
fun deleteNoticeLine(notice: DeleteNotice): String? = when (notice) {
    is DeleteNotice.Confirmed -> "DELETED ${notice.name.ifBlank { "OBJECT" }}"
    DeleteNotice.None -> null
}

/** What one frame tick means for a pending delete, if anything. */
enum class DeleteTickOutcome {
    /** No delete is pending, or the object still stands — nothing changes. */
    None,
    /** The object left the snapshot in the same region, still connected — the delete confirmed. */
    Confirmed,
    /** The region changed, or the connection dropped — the pending delete is dropped, never confirmed. */
    Dropped,
}

/**
 * What this frame means for the [pending] delete. The
 * snapshot carries the object while it still stands in
 * the world; the sim's derez drops it, and the drop is
 * the confirmation — but only while still connected in
 * the region the send went out in. A region change or a
 * dropped connection drops the pending delete instead: the
 * new region's snapshot never carries the old id, and a
 * stale snapshot confirms nothing. The take tick's shape,
 * shared: the two derez actions confirm the same way.
 */
fun deleteTickOutcome(
    pending: PendingDelete?,
    snapshotHasObject: Boolean,
    connected: Boolean,
    regionMatches: Boolean,
): DeleteTickOutcome {
    if (pending == null) return DeleteTickOutcome.None
    if (!connected || !regionMatches) return DeleteTickOutcome.Dropped
    if (!snapshotHasObject) return DeleteTickOutcome.Confirmed
    return DeleteTickOutcome.None
}
