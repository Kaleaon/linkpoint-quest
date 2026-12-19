package app.linkpoint.quest.xr

import app.linkpoint.core.login.Buddy
import app.linkpoint.core.net.Incoming
import java.util.UUID

/**
 * M6 parity, step 39 — the friends list (docs/M6-FRIENDS-LIST.md).
 *
 * Pure Kotlin, no Android imports: the buddy list the login
 * reply already carries ([Buddy] in the trunk's `LoginResult`,
 * parsed from the reply's `buddy-list` — ids + rights, no
 * names) becomes something the wearer can read while
 * in-world, with each friend's online state from the
 * simulator's `OnlineNotification` / `OfflineNotification`
 * ([Incoming.OnlineStatus], Low 322/323 — the trunk decodes
 * both already). A tap on a friend opens their IM thread
 * (created empty when they have never messaged — the same
 * [VrImLog.ensureThread] the radar's tap-to-IM uses, M6 step
 * 27), so the wearer can write first instead of waiting for
 * a friend to message.
 *
 * Names come from the region's GetDisplayNames lookup (the
 * same [DisplayNameCache] the presence listener drives, M5
 * part 2) — the login reply carries no names, so an
 * unresolved friend reads "Resident", the same fallback the
 * chat log and the nameplates use, never a UUID fragment,
 * never a name the grid did not give us.
 *
 * Honesty rules, all harness-checked:
 * - A friend reads offline until an OnlineNotification
 *   names them. The grid sends one per online friend after
 *   login; no notice means offline as far as the viewer
 *   knows — the list never claims a friend is online on
 *   the strength of the login reply alone, because the
 *   reply carries no presence.
 * - An OnlineStatus naming ids that are not on the buddy
 *   list changes nothing — a stranger's presence is never
 *   invented into a friend.
 * - The list is the login's record: a fresh login replaces
 *   it wholesale (a new account is a new friends list), and
 *   a disconnect clears it with the session.
 * - The rows sort online first, then by display name
 *   (case-insensitive) — the eye finds who is reachable
 *   first, and the order is stable while names resolve.
 *
 * NOT in this step: adding / removing friends (no wire in
 * the vendored trunk yet — the flat viewer's friend
 * add/remove rides its own dialogs). The friends' rights
 * are edited in their own view (M6 step 88,
 * docs/M6-FRIEND-RIGHTS.md); the list shows the rights we
 * grant each friend on the row itself (M6 step 103,
 * docs/M6-FRIEND-RIGHTS-LINE.md) — presence and
 * permissions together, so the wearer can read what a
 * friend may do with them without opening the editor.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** One friend: the login reply's buddy, plus the online state the grid has reported. */
data class FriendEntry(
    val id: UUID,
    /** The rights we gave this friend (login reply `buddy_rights_given`) — shown on the list row (M6 step 103) and the set the editor seeds from. */
    val rightsGiven: Int,
    /** The rights this friend gave us (login reply `buddy_rights_has`) — kept for the editor's read-only line, never shown on the list row. */
    val rightsHas: Int,
    /** True once an OnlineNotification named this friend (and no OfflineNotification since). */
    val online: Boolean = false,
)

/** One row of the friends view: the friend's id, the name to show, whether they are online, and the rights we grant them. */
data class FriendRow(
    val id: UUID,
    val name: String,
    val online: Boolean,
    /** The rights we grant this friend — the row renders them as words (M6 step 103). */
    val rightsGiven: Int,
) {
    // M6 step 520: the generated toString
    // printed the friend's name; it stands
    // as redacted presence, id / online /
    // rights stay
    // (docs/M6-BUILD-FRIENDS-SECRET-TOSTRING.md).
    override fun toString(): String =
        "FriendRow(id=$id, " +
            "name=<redacted:${name.isNotBlank()}>, " +
            "online=$online, rightsGiven=$rightsGiven)"
}

/**
 * The friends list: one entry per buddy from the login
 * reply, keyed by agent id. Immutable value — every merge
 * returns the new list, so the activity can hold it in one
 * @Volatile var across the region scope and the UI thread.
 */
