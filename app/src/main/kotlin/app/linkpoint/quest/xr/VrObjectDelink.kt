package app.linkpoint.quest.xr

import app.linkpoint.core.scene.SimObject
import java.util.UUID

/**
 * M6 parity, step 370 — delink our own linked
 * object from VR (docs/M6-OBJECT-DELINK.md).
 *
 * Pure Kotlin, no Android imports: the vendored
 * trunk `Messages.objectDelink` (ObjectDelink,
 * Low 116) sat with no caller in this shell.
 * Survey of the 34 never-called builders dropped
 * the rest for this step: sale/parcel money
 * (objectSaleInfo, parcelBuy/Deed/Reclaim),
 * guessed-flag writes (objectFlagUpdate — the
 * shell caches none of its four current flags,
 * objectExtraParams, objectShape, objectImage),
 * destructive-without-surface (objectDelete —
 * DELETE already rides DeRezObject; pickDelete /
 * pickInfoUpdate — no picks surface stands),
 * unclear/no-reply semantics (agentDataUpdate-
 * Request — no AgentDataUpdate decode stands;
 * muteListUpdate/useCachedMuteList — the fetch
 * already seeds; abortXfer/sendXferPacket — the
 * download side, no upload surface), and
 * build/rez/land/estate-owner surfaces this
 * shell does not have. No new wire, no trunk
 * change, no SEAM entry.
 *
 * Own linked roots only: DELINK shows exactly
 * while the wearer owns the object and the live
 * snapshot proves it is a linkset root with at
 * least one child — an unlinked prim, a child
 * prim, or another's object never draws it.
 * The send carries every linkset member's local
 * id, root first ([delinkLocalIds], the scene
 * store's members discipline), resolved fresh
 * from the snapshot at confirm. Two taps, the
 * duplicate discipline: first arms naming the
 * prim count, second re-checks ownership and
 * linkedness and sends send-first; the status
 * reads DELINK SENT, never DELINKED — the grid
 * arbitrates, and no local echo is drawn: the
 * prims arrive as separate snapshot objects.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until
 * a real Quest runs it.
 */

/** Most prims one ObjectDelink carries (the builder's u8 count). */
const val DELINK_MAX_PRIMS: Int = 255

/**
 * Every local id in [objectId]'s linkset, root
 * first, or empty when the snapshot does not
 * carry it as a root (parentId 0) — a child
 * prim's unlink is not this button's claim.
 * Descendants walk parentId breadth-first to
 * depth 8, the scene store's members rule.
 */
fun delinkLocalIds(objects: List<SimObject>, objectId: UUID): List<Long> {
    val root = objects.firstOrNull { it.fullId == objectId } ?: return emptyList()
    if (root.parentId != 0L) return emptyList()
    val out = ArrayList<Long>()
    out += root.localId
    var frontier = listOf(root.localId)
    var depth = 0
    while (frontier.isNotEmpty() && depth++ <= 8) {
        val next = ArrayList<Long>()
        for (o in objects) if (o.parentId in frontier) {
            out += o.localId
            next += o.localId
        }
        frontier = next
    }
    return out
}

/** True exactly while [entry] is ours and its linkset holds 2..255 prims. */
fun delinkVisible(entry: ObjectInspectEntry?, selfId: UUID?, linksetSize: Int): Boolean =
    entry != null && selfId != null && entry.ownerId == selfId &&
        linksetSize in 2..DELINK_MAX_PRIMS

/**
 * Why delinking must refuse, or null when it may
 * arm/send, in field order: no record, own id
 * unknown, not ours, object gone from the
 * snapshot ([linksetSize] null), not linked
 * (fewer than two prims), or too many prims for
 * one send. Checked at arm and again at confirm.
 */
fun delinkRefusal(entry: ObjectInspectEntry?, selfId: UUID?, linksetSize: Int?): String? = when {
    entry == null -> "NO OBJECT YET"
    selfId == null -> "OWN ID UNKNOWN"
    entry.ownerId != selfId -> "NOT YOUR OBJECT"
    linksetSize == null -> "OBJECT GONE"
    linksetSize < 2 -> "NOT LINKED"
    linksetSize > DELINK_MAX_PRIMS -> "TOO MANY PRIMS"
    else -> null
}

/** What a tap on DELINK means while the arm is considered. */
sealed interface ObjectDelinkTap {
    object NotArmed : ObjectDelinkTap
    data class FirstTap(val objectId: UUID) : ObjectDelinkTap
    data class Confirm(val objectId: UUID) : ObjectDelinkTap
}

/**
 * The delink arm, the duplicate arm's shape:
 * first tap arms and pends this object, second
 * on the same object confirms, another object
 * re-targets. BACK, REFRESH, closing the
 * inspector, opening another object, panel
 * close or a fresh login disarm it.
 */
data class ObjectDelinkArm(
    val armed: Boolean = false,
    val pendingId: UUID? = null,
) {
    companion object {
        val EMPTY: ObjectDelinkArm = ObjectDelinkArm()
    }

    fun disarm(): ObjectDelinkArm = EMPTY

    fun clearPending(): ObjectDelinkArm = copy(pendingId = null)

    fun tap(objectId: UUID): Pair<ObjectDelinkArm, ObjectDelinkTap> =
        when {
            !armed -> copy(armed = true, pendingId = objectId) to
                ObjectDelinkTap.FirstTap(objectId)
            pendingId == objectId -> copy(armed = true, pendingId = objectId) to
                ObjectDelinkTap.Confirm(objectId)
            else -> copy(armed = true, pendingId = objectId) to
                ObjectDelinkTap.FirstTap(objectId)
        }
}

/** The first tap's status: what the second tap will do, prim count named. */
fun delinkArmLine(primCount: Int): String = "TAP AGAIN - UNLINK $primCount PRIMS"

/** The sent status: sent, never delinked — the grid decides. */
const val DELINK_SENT_LINE: String = "DELINK SENT - GRID DECIDES"
