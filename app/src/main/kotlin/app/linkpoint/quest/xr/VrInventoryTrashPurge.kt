package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 365 — empty the trash from VR
 * (docs/M6-INVENTORY.md).
 *
 * Pure Kotlin, no Android imports: the vendored
 * trunk `Messages.purgeInventoryDescendents`
 * (PurgeInventoryDescendents, Low 285) sat with
 * no caller — the wearer could delete items and
 * folders into the trash (steps 38/347) and
 * delete them one by one inside it, but could
 * not empty the trash itself, the flat viewer's
 * Empty Trash. No new wire, no trunk change, no
 * SEAM entry.
 *
 * Only the trash folder itself rides here: the
 * open folder must be the skeleton's trash
 * folder (`typeDefault == 14`, the trunk
 * `InventoryState.trashFolderId` lookup) — a
 * purge aimed at any other folder would drop
 * its whole subtree, so it refuses by name and
 * sends nothing. The contents must be loaded
 * first, so the wearer arms on what they can
 * see, and a trash already known empty refuses
 * instead of sending a purge of nothing. Two
 * taps, the removal discipline: the first arms
 * (the arm carries the trash folder id it was
 * armed for), the second sends send-first; the
 * status reads EMPTY TRASH SENT, never EMPTIED
 * — the grid arbitrates, and the rows stand
 * until a re-fetch says otherwise.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** One armed purge: the trash folder it was armed for. */
data class TrashPurgeArm(
    val folderId: UUID,
)

/** True when [currentFolderId] is the trash folder itself. */
fun isTrashFolder(currentFolderId: UUID?, trashFolderId: UUID?): Boolean =
    currentFolderId != null && currentFolderId == trashFolderId

/**
 * Why emptying must refuse, or null when it may
 * arm, in field order: the skeleton named no
 * trash folder, the open folder is not the
 * trash, its contents are not loaded yet (the
 * wearer would arm blind), or it is already
 * known empty.
 */
fun trashPurgeRefusal(
    currentFolderId: UUID?,
    trashFolderId: UUID?,
    loaded: Boolean,
    knownEmpty: Boolean,
): String? = when {
    trashFolderId == null -> "NO TRASH FOLDER"
    !isTrashFolder(currentFolderId, trashFolderId) -> "NOT IN TRASH"
    !loaded -> "TRASH NOT LOADED YET"
    knownEmpty -> "TRASH ALREADY EMPTY"
    else -> null
}

/** The arm for the open trash folder, or null when [trashPurgeRefusal] refuses. */
fun trashPurgeArm(
    currentFolderId: UUID?,
    trashFolderId: UUID?,
    loaded: Boolean,
    knownEmpty: Boolean,
): TrashPurgeArm? =
    if (trashPurgeRefusal(currentFolderId, trashFolderId, loaded, knownEmpty) != null) {
        null
    } else {
        TrashPurgeArm(trashFolderId!!)
    }

/**
 * True when [arm] no longer names the open trash
 * folder — the wearer navigated away or the
 * skeleton's trash changed after arming, so
 * confirming would purge a folder the wearer
 * never armed on.
 */
fun trashPurgeArmStale(
    arm: TrashPurgeArm,
    currentFolderId: UUID?,
    trashFolderId: UUID?,
): Boolean = arm.folderId != currentFolderId || arm.folderId != trashFolderId

/** The first tap's status: what the second tap will do, named whole. */
const val TRASH_PURGE_ARM_LINE: String =
    "TAP AGAIN TO EMPTY TRASH"

/** The sent status: sent, never emptied — the grid decides. */
const val TRASH_PURGE_SENT_LINE: String =
    "EMPTY TRASH SENT - GRID DECIDES"