data class VrFriends(
    val entries: Map<UUID, FriendEntry> = emptyMap(),
) {
    /** How many friends are online right now. */
    val onlineCount: Int get() = entries.values.count { it.online }

    /** All buddy ids, for the display-name lookup the view drives. */
    val ids: Set<UUID> get() = entries.keys

    // M6 step 520: the generated toString
    // printed the friend map whole; it
    // stands as a redacted count, the
    // online count stays
    // (docs/M6-BUILD-FRIENDS-SECRET-TOSTRING.md).
    override fun toString(): String =
        "VrFriends(entries=<redacted:${entries.size}>, " +
            "onlineCount=$onlineCount)"

    /**
     * The list from a login reply's buddies: one entry per
     * buddy, all offline until the grid's OnlineNotification
     * says otherwise. A buddy whose id does not parse is
     * dropped — a malformed id is never a friend — and a
     * repeated id keeps its first entry.
     */
    companion object {
        val EMPTY = VrFriends()

        fun fromLogin(buddies: List<Buddy>): VrFriends {
            val entries = LinkedHashMap<UUID, FriendEntry>()
            for (buddy in buddies) {
                val id = runCatching { UUID.fromString(buddy.id) }.getOrNull() ?: continue
                if (id !in entries) {
                    entries[id] = FriendEntry(id, buddy.rightsGiven, buddy.rightsHas, online = false)
                }
            }
            return VrFriends(entries)
        }
    }

    /**
     * One OnlineStatus applied: the named ids that are on
     * the list take the notice's online state; ids that are
     * not on the list are ignored, never invented into
     * friends. Returns this list unchanged when no entry
     * actually changes — an offline notice for friends
     * already offline is a no-op, not a new value.
     */
    fun withOnlineStatus(status: Incoming.OnlineStatus): VrFriends {
        var changed = false
        val merged = entries.mapValues { (id, entry) ->
            if (id in status.ids && entry.online != status.online) {
                changed = true
                entry.copy(online = status.online)
            } else {
                entry
            }
        }
        return if (changed) copy(entries = merged) else this
    }

    /**
     * The rows the friends view draws, in view order: online
     * first, then by display name (case-insensitive, then by
     * the name itself so the order is total). [names] is the
     * region's display-name cache — an unresolved id reads
     * "Resident", the same fallback the chat log uses.
     */
    fun listedFriends(names: Map<UUID, String> = emptyMap()): List<FriendRow> {
        return entries.values
            .map { FriendRow(it.id, names[it.id]?.ifBlank { CHAT_FALLBACK_SENDER } ?: CHAT_FALLBACK_SENDER, it.online, it.rightsGiven) }
            .sortedWith(
                compareByDescending<FriendRow> { it.online }
                    .thenBy { it.name.lowercase() }
                    .thenBy { it.name },
            )
    }

    /** The list emptied (a disconnect clears it — a new region is a new friends list). */
    fun clear(): VrFriends = EMPTY

    /**
     * One friend dropped (M6 step 50 — docs/M6-FRIENDS-LIST.md):
     * the entry for [id] leaves the list; an id that is not on
     * it returns this list unchanged. The caller drops only
     * after the `TerminateFriendship` send succeeds (the
     * step-38 delete rule), and the grid's own termination
     * notice drops the other way — both go through here, so
     * the list never holds a friend the grid has ended.
     */
    fun withoutFriend(id: UUID): VrFriends {
        if (id !in entries) return this
        return copy(entries = entries - id)
    }

    /**
     * One friendship offer accepted (M6 step 80 —
     * docs/M6-FRIEND-OFFER.md): the accepter joins the list
     * (or their entry updates) — online, with see-online
     * granted both ways, exactly as the flat viewer's
     * `ViewerSession.onInstantMessage` records a dialog-39
     * answer (LibreMetaverse's accept arm; OpenSim stores
     * CanSeeOnline both ways at creation). A stranger's
     * accept is still a friend: the grid only sends dialog
     * 39 for an offer we sent, so the accepter is never a
     * stranger to this list — unlike an OnlineStatus, which
     * never invents a friend. The name lives in the
     * display-name cache, not here: the entry carries no
     * name, and the friends view resolves it on open.
     */
    fun withAcceptedFriend(id: UUID): VrFriends {
        val existing = entries[id]
        val entry = if (existing != null) {
            existing.copy(
                rightsGiven = FRIEND_RIGHT_SEE_ONLINE,
                rightsHas = FRIEND_RIGHT_SEE_ONLINE,
                online = true,
            )
        } else {
            FriendEntry(id, FRIEND_RIGHT_SEE_ONLINE, FRIEND_RIGHT_SEE_ONLINE, online = true)
        }
        return copy(entries = entries + (id to entry))
    }

    /**
     * One ChangeUserRights applied (M6 step 88 —
     * docs/M6-FRIEND-RIGHTS.md): the base's
     * `ViewerSession.applyFriendRights` (U-16), LibreMetaverse's
     * rule. A change naming a friend updates the rights that
     * friend holds over us (`rightsGiven`) — that is the shape
     * of the echo of our own GrantUserRights, where the
     * granter is us. A change naming *us* means the packet's
     * granter (a friend) changed the rights we hold over
     * them, so that friend's `rightsHas` updates instead.
     * Changes naming ids that are not on the list are ignored
     * — a stranger's rights change never invents a friend —
     * and a change that moves no stored value returns this
     * list unchanged. The caller never applies a send's
     * rights here: the local copy follows the echo, never
     * the send, so an echo that never arrives leaves the old
     * rights standing.
     */
    fun withFriendRightsChanged(change: Incoming.FriendRightsChanged, selfId: UUID): VrFriends {
        val givenUpdates = HashMap<UUID, Int>()
        val hasUpdates = HashMap<UUID, Int>()
        for ((related, rights) in change.changes) {
            if (related == selfId) {
                if (change.granterId in entries) hasUpdates[change.granterId] = rights
            } else if (related in entries) {
                givenUpdates[related] = rights
            }
        }
        if (givenUpdates.isEmpty() && hasUpdates.isEmpty()) return this
        var changed = false
        val merged = entries.mapValues { (id, entry) ->
            var next = entry
            givenUpdates[id]?.let {
                if (it != entry.rightsGiven) {
                    next = next.copy(rightsGiven = it)
                    changed = true
                }
            }
            hasUpdates[id]?.let {
                if (it != entry.rightsHas) {
                    next = next.copy(rightsHas = it)
                    changed = true
                }
            }
            next
        }
        return if (changed) copy(entries = merged) else this
    }
}

/**
 * The see-online friend right (M6 step 80): the flat
 * viewer's `FriendRights.SEE_ONLINE` (linkpoint-base
 * `core/model/Models.kt`) is bit 0, value 1 — the only right
 * a fresh friendship starts with, granted both ways.
 */
const val FRIEND_RIGHT_SEE_ONLINE: Int = 1
