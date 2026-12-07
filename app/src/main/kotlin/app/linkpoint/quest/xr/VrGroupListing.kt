package app.linkpoint.quest.xr

import app.linkpoint.core.llsd.asLlsdList
import app.linkpoint.core.llsd.asLlsdMap
import java.util.UUID

/**
 * M6 parity, step 65 — the profile-listing flag per group
 * (docs/M6-GROUP-LISTING.md).
 *
 * Pure Kotlin, no Android imports: the per-group
 * `listInProfile` flag, as the caps AgentGroupDataUpdate
 * event carries it — the flag step 64's notices toggle had
 * to send as a hardcoded true, because the shell held no
 * copy of it. The UDP AgentGroupDataUpdate (Low 389) the
 * membership list rides on carries no listing flag at all
 * (the wiki's layout: GroupID, GroupPowers,
 * AcceptNotices, GroupInsigniaID, Contribution,
 * GroupName — nothing else), so the flag can only come
 * from the caps form of the same event, which the shell
 * already polls for TeleportFinish.
 *
 * The shape is linkpoint-base's
 * (`groupInfosFromEvent`, linkpoint-base
 * `ViewerSession.onEvent`): the event body carries
 * `GroupData` (one map per group, `GroupID` among its
 * fields) and a parallel `NewGroupData` list — one map
 * per group, in the same order, carrying only
 * `ListInProfile` — and the flag for a group is the
 * `NewGroupData` entry at the group's own index. Lumiya's
 * caps `AgentGroupDataInfo` agrees (its GroupData entries
 * and its parallel NewGroupData entries both carry
 * `ListInProfile`). The base reads the parallel block;
 * this file does the same, never re-derived.
 *
 * The step-64 doc named the AvatarGroupsReply fetch as
 * the chunk that would carry the flag — that naming was
 * imprecise, and this step corrects it instead of
 * building the wrong fetch: the base's AvatarGroupsReply
 * decode yields one reply-wide bool, not a flag per
 * group, so no reply fetch could have carried it. The
 * caps event the shell already polls does, per group.
 *
 * Honesty rules, all harness-checked:
 * - OpenSim's form carries only the four basic fields
 *   (no `NewGroupData` at all) — an event without the
 *   parallel block yields an empty map, never a false:
 *   "no listing info" is not "unlisted", and the toggle
 *   keeps sending the grid default (true) until the
 *   event says otherwise.
 * - The parallel read is by index, the base's rule: a
 *   `GroupData` entry without a usable `GroupID` still
 *   consumes its `NewGroupData` slot, so the groups
 *   after it still line up.
 * - A `NewGroupData` entry past the end of `GroupData`
 *   contributes nothing, and a non-boolean
 *   `ListInProfile` contributes nothing — neither can
 *   invent a flag for a group the event never named.
 * - A later entry for the same group id wins, like the
 *   membership's later-update rule.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * The per-group profile-listing flags in a caps
 * AgentGroupDataUpdate event body, group id to flag —
 * only for the groups the event names with a usable
 * flag. An empty map means the event carried no listing
 * information at all (the OpenSim form), never that
 * every group is unlisted.
 */
fun groupListingFromEvent(body: Map<String, Any?>): Map<UUID, Boolean> {
    val groups = body["GroupData"].asLlsdList().orEmpty()
    val newData = body["NewGroupData"].asLlsdList().orEmpty()
    val listing = LinkedHashMap<UUID, Boolean>()
    for ((i, g) in groups.withIndex()) {
        val id = g.asLlsdMap()?.get("GroupID") as? UUID ?: continue
        val flag = newData.getOrNull(i).asLlsdMap()?.get("ListInProfile") as? Boolean ?: continue
        listing[id] = flag
    }
    return listing
}
