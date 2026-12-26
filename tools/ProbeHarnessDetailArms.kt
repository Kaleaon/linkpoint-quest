package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 931 (M6 step 877)
 * lives in its own file, like sections
 * 332-930. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 876's candidate — the same
 * transient family in remaining detail
 * switches beyond group/profile (inventory
 * folder/item, object inspect contents,
 * classified/place/event detail arms and
 * drafts across row switch in place).
 * Already stood, now pinned: inventory arms
 * store and judge their pending id/kind,
 * trash purge judges its folder and any
 * other inventory tap disarms it, object
 * arms/rename/description judge their
 * object, classified delete/edit judge a
 * replaced record, task contents open/BACK
 * disarm copy/move/delete. The real set:
 * place/event teleport asks stood across
 * row switch, detail-gone fallback and
 * fresh search (BACK/clear cleared them);
 * classified detail open left its teleport
 * send standing and a fresh classified
 * search left the whole detail standing;
 * pick detail open mirrored neither clear
 * the classified opener does; notecard /
 * script opens left other readers standing
 * (texture/snapshot opens close all);
 * object inspect open left the previous
 * object's contents standing; inventory
 * folder switch cleared pendings only at
 * two of three callers, and panel close
 * left inventory arms/drafts standing
 * though BACK-to-root disarms them.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-DETAIL-ARMS.md.
 */
internal fun detailArmsChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    fun count(needle: String) =
        activity.split(needle).size - 1
    val openFolder = activity
        .substringAfter("private fun openInventoryFolder(folderId: UUID?) {")
        .substringBefore("private fun openNotecard")
    val openInspect = activity
        .substringAfter("private fun openObjectInspect(objectId: UUID) {")
        .substringBefore("private fun openTaskContents")
    val openNotecard = activity
        .substringAfter("private fun openNotecard(item: InventoryItem) {")
        .substringBefore("private fun openScript")
    val openScript = activity
        .substringAfter("private fun openScript(item: InventoryItem")
        .substringBefore("private fun openTexturePreview")
    val openPick = activity
        .substringAfter("private fun openPickDetail(creatorId: UUID, pickId: UUID) {")
        .substringBefore("private fun refreshPickDetail")
    val openClassified = activity
        .substringAfter("private fun openClassifiedDetail(classifiedId: UUID) {")
        .substringBefore("private fun searchClassifiedsByText")

    // --- 931. M6, detail arms, step 877
    // (docs/M6-DETAIL-ARMS.md).
    check("detail arms: doc referenced") {
        activity.contains("M6-DETAIL-ARMS")
    }
    check("detail arms: place ask dies at every switch") {
        count("placeTeleportFetch = null") >= 7 &&
            count("placeParcelInfoReply = null") >= 6
    }
    check("detail arms: event ask dies at every switch") {
        count("eventTeleportFetch = null") >= 7 &&
            count("eventInfoReply = null") >= 6
    }
    check("detail arms: classified open drops teleport") {
        openClassified.contains("classifiedDetailTeleportToken++") &&
            openClassified.contains("classifiedDetailTeleporting = false") &&
            count("clearClassifiedDetail()") >= 4
    }
    check("detail arms: pick open mirrors classified open") {
        openPick.contains("clearPickDetail()") &&
            openPick.contains("clearProfileClassifiedDetail()")
    }
    check("detail arms: inspect open closes contents") {
        openInspect.contains("closeTaskContents()") &&
            openInspect.contains("buyArm = buyArm.disarm()")
    }
    check("detail arms: folder switch clears pendings") {
        listOf(
            "inventoryDelete = inventoryDelete.clearPending()",
            "inventoryMove = inventoryMove.clearPending()",
            "inventoryCopy = inventoryCopy.clearPending()",
            "inventoryLink = inventoryLink.clearPending()",
            "inventoryGive = inventoryGive.clearPending()",
            "inventoryRename = inventoryRename.clearPending()",
            "trashPurgePending = null",
        ).all { openFolder.contains(it) }
    }
    check("detail arms: notecard open closes other readers") {
        listOf(
            "scriptOpen = false",
            "texturePreviewOpen = false",
            "snapshotPreviewOpen = false",
        ).all { openNotecard.contains(it) }
    }
    check("detail arms: script open closes previews") {
        listOf(
            "notecardOpen = false",
            "texturePreviewOpen = false",
            "snapshotPreviewOpen = false",
        ).all { openScript.contains(it) }
    }
    check("detail arms: panel close disarms inventory") {
        val at = activity.indexOf("Step 877 — the inventory arms")
        at >= 0 && activity.substring(at, at + 1200).let { block ->
            listOf(
                "inventoryDelete = inventoryDelete.disarm()",
                "inventoryRename = inventoryRename.disarm()",
                "inventoryFolderCreate = inventoryFolderCreate.disarm()",
                "trashPurgePending = null",
                "linkFolderStatusError = false",
            ).all { block.contains(it) }
        }
    }
    subViewArmsChecks(seed)
}
