package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 950 (M6 step 896)
 * lives in its own file, like sections
 * 332-949. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 895's candidate — the
 * objects / contents / inspect
 * sub-views' arms across their status
 * writers and landings, and any confirm
 * named by a line another surface's
 * landing can write. Already stood, now
 * pinned: the objects list and Area
 * Search carry no confirm; the inspect
 * nine are a radio (step 886) and the
 * contents three are a radio (step
 * 885), landings and switches disarm
 * with the line, paging writes no
 * status; COPY / MOVE picks, the
 * destination picker and an invalid
 * rename / description draft stand
 * across refusals by design, nothing
 * firing unnamed. The real set: every
 * inspect send refusal (validation,
 * OBJECT GONE, NOT CONNECTED, IN
 * FLIGHT) replaced the naming line
 * while the arm or draft stayed lit,
 * so the next tap fired unnamed; the
 * contents delete confirm's OBJECT
 * GONE / NOT CONNECTED kept its mark
 * the same way. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-OBJECTS-CONTENTS-INSPECT-STATUS-ARMS.md.
 */
internal fun objectsContentsInspectStatusArmsChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    fun block(marker: String, span: Int): String {
        val at = activity.indexOf(marker)
        return if (at < 0) "" else
            activity.substring(at, minOf(at + span, activity.length))
    }
    fun count(text: String, needle: String): Int =
        text.split(needle).size - 1

    // --- 950. M6, objects / contents / inspect
    // status arms, step 896
    // (docs/M6-OBJECTS-CONTENTS-INSPECT-STATUS-ARMS.md).
    check("objects contents inspect arms: doc referenced") {
        activity.contains(
            "M6-OBJECTS-CONTENTS-INSPECT-STATUS-ARMS",
        )
    }
    check("objects contents inspect arms: helper disarms first") {
        block("private fun refuseInspectConfirm(", 400).let {
            val disarm = it.indexOf("disarmInspectArms()")
            val write = it.indexOf("inspectStatus = text")
            disarm >= 0 && write > disarm &&
                it.contains("inspectStatusError = true")
        }
    }
    check("objects contents inspect arms: buy take refusals") {
        count(
            block("private fun buyFromInspect(", 2600),
            "refuseInspectConfirm(",
        ) == 4 &&
            count(
                block("private fun takeFromInspect(", 2200),
                "refuseInspectConfirm(",
            ) == 3 &&
            count(
                block("private fun takeCopyFromInspect(", 1800),
                "refuseInspectConfirm(",
            ) == 2
    }
    check("objects contents inspect arms: delete return refusals") {
        count(
            block("private fun deleteFromInspect(", 2200),
            "refuseInspectConfirm(",
        ) == 3 &&
            count(
                block("private fun returnFromInspect(", 2200),
                "refuseInspectConfirm(",
            ) == 3 &&
            count(
                block("private fun duplicateFromInspect(", 2200),
                "refuseInspectConfirm(",
            ) == 3 &&
            count(
                block("private fun delinkFromInspect(", 1800),
                "refuseInspectConfirm(",
            ) == 2
    }
    check("objects contents inspect arms: draft refusals") {
        count(
            block("private fun renameFromInspect(", 2600),
            "refuseInspectConfirm(",
        ) == 3 &&
            count(
                block("private fun describeFromInspect(", 2600),
                "refuseInspectConfirm(",
            ) == 3 &&
            block("private fun renameFromInspect(", 2600)
                .contains("inspectStatus = draftRefusal")
    }
    check("objects contents inspect arms: contents delete drops") {
        block("private fun tapTaskContentsDelete(", 3000).let {
            count(it, "disarmTaskContentsDeleteConfirm()") == 2 &&
                it.contains("\"ITEM GONE\"") &&
                it.contains("taskDeletePending = null")
        }
    }
    check("objects contents inspect arms: objects stood") {
        block("ObjectsPanelHit.Filter -> {", 2400).let {
            it.contains("\"NO OBJECT ID\"") &&
                it.contains("openObjectInspect(id)")
        } && block("private fun runAreaSearch() {", 2200)
            .contains("areaSearchResultsOpen = true")
    }
    check("objects contents inspect arms: inspect radio stood") {
        block("private fun disarmInspectArms(", 900).let {
            it.contains("clearObjectRename()") &&
                it.contains("clearObjectDescriptionEdit()")
        } && block("private fun showBuyOnInspect(", 1200)
            .contains("disarmInspectArms(")
    }
    check("objects contents inspect arms: contents stood") {
        block("private fun onTaskContentsArrived(", 1200)
            .contains("disarmTaskContentsDeleteConfirm()") &&
            block("private fun refreshTaskContents() {", 1800)
                .contains("disarmTaskContentsDeleteConfirm()")
    }
    check("objects contents inspect arms: picker stood") {
        block("private fun sendTaskContentsCopy(", 2400).let {
            it.contains("taskCopyFolderStatus = \"NOT CONNECTED\"") &&
                it.contains("taskCopyPending = null")
        } && block("private fun pickTaskContentsMove(", 1400)
            .contains("\"NO INVENTORY\"")
    }
    // Section 951 lands here next run.
}
