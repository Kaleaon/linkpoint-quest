package app.linkpoint.quest.xr

import app.linkpoint.core.scene.Vec3
import java.util.UUID

/**
 * M6 parity, step 366 — duplicate our own object
 * from VR (docs/M6-OBJECT-DUPLICATE.md).
 *
 * Pure Kotlin, no Android imports: the vendored
 * trunk `Messages.objectDuplicate`
 * (ObjectDuplicate, Low 90) sat with no caller in
 * this shell — and no caller in the trunk or base
 * trees either; the builder was vendored whole and
 * never wired. The wearer could take, take-copy,
 * delete and return an inspected object, but
 * could not duplicate one in-world, the flat
 * viewer's Duplicate. No new wire, no trunk
 * change, no SEAM entry.
 *
 * Own objects only: the button shows exactly
 * while the wearer owns the object — the take's
 * rule, shared — in the title-row slot RETURN
 * takes for another's object, so the two never
 * compete and no band rect moves. The copy lands
 * one metre east of the original
 * ([DUPLICATE_OFFSET]): a fixed, named offset the
 * arm line states before the confirm, never a
 * silent guess at where the copy went. Two taps,
 * the removal discipline: the first arms (the
 * button lit, the status naming the offset), the
 * second re-checks ownership against the standing
 * record and sends send-first; the status reads
 * DUPLICATE SENT, never DUPLICATED — the grid
 * arbitrates copy permission and parcel rights,
 * and no local echo is drawn. There is no
 * in-flight record: the grid sends no reply and
 * the copy arrives as a new object in the
 * snapshot, which the world sync draws on its
 * own.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** Where the copy lands: one metre east (+X) of the original, named on the arm line. */
val DUPLICATE_OFFSET: Vec3 = Vec3(1f, 0f, 0f)

/**
 * True exactly while [entry] carries an object
 * the wearer owns — the take's rule, shared. A
 * null entry (no record yet, or a failed request)
 * never shows DUPLICATE, and neither does
 * another's object, however its masks read:
 * duplicating what is not ours is not a button
 * that refuses — it is a button that is not
 * there. DUPLICATE and RETURN never show
 * together — ownership decides between them, and
 * they share the title-row slot.
 */
fun duplicateVisible(entry: ObjectInspectEntry?, selfId: UUID?): Boolean =
    entry != null && selfId != null && entry.ownerId == selfId

/**
 * Why duplicating must refuse, or null when it
 * may arm/send, in field order: no record stands
 * yet, our own id is unknown, or the object is
 * not ours. Checked at arm time and again at
 * confirm, so an ownership change under a
 * standing arm refuses instead of sending.
 */
fun duplicateRefusal(entry: ObjectInspectEntry?, selfId: UUID?): String? = when {
    entry == null -> "NO OBJECT YET"
    selfId == null -> "OWN ID UNKNOWN"
    entry.ownerId != selfId -> "NOT YOUR OBJECT"
    else -> null
}

/** What a tap on the DUPLICATE button means while the duplicate arm is considered. */
sealed interface ObjectDuplicateTap {
    /** The arm is off — the tap is not a duplicate tap; unreachable while DUPLICATE shows, kept for the arm's shape. */
    object NotArmed : ObjectDuplicateTap
    /** First tap on this object — it is now pending; a second tap on it confirms. */
    data class FirstTap(val objectId: UUID) : ObjectDuplicateTap
    /** Second tap on the pending object — the activity sends the duplicate for it. */
    data class Confirm(val objectId: UUID) : ObjectDuplicateTap
}

/**
 * The duplicate arm: whether DUPLICATE is
 * latched, and which object id — if any — is
 * waiting for its confirming second tap. An
 * immutable value; [EMPTY] is disarmed with
 * nothing pending, the fresh-login state. The
 * return arm's shape, shared: a first tap arms
 * it and pends this object, a second tap on the
 * same object confirms, a tap on a different
 * object re-targets it. BACK, REFRESH, closing
 * the inspector, opening another object, or a
 * fresh login disarm it — a refresh re-asks the
 * properties, so an armed confirm must not
 * outlive the ownership it was armed on.
 */
data class ObjectDuplicateArm(
    val armed: Boolean = false,
    val pendingId: UUID? = null,
) {
    companion object {
        val EMPTY: ObjectDuplicateArm = ObjectDuplicateArm()
    }

    /** Drop the arm outright — closing the view, a fresh login, a refresh, a sent duplicate. */
    fun disarm(): ObjectDuplicateArm = EMPTY

    /** Clear only the pending mark — BACK, or leaving the view. The arm itself stands. */
    fun clearPending(): ObjectDuplicateArm = copy(pendingId = null)

    /**
     * One tap on the DUPLICATE button: disarmed
     * arms it and pends this object; the pending
     * object confirms on its second tap; any
     * other object becomes the pending one.
     */
    fun tap(objectId: UUID): Pair<ObjectDuplicateArm, ObjectDuplicateTap> =
        when {
            !armed -> copy(armed = true, pendingId = objectId) to
                ObjectDuplicateTap.FirstTap(objectId)
            pendingId == objectId -> copy(armed = true, pendingId = objectId) to
                ObjectDuplicateTap.Confirm(objectId)
            else -> copy(armed = true, pendingId = objectId) to
                ObjectDuplicateTap.FirstTap(objectId)
        }
}

/** The first tap's status: what the second tap will do, offset named whole. */
const val DUPLICATE_ARM_LINE: String =
    "TAP AGAIN - COPY 1M EAST"

/** The sent status: sent, never duplicated — the grid decides. */
const val DUPLICATE_SENT_LINE: String =
    "DUPLICATE SENT - GRID DECIDES"
