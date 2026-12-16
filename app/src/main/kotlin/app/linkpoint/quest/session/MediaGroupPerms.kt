package app.linkpoint.quest.session

import app.linkpoint.core.scene.ObjectMediaPlayback
import app.linkpoint.core.scene.SimObject
import java.util.UUID

/**
 * Media group perms (M6 step 408 —
 * docs/M6-MEDIA-GROUP-PERMS.md): the pure half
 * of feeding real group membership into the
 * media navigate / control / click decisions
 * (steps 406/407 passed `isGroupMember=false`
 * for want of data).
 *
 * The data now stands: the object's group id
 * arrives via ObjectPropertiesFamily /
 * ObjectProperties into [SimObject.groupId]
 * (ObjectUpdate carries none — the compressed
 * form carries the owner only), and the
 * wearer's group ids arrive via
 * AgentGroupDataUpdate into the session.
 * Membership is the plain join of the two;
 * an unknown group id is not membership —
 * that can only refuse a group-only action,
 * never allow one the perms forbid.
 */

/** True when [objectGroupId] is one of the wearer's groups. */
fun mediaGroupMember(
    objectGroupId: UUID?,
    agentGroupIds: Set<UUID>,
): Boolean =
    objectGroupId != null && objectGroupId in agentGroupIds

/**
 * True when asking the sim for [obj]'s
 * properties could change a media perms
 * verdict: some face's entry grants the group
 * bit (interact or control) without granting
 * anyone, the wearer is not already the owner
 * (owner passes on its own bit — and an
 * owner-only entry never needs the group),
 * and the group id is not yet known. Anyone
 * entries never need it: they pass whoever
 * asks. Pure over the standing object.
 */
fun mediaObjectNeedsGroupId(
    obj: SimObject,
    agentUuid: UUID?,
): Boolean {
    if (obj.fullId == null || obj.groupId != null) return false
    if (agentUuid != null && obj.ownerId == agentUuid) return false
    return obj.mediaEntries.any { entry ->
        entry != null && listOf(
            entry.permsInteract, entry.permsControl,
        ).any { perms ->
            (perms and ObjectMediaPlayback.PERM_GROUP) != 0 &&
                (perms and ObjectMediaPlayback.PERM_ANYONE) == 0
        }
    }
}

/**
 * The properties-request bookkeeping for
 * media group ids: one
 * RequestObjectPropertiesFamily per object
 * that needs its group id, re-asked only
 * after [RETRY_MS] with no reply, never
 * re-asked once a reply resolved it (even a
 * "no group" reply — that is a told answer,
 * and [SimObject.groupId] stays null for it,
 * so without this mark the snapshot ask would
 * re-request forever), at most
 * [MAX_PER_SNAPSHOT] new asks per snapshot.
 * Cleared with the circuit — the objects were
 * the old region's.
 */
class MediaGroupIdTracker {
    private val askedAtMs = HashMap<UUID, Long>()
    private val resolved = HashSet<UUID>()

    /** Objects due a properties request now. */
    fun due(
        objects: List<SimObject>,
        agentUuid: UUID?,
        nowMs: Long,
    ): List<UUID> {
        val out = ArrayList<UUID>()
        for (obj in objects) {
            if (out.size >= MAX_PER_SNAPSHOT) break
            val id = obj.fullId ?: continue
            if (id in resolved) continue
            if (!mediaObjectNeedsGroupId(obj, agentUuid)) continue
            val asked = askedAtMs[id]
            if (asked != null && nowMs - asked < RETRY_MS) continue
            out += id
        }
        return out
    }

    /** A request went out for [objectId] at [nowMs]. */
    fun markStarted(objectId: UUID, nowMs: Long) {
        askedAtMs[objectId] = nowMs
    }

    /** A properties reply landed for [objectId]: never ask again this circuit. */
    fun markResolved(objectId: UUID) {
        resolved += objectId
        askedAtMs.remove(objectId)
    }

    fun clear() {
        askedAtMs.clear()
        resolved.clear()
    }

    companion object {
        /** No-reply retry window, the media trackers' 30 s. */
        const val RETRY_MS: Long = 30_000L

        /** New asks per snapshot, the media fetch bound. */
        const val MAX_PER_SNAPSHOT: Int = 8
    }
}
