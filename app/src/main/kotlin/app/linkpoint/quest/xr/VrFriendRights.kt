package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 88 — friend rights management from VR
 * (docs/M6-FRIEND-RIGHTS.md).
 *
 * Pure Kotlin, no Android imports: the rights one side of a
 * friendship holds over the other, as the flat viewer's
 * `ViewerSession.setFriendRights` sends them (GrantUserRights,
 * Low 320, U-16 — the base's `FriendRights` bit set, mirrored
 * from LibreMetaverse's FriendRights: its protocol tests pin
 * 1/2/4). The login reply's buddy list already carries each
 * friend's rights ([FriendEntry.rightsGiven] / `rightsHas`,
 * kept since M6 step 39); this step lets the wearer change
 * the rights they grant — what a friend may do with us — from
 * inside the viewer, and applies the grid's ChangeUserRights
 * echo (Low 321) to the list when it arrives.
 *
 * The two directions are different things and the editor never
 * confuses them: `rightsGiven` is the set the friend holds
 * over us (the rights we granted — the only set this step
 * writes), `rightsHas` is the set we hold over the friend
 * (read-only here — the friend changes that set from their
 * own viewer, and the echo carries it to us).
 *
 * The map bit is only meaningful together with the online bit
 * (the base's own note — LibreMetaverse's FriendInfo encodes
 * the dependency in its property setters); the wire and the
 * store carry the raw bit set, and the editor toggles bits
 * independently, exactly as the flat viewer's rights UI does.
 * A friend with map but no online simply cannot be located —
 * the grid enforces the dependency, not the panel.
 *
 * Honesty rules, all harness-checked:
 * - The local record follows the echo, never the send: the
 *   base's `setFriendRights` does NOT change the local copy
 *   with the send — the grid answers with a ChangeUserRights
 *   echo (the template guarantees it reaches the originator)
 *   and that report is what updates `rightsGiven`. A send
 *   whose echo never arrives leaves the list showing the old
 *   rights, which is the truth as far as the viewer knows.
 * - The draft is a whole-set replace, never a delta: the wire
 *   carries the full new set (one Rights block, OpenSim reads
 *   Rights[0]), so toggling one bit re-sends all three.
 * - An unchanged draft refuses ("RIGHTS UNCHANGED") instead of
 *   sending a no-op GrantUserRights — the grid would echo a
 *   change that changed nothing.
 * - Unknown bits are never sent: the draft only ever holds the
 *   three named bits, and `setFriendRights` refuses anything
 *   outside `FRIEND_RIGHTS_ALL` the base's way.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** They may locate the other side on the world map — bit 1. */
const val FRIEND_RIGHT_SEE_ON_MAP: Int = 2

/** They may modify the other side's objects — bit 2. */
const val FRIEND_RIGHT_MODIFY_OBJECTS: Int = 4

/** Every named friend-right bit — the set a draft may hold. */
const val FRIEND_RIGHTS_ALL: Int = 7

/** The three toggleable rights, in the order the editor lists them. */
val FRIEND_RIGHT_BITS: List<Int> = listOf(
    FRIEND_RIGHT_SEE_ONLINE,
    FRIEND_RIGHT_SEE_ON_MAP,
    FRIEND_RIGHT_MODIFY_OBJECTS,
)

/**
 * The editor's label for one right bit, or null for a bit
 * with no name — an unnamed bit is never a pick, so the
 * editor can never offer one.
 */
fun friendRightLabel(bit: Int): String? = when (bit) {
    FRIEND_RIGHT_SEE_ONLINE -> "SEE ONLINE"
    FRIEND_RIGHT_SEE_ON_MAP -> "SEE ON MAP"
    FRIEND_RIGHT_MODIFY_OBJECTS -> "MODIFY OBJECTS"
    else -> null
}

/**
 * The granted rights as words ("SEE ONLINE, SEE ON MAP"),
 * in bit order — or "NONE" when the set grants nothing, so
 * an empty set reads as empty, never as a blank line.
 */
fun friendRightsWords(rights: Int): String {
    val words = FRIEND_RIGHT_BITS.mapNotNull { bit ->
        if (rights and bit != 0) friendRightLabel(bit) else null
    }
    return if (words.isEmpty()) "NONE" else words.joinToString(", ")
}

/**
 * One friend's rights draft: the editor's working copy of
 * the rights we grant them. [storedGiven] is the list's
 * record (the last echo's truth), [draft] is what the
 * wearer is building, [storedHas] is the read-only set the
 * friend grants us. An immutable value — every toggle
 * returns the new draft, so the activity holds it in one
 * var and one write swaps the whole editor.
 */
data class FriendRightsDraft(
    val friendId: UUID,
    val storedGiven: Int,
    val draft: Int,
    val storedHas: Int,
) {
    companion object {
        /** Seed an editor from a friend's stored rights — the draft starts at the truth. */
        fun fromEntry(entry: FriendEntry): FriendRightsDraft =
            FriendRightsDraft(entry.id, entry.rightsGiven, entry.rightsGiven, entry.rightsHas)
    }

    /** True while the draft differs from the stored set — APPLY's lit rule. */
    val differs: Boolean get() = draft != storedGiven

    /**
     * One toggle row tapped: the named bit flips in the
     * draft; an unnamed bit is a no-op, never a pick. The
     * stored set never moves — only APPLY sends, and only
     * the echo moves the stored set.
     */
    fun toggle(bit: Int): FriendRightsDraft =
        if (bit !in FRIEND_RIGHT_BITS) this else copy(draft = draft xor bit)

    /**
     * Re-seed from a newer stored set (the echo arrived
     * while the editor was open): the grid is the truth,
     * so the draft restarts at the new stored rights
     * instead of applying over a stale one.
     */
    fun reseed(storedGiven: Int, storedHas: Int): FriendRightsDraft =
        copy(storedGiven = storedGiven, draft = storedGiven, storedHas = storedHas)
}
