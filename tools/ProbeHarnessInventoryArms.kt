package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 938 (M6 step 884)
 * lives in its own file, like sections
 * 332-937. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 883's candidate — the same
 * transient family in remaining root-view
 * switches (inventory view status/filter
 * arms across chat/radar switches and
 * landings writing inventory status over a
 * switch), for state judging neither
 * identity nor generation. Already stood,
 * now pinned: the panel close and fresh
 * login clear the inventory whole, the
 * seven arms are a radio, navigation and
 * BACK clear pending marks and drafts,
 * sub-view BACKs keep the naming line, and
 * the folder fetch judges generation and
 * folder. The real set: FILTER, a folder
 * fetch failure and a sound preview landing
 * each overwrote the button-confirm arms'
 * naming line while the confirm stood, the
 * point picker's BACK left its filter line
 * over the inventory list, and a region
 * change left the give-recipient picker
 * listing the old region's residents.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-INVENTORY-ARMS.md.
 */
internal fun inventoryArmsChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    fun count(needle: String) =
        activity.split(needle).size - 1
    fun block(marker: String, span: Int): String {
        val at = activity.indexOf(marker)
        return if (at < 0) "" else
            activity.substring(at, minOf(at + span, activity.length))
    }

    // --- 938. M6, inventory arms, step 884
    // (docs/M6-INVENTORY-ARMS.md).
    check("inventory arms: doc referenced") {
        activity.contains("M6-INVENTORY-ARMS")
    }
    check("inventory arms: helper drops button confirms only") {
        block("private fun disarmInventoryButtonConfirms()", 500).let {
            it.contains("inventoryRename = inventoryRename.disarm()") &&
                it.contains("inventoryFolderCreate =") &&
                it.contains("trashPurgePending = null") &&
                it.contains("inventoryDelete.clearPending()") &&
                !it.contains("inventoryMove") &&
                !it.contains("inventoryGive")
        }
    }
    check("inventory arms: FILTER disarms button confirms") {
        block("step 884 —\n                    // FILTER overwrites", 900)
            .contains("disarmInventoryButtonConfirms()")
    }
    check("inventory arms: fetch failure disarms") {
        block("Step 884 — the failure line", 700).let {
            it.contains("disarmInventoryButtonConfirms()") &&
                it.contains("inventoryStatus = \"COULD NOT LOAD\"")
        }
    }
    check("inventory arms: sound landings disarm inventory sink") {
        count("if (!soundPreviewFromContents) {") >= 4 &&
            block("Step 884 — a preview landing", 800)
                .contains("disarmInventoryButtonConfirms()")
    }
    check("inventory arms: point picker BACK clears line") {
        block("AttachmentPickerHit.Back -> {", 800).let {
            it.contains("closePointPicker()") &&
                it.contains("inventoryStatus = \"\"") &&
                it.contains("inventoryStatusError = false")
        }
    }
    check("inventory arms: region change closes give picker") {
        block("Step 884 — the give-recipient picker", 1200).let {
            it.contains("giveRecipientOpen = false") &&
                it.contains("clearGiveRecipientFilter()") &&
                it.contains("LoginFormField.GIVE_RECIPIENT_FILTER")
        }
    }
    check("inventory arms: panel close and login clear whole") {
        block("Step 877 — the inventory arms and drafts", 900).let {
            it.contains("inventoryDelete = inventoryDelete.disarm()") &&
                it.contains("trashPurgePending = null")
        } && count("inventoryDelete = InventoryDelete.EMPTY") == 1 &&
            count("inventoryOpen = false") >= 3
    }
    check("inventory arms: radio and navigation pins stand") {
        count("inventoryFolderCreate = inventoryFolderCreate.disarm()") >= 5 &&
            block("private fun openInventoryFolder(folderId: UUID?)", 1300).let {
                it.contains("inventoryDelete.clearPending()") &&
                    it.contains("trashPurgePending = null") &&
                    it.contains("inventoryStatus = \"\"")
            }
    }
    check("inventory arms: fetch judging pins stand") {
        activity.contains("inventoryFolderStatusAfterTimeout(") &&
            block("private fun refetchInventoryFolder(folderId: UUID)", 900)
                .contains("generation != inventoryFetchGeneration")
    }
    contentsArmsChecks(seed)
}
