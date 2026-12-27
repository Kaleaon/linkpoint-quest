package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 939 (M6 step 885)
 * lives in its own file, like sections
 * 332-938. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 884's candidate — the same
 * transient family in remaining root-view
 * switches (contents view status/filter
 * arms across inspect/panel switches and
 * landings writing contents status over a
 * switch), for state judging neither
 * identity nor generation. Already stood,
 * now pinned: open / close / panel close /
 * inspector switch / region change / fresh
 * login clear the contents whole, the three
 * arms are a radio, the destination picker
 * BACK keeps arm and pick, and the fetch
 * landings judge the object while the
 * timeout rewrites only its own narration.
 * The real set: FILTER, REFRESH, the fetch
 * arrival and failure, and a sound preview
 * landing on the contents sink each
 * overwrote the delete confirm's naming
 * line while its pending mark stood, and
 * closing the contents through a region
 * change or inspector switch left a filter
 * keyboard standing over the gone view.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-CONTENTS-ARMS.md.
 */
internal fun contentsArmsChecks(seed: File) {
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

    // --- 939. M6, contents arms, step 885
    // (docs/M6-CONTENTS-ARMS.md).
    check("contents arms: doc referenced") {
        activity.contains("M6-CONTENTS-ARMS")
    }
    check("contents arms: helper drops delete pending only") {
        block("private fun disarmTaskContentsDeleteConfirm()", 200).let {
            it.contains("taskDeletePending = null") &&
                !it.contains("taskCopy") &&
                !it.contains("taskMove") &&
                !it.contains("taskDeleteArmed")
        }
    }
    check("contents arms: FILTER disarms delete confirm") {
        block("Step 885 — FILTER overwrites", 900)
            .contains("disarmTaskContentsDeleteConfirm()")
    }
    check("contents arms: REFRESH disarms delete confirm") {
        block("Step 885 — every path below rewrites", 700)
            .contains("disarmTaskContentsDeleteConfirm()")
    }
    check("contents arms: fetch landings disarm") {
        block("Step 885 — the landing clears", 500)
            .contains("disarmTaskContentsDeleteConfirm()") &&
            block("Step 885 — the failure line", 500)
                .contains("disarmTaskContentsDeleteConfirm()")
    }
    check("contents arms: sound landings disarm contents sink") {
        count("disarmTaskContentsDeleteConfirm()") >= 8 &&
            block("Step 885 — the contents sink", 600)
                .contains("disarmTaskContentsDeleteConfirm()")
    }
    check("contents arms: close drops filter keyboards") {
        block("Step 885 — a keyboard standing on", 900).let {
            it.contains("LoginFormField.TASK_CONTENTS_FILTER") &&
                it.contains("LoginFormField.TASK_DESTINATION_FILTER") &&
                it.contains("keyboardField = null")
        }
    }
    check("contents arms: switches close contents whole") {
        count("closeTaskContents()") >= 5 &&
            block("private fun openObjectInspect(objectId: UUID)", 2600)
                .contains("closeTaskContents()") &&
            block("private fun closeInspectPanel()", 2200)
                .contains("closeTaskContents()")
    }
    check("contents arms: radio and picker pins stand") {
        block("TaskInventoryPanelHit.Delete -> {", 1400).let {
            it.contains("taskCopyArmed = false") &&
                it.contains("taskMoveArmed = false")
        } && block("TaskDestinationFilterHit.Back -> {", 400).let {
            it.contains("taskCopyFolderOpen = false") &&
                !it.contains("taskCopyPending = null")
        }
    }
    check("contents arms: fetch judging pins stand") {
        count("if (taskContentsObjectId == objectId) {") >= 2 &&
            activity.contains("taskContentsStatusAfterTimeout(") &&
            block("private fun openTaskContents(objectId: UUID)", 900).let {
                it.contains("taskDeleteArmed = false") &&
                    it.contains("taskContentsFilterQuery = \"\"")
            }
    }
    inspectArmsChecks(seed)
}
