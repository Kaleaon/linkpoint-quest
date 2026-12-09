package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 168 — take a copy of an object into
 * inventory from the inspector (docs/M6-OBJECT-TAKE-COPY.md).
 *
 * The inspector could buy an object (step 95), pay one
 * (step 109), and take the wearer's own objects (step 167),
 * but an object someone else built that the wearer is
 * allowed to copy had no action at all — a free chair in a
 * sandbox could only be bought, when the grid lists it, or
 * left where it stood. This step closes it: the inspector
 * gains a TAKE COPY button for an object the wearer does
 * not own whose next-owner mask grants copy + transfer,
 * sending the grid's DeRezObject with the acquire
 * destination — the copy lands in inventory and the
 * original stays where it stands.
 *
 * The wire is the trunk's already-vendored `Messages
 * .deRezObject` (reliable DeRezObject, Low 291) — the same
 * builder step 167 verified field-for-field against
 * Lumiya's `SLAgentCircuit.DerezObject`: AgentData
 * AgentID / SessionID / GroupID (the active group, zero
 * when none — the buy's rule), then Destination (the
 * acquire code below), DestinationID (the zero UUID —
 * Lumiya's `new UUID(0L, 0L)`, the builder's default), a
 * fresh random TransactionID, PacketCount 1, PacketNumber
 * 0, then one ObjectData block carrying the object's LOCAL
 * id. No trunk file changed, so no SEAM entry is owed.
 * Lumiya's `ObjectDerezDialog$DerezAction` pins the code:
 * its TakeCopy action carries DRD_ACQUIRE_TO_AGENT_
 * INVENTORY (1) — not the take code (4) — behind the
 * `derez_confirm_take_copy` question; the two-tap arm here
 * is this shell's confirm. The enum's full table is 0
 * save, 1 acquire, 2 task inventory, 3 attachment, 4 take,
 * 5 god inventory, 6 trash, 7 attachment-to-inventory, 8
 * attachment-exists, 9 return to owner, 10 return to last
 * owner.
 *
 * The local id is the current region's: the DeRezObject
 * wire carries the object's LOCAL id, not its full id,
 * and local ids are region-scoped — a tap's local id goes
 * stale on a region crossing, and a copy to a stale id
 * would copy the wrong object. So the send resolves the
 * local id fresh from the live world snapshot
 * (`viewerSession.snapshotProvider`, the frame loop's own
 * source) by the object's full id at send time, and
 * refuses with "OBJECT GONE" when the snapshot no longer
 * carries it — the object left the region, or the wearer
 * crossed since the tap — sending nothing. The buy's and
 * the take's rule, shared: the activity owns the
 * resolution, the connect owns only the send.
 *
 * There is no confirmation to watch for: the copy leaves
 * the original standing, so the snapshot-drop tick the
 * take rides cannot apply, and the grid sends no reply
 * for a copy (there is no TransactionInfo to match, the
 * buy's way, and no KillObject to watch, the take's
 * way) — the send is the event, the status reads "COPY
 * SENT", and the copy appears in inventory, visible on
 * the next inventory open (the inventory view fetches on
 * demand). No pending record, no frame tick, no notice:
 * a take copy in flight is not a state the shell can
 * observe, so it keeps none. A copy of an object the
 * grid then refuses arrives nowhere — the wearer sees
 * nothing new in inventory, and re-taps.
 *
 * The button is a two-tap arm (the delete / remove /
 * leave / buy / take arms' shape): TAKE COPY arms it
 * ("TAKE COPY — TAP AGAIN" on the status line, the button
 * lit and its label carrying "?"), a second tap confirms
 * and sends. BACK, REFRESH, closing the inspector,
 * opening another object's inspector, or a fresh login
 * disarm it — a refresh re-asks the properties, so an
 * armed confirm must not outlive the mask it was armed
 * on. The arm carries only the object id: there is no
 * price to arm at, and the send resolves the local id at
 * confirm time.
 *
 * The button shows exactly while the wearer does not own
 * the object and the next-owner mask grants both COPY and
 * TRANSFER (`ObjectPermBits.COPY` 0x8000 and
 * `ObjectPermBits.TRANSFER` 0x2000 — the step-81 bits,
 * the SL wiki's table): the next-owner mask is what the
 * next owner may do with the object once it changes
 * hands, and a copy is a change of hands — the same
 * reading the SL viewer's permCopy / permTransfer make.
 * One bit alone never shows it: a copyable object that
 * may not transfer cannot leave its owner's inventory
 * through us, and a transferable object that may not
 * copy would be taken, not copied — and TAKE never shows
 * for an object we do not own. The two take actions are
 * mutually exclusive by the owner check, so the button
 * never competes with TAKE for its slot — and unlike
 * TAKE it takes no other button's slot either: the band
 * quarters while TAKE COPY shows with BUY and PAY, so
 * buying the listed original stays available beside the
 * free copy (a listed ORIGINAL and a free copy are
 * different goods — the band's quarters progression,
 * after the halves of step 95 and the thirds of step
 * 109). A null entry (no record yet, or a failed
 * request) never shows TAKE COPY, and neither does an
 * object owned by someone whose mask withholds either
 * bit, however its sale reads.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The DeRezObject destination for taking a copy into our own inventory (Lumiya's DRD_ACQUIRE_TO_AGENT_INVENTORY). */
const val TAKE_COPY_DESTINATION: Int = 1

/**
 * True exactly while [entry] carries an object the wearer
 * does not own whose next-owner mask grants both COPY and
 * TRANSFER. An owned object never shows TAKE COPY (TAKE
 * is its button), a null entry never shows it, and a mask
 * missing either bit never shows it — one bit alone is
 * not a copyable, transferable object.
 */
fun takeCopyVisible(entry: ObjectInspectEntry?, selfId: UUID?): Boolean =
    entry != null && selfId != null && entry.ownerId != selfId &&
        entry.nextOwnerMask and ObjectPermBits.COPY != 0L &&
        entry.nextOwnerMask and ObjectPermBits.TRANSFER != 0L

/**
 * The TAKE COPY button's label — "TAKE COPY", or
 * "TAKE COPY?" while the arm is pending (the take's
 * label rule: the label never promises a tap the arm
 * will not make).
 */
fun takeCopyLabel(pending: Boolean): String = if (pending) "TAKE COPY?" else "TAKE COPY"

/** What a tap on the TAKE COPY button means while the take-copy arm is considered. */
sealed interface ObjectTakeCopyTap {
    /** The arm is off — the tap is not a take-copy tap; unreachable while TAKE COPY shows, kept for the arm's shape. */
    object NotArmed : ObjectTakeCopyTap
    /** First tap on this object — it is now pending; a second tap on it confirms. */
    data class FirstTap(val objectId: UUID) : ObjectTakeCopyTap
    /** Second tap on the pending object — the activity sends the take copy for it. */
    data class Confirm(val objectId: UUID) : ObjectTakeCopyTap
}

/**
 * The take-copy arm: whether TAKE COPY is latched, and
 * which object id — if any — is waiting for its
 * confirming second tap. An immutable value; [EMPTY] is
 * disarmed with nothing pending, the fresh-login state.
 * The TAKE COPY button arms and pends in one tap (there
 * is no separate latch button, unlike the friends list's
 * REMOVE): a first tap arms it, a second tap on the same
 * object confirms, a tap on a different object re-targets
 * it. The take arm's shape, shared: the two actions are
 * one family (one wire, two destinations), so their arms
 * match.
 */
data class ObjectTakeCopyArm(
    val armed: Boolean = false,
    val pendingId: UUID? = null,
) {
    companion object {
        val EMPTY: ObjectTakeCopyArm = ObjectTakeCopyArm()
    }

    /** Drop the arm outright — closing the view, a fresh login, a refresh, a sent take copy. */
    fun disarm(): ObjectTakeCopyArm = EMPTY

    /** Clear only the pending mark — BACK, or leaving the view. The arm itself stands. */
    fun clearPending(): ObjectTakeCopyArm = copy(pendingId = null)

    /**
     * One tap on the TAKE COPY button: disarmed arms it
     * and pends this object; the pending object confirms
     * on its second tap; any other object becomes the
     * pending one.
     */
    fun tap(objectId: UUID): Pair<ObjectTakeCopyArm, ObjectTakeCopyTap> =
        when {
            !armed -> copy(armed = true, pendingId = objectId) to
                ObjectTakeCopyTap.FirstTap(objectId)
            pendingId == objectId -> copy(armed = true, pendingId = objectId) to
                ObjectTakeCopyTap.Confirm(objectId)
            else -> copy(armed = true, pendingId = objectId) to
                ObjectTakeCopyTap.FirstTap(objectId)
        }
}
