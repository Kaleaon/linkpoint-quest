package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 940 (M6 step 886)
 * lives in its own file, like sections
 * 332-939. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 885's candidate — the same
 * transient family in remaining root-view
 * switches (inspect view status/arms across
 * contents/panel switches and landings
 * writing inspect status over a switch), for
 * state judging neither identity nor
 * generation. Already stood, now pinned:
 * BACK / panel close / inspector switch /
 * region change / fresh login clear the
 * inspector whole (arms, drafts, sub-views,
 * status, filter), REFRESH disarms all
 * nine, Prev / Next keep the status, the
 * contents / pay / media excursions carry
 * their own status and preserve the naming
 * line on BACK, the notice landings judge
 * the open object, and the record landing /
 * timeout rewrite only their own loading
 * narration. The real set: the nine
 * confirms (BUY / TAKE / TAKE COPY / DELETE
 * / RETURN / DUPLICATE / DELINK + the
 * RENAME / EDIT drafts) were not a radio —
 * latching one overwrote the one naming
 * line while the rest stood lit, so their
 * second tap fired unseen; FILTER, HIDE,
 * the pay send, the keyboard DONEs and the
 * five notice landings (behind the pay /
 * media sub-view too) overwrote the same
 * line the same way. Shell-owned, no SEAM.
 * Docs: docs/M6-INSPECT-ARMS.md.
 */
internal fun inspectArmsChecks(seed: File) {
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

    // --- 940. M6, inspect arms, step 886
    // (docs/M6-INSPECT-ARMS.md).
    check("inspect arms: doc referenced") {
        activity.contains("M6-INSPECT-ARMS")
    }
    check("inspect arms: helper drops all nine, keep spares one") {
        block("private fun disarmInspectArms(keep: String? = null)", 900).let {
            it.contains("buyArm = buyArm.disarm()") &&
                it.contains("takeArm = takeArm.disarm()") &&
                it.contains("takeCopyArm = takeCopyArm.disarm()") &&
                it.contains("deleteArm = deleteArm.disarm()") &&
                it.contains("returnArm = returnArm.disarm()") &&
                it.contains("duplicateArm = duplicateArm.disarm()") &&
                it.contains("delinkArm = delinkArm.disarm()") &&
                it.contains("clearObjectRename()") &&
                it.contains("clearObjectDescriptionEdit()") &&
                it.contains("keep != \"buy\"") &&
                it.contains("keep != \"rename\"")
        }
    }
    check("inspect arms: nine latches are a radio") {
        listOf(
            "buy", "take", "takeCopy", "delete", "return",
            "duplicate", "delink", "rename", "description",
        ).all { count("disarmInspectArms(keep = \"$it\")") >= 1 } &&
            count("disarmInspectArms(") >= 20
    }
    check("inspect arms: FILTER and HIDE disarm") {
        block("ObjectInspectPanelHit.Filter -> {", 900)
            .contains("disarmInspectArms()") &&
            block("ObjectInspectPanelHit.Hide -> {", 1800)
                .contains("disarmInspectArms()")
    }
    check("inspect arms: pay send disarms") {
        block("pendingObjectPayment = PendingObjectPayment", 700)
            .contains("disarmInspectArms()")
    }
    check("inspect arms: five notice landings disarm, keyboard draft spared") {
        listOf(
            "private fun showBuyOnInspect",
            "private fun showTakeOnInspect",
            "private fun showDeleteOnInspect",
            "private fun showReturnOnInspect",
            "private fun showObjectPayOnInspect",
        ).all {
            block(it, 900).let { b ->
                b.contains("inspectObjectId != objectId") &&
                    b.contains("disarmInspectArms(") &&
                    b.contains("LoginFormField.OBJECT_NAME") &&
                    b.contains("LoginFormField.OBJECT_DESCRIPTION")
            }
        }
    }
    check("inspect arms: keyboard DONEs disarm, own draft kept") {
        block("keyboardField == LoginFormField.OBJECT_DESCRIPTION_FILTER", 500)
            .contains("disarmInspectArms()") &&
            block("keyboardField == LoginFormField.OBJECT_NAME) {", 500)
                .contains("disarmInspectArms(keep = \"rename\")") &&
            block("keyboardField == LoginFormField.OBJECT_DESCRIPTION) {", 500)
                .contains("disarmInspectArms(keep = \"description\")")
    }
    check("inspect arms: switches close inspector whole pins stand") {
        block("private fun closeInspectPanel()", 4200).let {
            it.contains("buyArm = buyArm.disarm()") &&
                it.contains("delinkArm = delinkArm.disarm()") &&
                it.contains("clearObjectRename()") &&
                it.contains("closeTaskContents()") &&
                it.contains("closePayObjectView()") &&
                it.contains("closeMediaControlsView()")
        } && block("private fun openObjectInspect(objectId: UUID)", 4200).let {
            it.contains("buyArm = buyArm.disarm()") &&
                it.contains("closeTaskContents()")
        }
    }
    check("inspect arms: REFRESH and paging pins stand") {
        block("ObjectInspectPanelHit.Refresh -> {", 4200).let {
            it.contains("buyArm = buyArm.disarm()") &&
                it.contains("delinkArm = delinkArm.disarm()") &&
                it.contains("clearObjectDescriptionEdit()") &&
                it.contains("refreshObjectInspect()")
        } && block("ObjectInspectPanelHit.Prev -> {", 300)
            .let { !it.contains("inspectStatus =") }
    }
    check("inspect arms: record landing and timeout narration pins stand") {
        activity.contains("recordStatusAfterLanding(") &&
            activity.contains("recordStatusAfterTimeout(") &&
            block("TaskInventoryPanelHit.Back -> {", 300)
                .contains("inspectOpen = true")
    }
    profileStatusArmsChecks(seed)
}
