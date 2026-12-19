package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 170 — return an object to its owner from
 * the inspector (docs/M6-OBJECT-RETURN.md).
 *
 * The inspector could buy an object (step 95), pay one
 * (step 109), take the wearer's own objects (step 167),
 * take a copy of another's (step 168) and delete the
 * wearer's own (step 169), but an object someone else left
 * on the wearer's land had no action at all — a stray build
 * could only be hidden for the session (step 150) or left
 * where it stood. This step closes it: the inspector gains
 * a RETURN button for an object the wearer does not own,
 * sending the grid's DeRezObject with the return-to-owner
 * destination, and the object's leaving the world snapshot
 * confirms it — the same confirmation the take and the
 * delete ride, because the grid sends no reply for a derez.
 *
 * The wire is the trunk's already-vendored `Messages
 * .deRezObject` (reliable DeRezObject, Low 291) — the same
 * builder step 167 verified field-for-field against
 * Lumiya's `SLAgentCircuit.DerezObject`: AgentData
 * AgentID / SessionID / GroupID (the active group, zero
 * when none — the buy's rule), then Destination (the
 * return code below), DestinationID (the zero UUID —
 * Lumiya's `new UUID(0L, 0L)`, the builder's default), a
 * fresh random TransactionID, PacketCount 1, PacketNumber
 * 0, then one ObjectData block carrying the object's LOCAL
 * id. No trunk file changed, so no SEAM entry is owed.
 * Lumiya's `EDeRezDestination` enum pins the code:
 * DRD_RETURN_TO_OWNER is 9 — not the take code (4), not
 * the trash code (6). Return is NOT one of Lumiya's derez
 * dialog actions (its `ObjectDerezDialog$DerezAction`
 * carries only Take, TakeCopy and Delete — step 169
 * closed that family); the return destination rides the
 * same enum the dialog's actions ride, and the stock
 * viewer's pie-menu Return is the feature's home. The
 * enum's full table is 0 save, 1 acquire, 2 task
 * inventory, 3 attachment, 4 take, 5 god inventory, 6
 * trash, 7 attachment-to-inventory, 8 attachment-exists,
 * 9 return to owner, 10 return to last owner (god/estate
 * only — never this shell's button).
 *
 * The local id is the current region's: the DeRezObject
 * wire carries the object's LOCAL id, not its full id,
 * and local ids are region-scoped — a tap's local id goes
 * stale on a region crossing, and a return to a stale id
 * would return the wrong object. So the send resolves the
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
 * grid sends no reply for a return (there is no
 * TransactionInfo to match, the buy's way), so the frame
 * tick watches the live snapshot — the sim returns the
 * object to its owner's inventory, its KillObject drops
 * the id from the snapshot, and the drop is the
 * confirmation. A crossing drops the pending return
 * silently: the new region's snapshot never carries the
 * old region's id, so confirming there would read a move
 * as a return, and the return's fate in the old region is
 * unknowable from here — the wearer taps RETURN again
 * there if the object still stands. A disconnect drops it
 * the same way: a stale snapshot confirms nothing. One
 * return is in flight at a time — the confirmation match
 * needs it — and a return in flight does not block a buy
 * or a gift: the return confirms on the snapshot, the
 * others on their replies, so they cannot confuse each
 * other. A take or a delete in flight on the same object
 * at the same time cannot happen: take and delete are
 * own-only, return is others-only, so the visibility
 * rules keep them apart. A take copy in flight does not
 * exist — the copy is fire-and-forget — and a copy
 * leaves the original standing, so it cannot confuse the
 * tick either.
 *
 * The one return the take/delete confirmation cannot
 * cover is a refused one: the grid enforces return rights
 * (land owner, group, estate — the shell carries no wire
 * for them and cannot see them), so a return of an object
 * the wearer has no right to return is refused silently,
 * and the object stands. A pending return the snapshot
 * never drops would otherwise read "RETURNING..." until
 * a crossing or a disconnect. So the pending return ages
 * out: past RETURN_TIMEOUT_MS (15 s — the search and
 * teleport timeouts' number; a derez lands within one
 * 500 ms sync interval when it lands at all) the tick
 * drops it with "RETURN UNCONFIRMED" — unconfirmed,
 * never "failed": the shell cannot tell a refused return
 * from a slow sim, only that nothing left the world in
 * fifteen seconds. The wearer re-taps if the object
 * still stands.
 *
 * The button is a two-tap arm (the delete / remove /
 * leave / buy / take arms' shape): RETURN arms it
 * ("RETURN — TAP AGAIN" on the status line, the button lit
 * and its label carrying "?"), a second tap confirms and
 * sends. BACK, REFRESH, closing the inspector, opening
 * another object's inspector, or a fresh login disarm it —
 * a refresh re-asks the properties, so an armed confirm
 * must not outlive the ownership it was armed on. The arm
 * carries only the object id: there is no price to arm
 * at, and the send resolves the local id at confirm time.
 *
 * The button shows exactly while the wearer does not own
 * the object (`entry.ownerId != selfId`) — the take's
 * rule, mirrored: ownership is the return rule the grid
 * enforces the other way, and the inspect record carries
 * the owner id, so no new fetch rides it. An object the
 * wearer owns never shows RETURN, however its masks
 * read: returning what is ours is TAKE (or DELETE), not
 * a button that refuses — it is a button that is not
 * there. RETURN never shows with TAKE or DELETE, which
 * are own-only. It shows beside TAKE COPY whenever the
 * object is another's: the two are different endings for
 * the same object — a free copy into our inventory, or
 * the original back to its owner's — and hiding either
 * would lose one.
 *
 * The button lives in the title row, left of HIDE — the
 * step-150 precedent: the band below is full (REFRESH /
 * BUY / TAKE COPY / PAY quarters while all four show),
 * and a fifth would squeeze "TAKE COPY?" past its 180 px
 * label width, so the return lives where the hide lives,
 * beside the centred title, never over it (the title,
 * "OBJECT", ends well left of it). The band never moves
 * for it: no existing rect changes, and RETURN draws
 * only while a record stands.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The DeRezObject destination for returning to the owner (Lumiya's DRD_RETURN_TO_OWNER). */
const val RETURN_DESTINATION: Int = 9

/** How long a pending return waits for the snapshot drop before it ages out, unconfirmed (15 s). */
const val RETURN_TIMEOUT_MS: Long = 15_000L

/**
 * True exactly while [entry] carries an object the wearer
 * does not own — the owner id is not our own id. A null
 * entry (no record yet, or a failed request) never shows
 * RETURN, and neither does an object the wearer owns,
 * however its masks read. The take's rule, mirrored:
 * RETURN and TAKE/DELETE never show together — ownership
 * decides between them.
 */
fun returnVisible(entry: ObjectInspectEntry?, selfId: UUID?): Boolean =
    entry != null && selfId != null && entry.ownerId != selfId

/**
 * The RETURN button's label — "RETURN", or "RETURN?"
 * while the arm is pending (the take's label rule: the
 * label never promises a tap the arm will not make).
 */
fun returnLabel(pending: Boolean): String = if (pending) "RETURN?" else "RETURN"

/** What a tap on the RETURN button means while the return arm is considered. */
sealed interface ObjectReturnTap {
    /** The arm is off — the tap is not a return tap; unreachable while RETURN shows, kept for the arm's shape. */
    object NotArmed : ObjectReturnTap
    /** First tap on this object — it is now pending; a second tap on it confirms. */
    data class FirstTap(val objectId: UUID) : ObjectReturnTap
    /** Second tap on the pending object — the activity sends the return for it. */
    data class Confirm(val objectId: UUID) : ObjectReturnTap
}

/**
 * The return arm: whether RETURN is latched, and which
 * object id — if any — is waiting for its confirming
 * second tap. An immutable value; [EMPTY] is disarmed with
 * nothing pending, the fresh-login state. The RETURN
 * button arms and pends in one tap (there is no separate
 * latch button, unlike the friends list's REMOVE): a first
 * tap arms it, a second tap on the same object confirms,
 * a tap on a different object re-targets it. The take
 * arm's shape, shared: the two actions are one family
 * (one wire, two destinations), so their arms match.
 */
data class ObjectReturnArm(
    val armed: Boolean = false,
    val pendingId: UUID? = null,
) {
    companion object {
        val EMPTY: ObjectReturnArm = ObjectReturnArm()
    }

    /** Drop the arm outright — closing the view, a fresh login, a refresh, a sent return. */
    fun disarm(): ObjectReturnArm = EMPTY

    /** Clear only the pending mark — BACK, or leaving the view. The arm itself stands. */
    fun clearPending(): ObjectReturnArm = copy(pendingId = null)

    /**
     * One tap on the RETURN button: disarmed arms it and
     * pends this object; the pending object confirms on
     * its second tap; any other object becomes the pending
     * one.
     */
    fun tap(objectId: UUID): Pair<ObjectReturnArm, ObjectReturnTap> =
        when {
            !armed -> copy(armed = true, pendingId = objectId) to
                ObjectReturnTap.FirstTap(objectId)
            pendingId == objectId -> copy(armed = true, pendingId = objectId) to
                ObjectReturnTap.Confirm(objectId)
            else -> copy(armed = true, pendingId = objectId) to
                ObjectReturnTap.FirstTap(objectId)
        }
}

/**
 * One return in flight — the object, the name as the wearer
 * saw it when they confirmed (the confirmation line's name
 * source — the inspector cache may have moved on by the
 * time the snapshot drops the id), the region handle the
 * send went out in (the crossing guard: a new region's
 * snapshot never carries the old region's id), and the
 * send time in milliseconds (the timeout's clock: a
 * refused return ages out past RETURN_TIMEOUT_MS). The
 * take's record, shared in shape, plus the clock the
 * refused return needs.
 */
data class PendingReturn(
    val objectId: UUID,
    val name: String,
    val regionHandle: Long,
    val sentAtMs: Long,
) {
    // The returned object's name never rides a toString
    // (M6 step 513).
    override fun toString(): String =
        "PendingReturn(objectId=$objectId, " +
            "name=<redacted>, " +
            "regionHandle=$regionHandle, " +
            "sentAtMs=$sentAtMs)"
}

/** What one return notice means on the flat status line, if anything. */
sealed interface ReturnNotice {
    /** No return notice stands — the line reads "". */
    data object None : ReturnNotice
    /** Our return confirmed: the object left the world snapshot. */
    data class Confirmed(val name: String) : ReturnNotice {
        // The returned object's name never rides
        // a toString (M6 step 513).
        override fun toString(): String =
            "Confirmed(name=<redacted>)"
    }
    /** Our return aged out with the object still standing — refused, or a slow sim; never a failure claim. */
    data object TimedOut : ReturnNotice
}

/**
 * The flat status line's text for a classified return
 * notice — null when there is none to show. The
 * confirmation names the object the wearer returned (a
 * blank name reads "OBJECT", never a blank line); the
 * timeout names nothing — the wearer sees which object
 * is open in the inspector.
 */
fun returnNoticeLine(notice: ReturnNotice): String? = when (notice) {
    is ReturnNotice.Confirmed -> "RETURNED ${notice.name.ifBlank { "OBJECT" }}"
    ReturnNotice.TimedOut -> "RETURN UNCONFIRMED"
    ReturnNotice.None -> null
}

/** What one frame tick means for a pending return, if anything. */
enum class ReturnTickOutcome {
    /** No return is pending, or the object still stands inside its window — nothing changes. */
    None,
    /** The object left the snapshot in the same region, still connected — the return confirmed. */
    Confirmed,
    /** The region changed, or the connection dropped — the pending return is dropped, never confirmed. */
    Dropped,
    /** The window ran out with the object still standing — the pending return is dropped, unconfirmed. */
    TimedOut,
}

/**
 * What this frame means for the [pending] return, at
 * [nowMs]. The snapshot carries the object while it still
 * stands in the world; the sim's return drops it, and the
 * drop is the confirmation — but only while still
 * connected in the region the send went out in. A region
 * change or a dropped connection drops the pending return
 * instead: the new region's snapshot never carries the old
 * id, and a stale snapshot confirms nothing. Past
 * RETURN_TIMEOUT_MS with the object still standing, the
 * pending return ages out as TimedOut: the grid refused
 * it (return rights are the grid's to enforce, and the
 * shell cannot see them), or the sim is slow — the shell
 * claims nothing either way. A drop observed on the same
 * frame the window runs out still confirms: the sim did
 * return it. The take tick's shape, shared, plus the
 * clock the refused return needs.
 */
fun returnTickOutcome(
    pending: PendingReturn?,
    snapshotHasObject: Boolean,
    connected: Boolean,
    regionMatches: Boolean,
    nowMs: Long,
): ReturnTickOutcome {
    if (pending == null) return ReturnTickOutcome.None
    if (!connected || !regionMatches) return ReturnTickOutcome.Dropped
    if (!snapshotHasObject) return ReturnTickOutcome.Confirmed
    if (nowMs - pending.sentAtMs >= RETURN_TIMEOUT_MS) return ReturnTickOutcome.TimedOut
    return ReturnTickOutcome.None
}
