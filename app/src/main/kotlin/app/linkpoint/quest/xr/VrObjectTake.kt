package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 167 — take an object into inventory from
 * the inspector (docs/M6-OBJECT-TAKE.md).
 *
 * The inspector could buy an object (step 95) and pay one
 * (step 109), but the wearer's own objects had no action at
 * all — a chair the wearer built could only be left where
 * it stood, or bought back from themselves for nothing
 * (the buy refuses "CANNOT BUY YOUR OWN", step 95). This
 * step closes it: the inspector gains a TAKE button for an
 * object the wearer owns, sending the grid's DeRezObject
 * with the take destination, and the object's leaving the
 * world snapshot confirms it.
 *
 * The wire is the trunk's already-vendored `Messages
 * .deRezObject` (reliable DeRezObject, Low 291) — verified
 * field-for-field against Lumiya's `SLAgentCircuit
 * .DerezObject` this step: AgentData AgentID / SessionID /
 * GroupID (the active group, zero when none — the buy's
 * rule), then Destination (the take code below),
 * DestinationID (the zero UUID — Lumiya's `new UUID(0L,
 * 0L)`, the builder's default), a fresh random
 * TransactionID, PacketCount 1, PacketNumber 0, then one
 * ObjectData block carrying the object's LOCAL id. No trunk
 * file changed, so no SEAM entry is owed. Lumiya's
 * `EDeRezDestination` enum pins the code: DRD_TAKE_INTO_
 * AGENT_INVENTORY is 4 (0 save, 1 acquire, 2 task
 * inventory, 3 attachment, 5 god inventory, 6 trash, 7
 * attachment-to-inventory, 8 attachment-exists, 9 return
 * to owner, 10 return to last owner) — and Lumiya's
 * `ObjectDerezDialog` sends exactly this destination for
 * its Take action, behind a confirm dialog; the two-tap
 * arm here is this shell's confirm.
 *
 * The local id is the current region's: the DeRezObject
 * wire carries the object's LOCAL id, not its full id,
 * and local ids are region-scoped — a tap's local id goes
 * stale on a region crossing, and a take to a stale id
 * would take the wrong object. So the send resolves the
 * local id fresh from the live world snapshot
 * (`viewerSession.snapshotProvider`, the frame loop's own
 * source) by the object's full id at send time, and
 * refuses with "OBJECT GONE" when the snapshot no longer
 * carries it — the object left the region, or the wearer
 * crossed since the tap — sending nothing. The buy's rule,
 * shared: the activity owns the resolution, the connect
 * owns only the send.
 *
 * The confirmation is the object leaving the world: the
 * grid sends no money reply for a take (there is no
 * TransactionInfo to match, the buy's way), so the frame
 * tick watches the live snapshot — the sim derezzes the
 * object, its KillObject drops the id from the snapshot,
 * and the tick confirms "TAKEN <name>". A crossing drops
 * the pending take silently: the new region's snapshot
 * never carries the old region's id, so confirming there
 * would read a move as a take, and the take's fate in the
 * old region is unknowable from here — the wearer taps
 * TAKE again there if the object still stands. A
 * disconnect drops it the same way: a stale snapshot
 * confirms nothing.
 *
 * The button is a two-tap arm (the delete / remove /
 * leave / buy arms' shape): TAKE arms it ("TAKE — TAP
 * AGAIN" on the status line, the button lit and its label
 * carrying "?"), a second tap confirms and sends. BACK,
 * REFRESH, closing the inspector, opening another
 * object's inspector, or a fresh login disarm it — a
 * refresh re-asks the properties, so an armed confirm
 * must not outlive the ownership it was armed on. The arm
 * carries only the object id: there is no price to arm
 * at, and the send resolves the local id at confirm time.
 * One take is in flight at a time — the confirmation
 * match needs it — and a take in flight does not block a
 * buy or a gift: the take confirms on the snapshot, the
 * others on their replies, so they cannot confuse each
 * other.
 *
 * The button shows exactly while the wearer owns the
 * object (`entry.ownerId == selfId`) — ownership is the
 * take rule the grid enforces, and the inspect record
 * carries the owner id, so no new fetch rides it. An
 * object owned by someone else never shows TAKE, however
 * its next-owner mask reads: taking what is not ours is
 * not a button that refuses, it is a button that is not
 * there. Take Copy — taking a copy of a copyable,
 * transferable object we do not own — is a later chunk:
 * it reads the next-owner mask's copy + transfer bits,
 * and this step does not claim them. While TAKE shows it
 * takes BUY's rect (the inspector band's buy slot) and
 * BUY hides — buying our own object is refused anyway
 * ("CANNOT BUY YOUR OWN"), so hiding BUY loses nothing,
 * and the SALE row still names the listing's price.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The DeRezObject destination for taking into our own inventory (Lumiya's DRD_TAKE_INTO_AGENT_INVENTORY). */
const val TAKE_DESTINATION: Int = 4

/**
 * True exactly while [entry] carries an object the wearer
 * owns — the owner id is our own id. A null entry (no
 * record yet, or a failed request) never shows TAKE, and
 * neither does an object owned by someone else, however
 * its masks read.
 */
fun takeVisible(entry: ObjectInspectEntry?, selfId: UUID?): Boolean =
    entry != null && selfId != null && entry.ownerId == selfId

/**
 * The TAKE button's label — "TAKE", or "TAKE?" while the
 * arm is pending (the buy's label rule: the label never
 * promises a tap the arm will not make).
 */
fun takeLabel(pending: Boolean): String = if (pending) "TAKE?" else "TAKE"

/** What a tap on the TAKE button means while the take arm is considered. */
sealed interface ObjectTakeTap {
    /** The arm is off — the tap is not a take tap; unreachable while TAKE shows, kept for the arm's shape. */
    object NotArmed : ObjectTakeTap
    /** First tap on this object — it is now pending; a second tap on it confirms. */
    data class FirstTap(val objectId: UUID) : ObjectTakeTap
    /** Second tap on the pending object — the activity sends the take for it. */
    data class Confirm(val objectId: UUID) : ObjectTakeTap
}

/**
 * The take arm: whether TAKE is latched, and which object
 * id — if any — is waiting for its confirming second tap.
 * An immutable value; [EMPTY] is disarmed with nothing
 * pending, the fresh-login state. The TAKE button arms and
 * pends in one tap (there is no separate latch button,
 * unlike the friends list's REMOVE): a first tap arms it,
 * a second tap on the same object confirms, a tap on a
 * different object re-targets it.
 */
data class ObjectTakeArm(
    val armed: Boolean = false,
    val pendingId: UUID? = null,
) {
    companion object {
        val EMPTY: ObjectTakeArm = ObjectTakeArm()
    }

    /** Drop the arm outright — closing the view, a fresh login, a refresh, a sent take. */
    fun disarm(): ObjectTakeArm = EMPTY

    /** Clear only the pending mark — BACK, or leaving the view. The arm itself stands. */
    fun clearPending(): ObjectTakeArm = copy(pendingId = null)

    /**
     * One tap on the TAKE button: disarmed arms it and
     * pends this object; the pending object confirms on
     * its second tap; any other object becomes the pending
     * one.
     */
    fun tap(objectId: UUID): Pair<ObjectTakeArm, ObjectTakeTap> =
        when {
            !armed -> copy(armed = true, pendingId = objectId) to
                ObjectTakeTap.FirstTap(objectId)
            pendingId == objectId -> copy(armed = true, pendingId = objectId) to
                ObjectTakeTap.Confirm(objectId)
            else -> copy(armed = true, pendingId = objectId) to
                ObjectTakeTap.FirstTap(objectId)
        }
}

/**
 * One take in flight — the object, the name as the wearer
 * saw it when they confirmed (the confirmation line's name
 * source — the inspector cache may have moved on by the
 * time the snapshot drops the id), and the region handle
 * the send went out in (the crossing guard: a new region's
 * snapshot never carries the old region's id).
 */
data class PendingTake(
    val objectId: UUID,
    val name: String,
    val regionHandle: Long,
) {
    // The taken object's name never rides a toString
    // (M6 step 513).
    override fun toString(): String =
        "PendingTake(objectId=$objectId, " +
            "name=<redacted>, " +
            "regionHandle=$regionHandle)"
}

/** What one take notice means on the flat status line, if anything. */
sealed interface TakeNotice {
    /** No take notice stands — the line reads "". */
    data object None : TakeNotice
    /** Our take confirmed: the object left the world snapshot. */
    data class Confirmed(val name: String) : TakeNotice {
        // The taken object's name never rides
        // a toString (M6 step 513).
        override fun toString(): String =
            "Confirmed(name=<redacted>)"
    }
}

/**
 * The flat status line's text for a classified take notice
 * — null when there is none to show. The confirmation
 * names the object the wearer took (a blank name reads
 * "OBJECT", never a blank line).
 */
fun takeNoticeLine(notice: TakeNotice): String? = when (notice) {
    is TakeNotice.Confirmed -> "TAKEN ${notice.name.ifBlank { "OBJECT" }}"
    TakeNotice.None -> null
}

/** What one frame tick means for a pending take, if anything. */
enum class TakeTickOutcome {
    /** No take is pending, or the object still stands — nothing changes. */
    None,
    /** The object left the snapshot in the same region, still connected — the take confirmed. */
    Confirmed,
    /** The region changed, or the connection dropped — the pending take is dropped, never confirmed. */
    Dropped,
}

/**
 * What this frame means for the [pending] take. The
 * snapshot carries the object while it still stands in
 * the world; the sim's derez drops it, and the drop is
 * the confirmation — but only while still connected in
 * the region the send went out in. A region change or a
 * dropped connection drops the pending take instead: the
 * new region's snapshot never carries the old id, and a
 * stale snapshot confirms nothing.
 */
fun takeTickOutcome(
    pending: PendingTake?,
    snapshotHasObject: Boolean,
    connected: Boolean,
    regionMatches: Boolean,
): TakeTickOutcome {
    if (pending == null) return TakeTickOutcome.None
    if (!connected || !regionMatches) return TakeTickOutcome.Dropped
    if (!snapshotHasObject) return TakeTickOutcome.Confirmed
    return TakeTickOutcome.None
}
