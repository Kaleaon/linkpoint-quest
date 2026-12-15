package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.InventoryPanelHit
import app.linkpoint.quest.xr.InventoryPanelLayout
import app.linkpoint.quest.xr.InventoryPanelState
import app.linkpoint.quest.xr.TRASH_PURGE_ARM_LINE
import app.linkpoint.quest.xr.TRASH_PURGE_SENT_LINE
import app.linkpoint.quest.xr.isTrashFolder
import app.linkpoint.quest.xr.renderInventoryPanelPixels
import app.linkpoint.quest.xr.trashPurgeArm
import app.linkpoint.quest.xr.trashPurgeArmStale
import app.linkpoint.quest.xr.trashPurgeRefusal
import java.util.UUID

/**
 * ProbeHarness section 419 (M6 step 365) lives in
 * its own file, like sections 332-418:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: Messages.purgeInventoryDescendents
 * (PurgeInventoryDescendents, Low 285) sat
 * vendored with no caller — the wearer could
 * delete into the trash and delete inside it
 * one by one, but could not empty it. Now the
 * NEW FOLDER slot reads EMPTY TRASH inside the
 * trash itself, two taps arm and send the trash
 * folder only, EMPTY TRASH SENT never EMPTIED.
 */
internal fun trashPurgeChecks() {
    val trashId = UUID.randomUUID()
    val otherId = UUID.randomUUID()

    // --- 419. M6, empty trash, step 365
    // (docs/M6-INVENTORY.md).
    check("open trash folder arms carrying its folder id") {
        trashPurgeRefusal(trashId, trashId, loaded = true, knownEmpty = false) == null &&
            trashPurgeArm(trashId, trashId, loaded = true, knownEmpty = false)?.folderId ==
            trashId
    }
    check("no trash folder in skeleton refuses, nothing arms") {
        trashPurgeRefusal(trashId, null, loaded = true, knownEmpty = false) ==
            "NO TRASH FOLDER" &&
            trashPurgeArm(trashId, null, loaded = true, knownEmpty = false) == null
    }
    check("any other folder refuses, its subtree never purged") {
        trashPurgeRefusal(otherId, trashId, loaded = true, knownEmpty = false) ==
            "NOT IN TRASH" &&
            trashPurgeArm(otherId, trashId, loaded = true, knownEmpty = false) == null &&
            trashPurgeRefusal(null, trashId, loaded = true, knownEmpty = false) ==
            "NOT IN TRASH"
    }
    check("unloaded trash refuses, never armed blind") {
        trashPurgeRefusal(trashId, trashId, loaded = false, knownEmpty = false) ==
            "TRASH NOT LOADED YET" &&
            trashPurgeArm(trashId, trashId, loaded = false, knownEmpty = false) == null
    }
    check("known-empty trash refuses, no purge of nothing") {
        trashPurgeRefusal(trashId, trashId, loaded = true, knownEmpty = true) ==
            "TRASH ALREADY EMPTY" &&
            trashPurgeArm(trashId, trashId, loaded = true, knownEmpty = true) == null
    }
    check("refusal order is trash, place, loaded, empty") {
        trashPurgeRefusal(otherId, null, loaded = false, knownEmpty = true) ==
            "NO TRASH FOLDER" &&
            trashPurgeRefusal(otherId, trashId, loaded = false, knownEmpty = true) ==
            "NOT IN TRASH" &&
            trashPurgeRefusal(trashId, trashId, loaded = false, knownEmpty = true) ==
            "TRASH NOT LOADED YET"
    }
    check("isTrashFolder is exact identity, nulls never trash") {
        isTrashFolder(trashId, trashId) &&
            !isTrashFolder(otherId, trashId) &&
            !isTrashFolder(null, trashId) &&
            !isTrashFolder(trashId, null) &&
            !isTrashFolder(null, null)
    }
    check("arm over the same trash is not stale") {
        val arm = trashPurgeArm(trashId, trashId, loaded = true, knownEmpty = false)
        arm != null && !trashPurgeArmStale(arm, trashId, trashId)
    }
    check("arm over a left or changed trash is stale") {
        val arm = trashPurgeArm(trashId, trashId, loaded = true, knownEmpty = false)
        arm != null && trashPurgeArmStale(arm, otherId, trashId) &&
            trashPurgeArmStale(arm, null, trashId) &&
            trashPurgeArmStale(arm, trashId, otherId) &&
            trashPurgeArmStale(arm, trashId, null)
    }
    check("arm and sent lines name the tap, never claim emptied") {
        TRASH_PURGE_ARM_LINE == "TAP AGAIN TO EMPTY TRASH" &&
            TRASH_PURGE_SENT_LINE == "EMPTY TRASH SENT - GRID DECIDES" &&
            !TRASH_PURGE_SENT_LINE.contains("EMPTIED")
    }
    check("slot hits empty trash only inside trash, new folder else") {
        val r = InventoryPanelLayout.newFolderButton
        val u = r.x + r.w / 2
        val v = r.y + r.h / 2
        InventoryPanelLayout.hitAt(u, v, inTrash = true) ==
            InventoryPanelHit.EmptyTrash &&
            InventoryPanelLayout.hitAt(u, v, inTrash = false) ==
            InventoryPanelHit.NewFolder &&
            InventoryPanelLayout.hitAt(u, v) ==
            InventoryPanelHit.NewFolder
    }
    check("empty trash and armed render apart, label fits slot") {
        val plain = renderInventoryPanelPixels(
            InventoryPanelState(hasInventory = true), 1024, 512,
        )
        val inTrash = renderInventoryPanelPixels(
            InventoryPanelState(hasInventory = true, showEmptyTrash = true),
            1024, 512,
        )
        val armed = renderInventoryPanelPixels(
            InventoryPanelState(
                hasInventory = true, showEmptyTrash = true,
                emptyTrashArmed = true,
            ), 1024, 512,
        )
        // EMPTY TRASH at value type (scale 3, 18 px
        // a char) inside the slot's 224 px.
        val slotPx = (InventoryPanelLayout.newFolderButton.w * 1024).toInt()
        !plain.contentEquals(inTrash) &&
            !inTrash.contentEquals(armed) &&
            "EMPTY TRASH".length * 18 <= slotPx
    }
}
