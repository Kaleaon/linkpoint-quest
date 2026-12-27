package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 952 (M6 step 898)
 * lives in its own file, like sections
 * 332-951. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 897's candidate — the
 * inventory / radar / chat sub-views'
 * arms across their status writers and
 * landings, and any confirm named by a
 * line another surface's landing can
 * write. Already stood, now pinned:
 * the inventory arms are a radio and
 * switches / landings disarm the button
 * confirms (steps 884 / 893), picker
 * picks keep across a refused
 * destination send by design (step
 * 896's contents rule), radar switches
 * disarm both arms (step 882), chat
 * carries no confirm and the invite
 * ACCEPT drops its arm on refusal
 * (step 891). The real set: every
 * refused inventory button confirm
 * (delete mark, rename and new-folder
 * arm + draft — send, keyboard-DONE
 * and row refusals alike) and the
 * radar offer / request send refusals
 * kept their arms lit under the
 * refusal line, so the next tap fired
 * unnamed once the connection or state
 * moved. Shell-owned, no SEAM. Docs:
 * docs/M6-INVENTORY-RADAR-CHAT-STATUS-
 * ARMS.md.
 */
internal fun inventoryRadarChatStatusArmsChecks(seed: File) {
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

    // --- 952. M6, inventory / radar / chat
    // status arms, step 898
    // (docs/M6-INVENTORY-RADAR-CHAT-STATUS-
    // ARMS.md).
    check("inv radar chat arms: doc referenced") {
        activity.contains("M6-INVENTORY-RADAR-CHAT-STATUS-ARMS")
    }
    check("inv radar chat arms: helpers disarm first") {
        block("private fun refuseInventoryConfirm(", 400).let {
            val disarm = it.indexOf("disarmInventoryButtonConfirms()")
            val write = it.indexOf("inventoryStatus = text")
            disarm >= 0 && write > disarm
        } && block("private fun refuseRadarOffer(", 500).let {
            val disarm = it.indexOf("lureArmed = false")
            val write = it.indexOf("radarStatus = text")
            disarm >= 0 && write > disarm &&
                it.contains("lureDraft = \"\"")
        } && block("private fun refuseRadarRequest(", 500).let {
            val disarm = it.indexOf("requestArmed = false")
            val write = it.indexOf("radarStatus = text")
            disarm >= 0 && write > disarm &&
                it.contains("requestDraft = \"\"")
        }
    }
    check("inv radar chat arms: delete refusals") {
        count(
            block("private fun deleteInventoryItem(", 700),
            "refuseInventoryConfirm(",
        ) == 1 && count(
            block("private fun deleteInventoryFolder(", 1400),
            "refuseInventoryConfirm(",
        ) == 2
    }
    check("inv radar chat arms: rename refusals") {
        count(
            block("private fun renameInventoryItem(", 900),
            "refuseInventoryConfirm(",
        ) == 2 && count(
            block("private fun renameInventoryFolder(", 900),
            "refuseInventoryConfirm(",
        ) == 2
    }
    check("inv radar chat arms: create refusals") {
        count(
            block("private fun createInventoryFolder(", 1100),
            "refuseInventoryConfirm(",
        ) == 3
    }
    check("inv radar chat arms: done and row refusals") {
        count(activity, "refuseInventoryConfirm(") == 19 &&
            activity.contains(
                "refuseInventoryConfirm(folderTap.reason)",
            ) && activity.contains(
                "refuseInventoryConfirm(deleteTap.reason)",
            )
    }
    check("inv radar chat arms: radar send refusals") {
        count(
            block("private fun offerTeleportFromRadar(", 1500),
            "refuseRadarOffer(",
        ) == 1 && count(
            block("private fun requestTeleportFromRadar(", 1500),
            "refuseRadarRequest(",
        ) == 1
    }
    check("inv radar chat arms: picker picks stood") {
        block("private fun moveInventoryItem(", 700).let {
            it.contains("moveFolderStatus = \"NOT CONNECTED\"") &&
                !it.contains("refuseInventoryConfirm")
        } && block("private fun giveInventoryItem(", 700).let {
            it.contains("giveRecipientStatus = \"NOT CONNECTED\"") &&
                !it.contains("refuseInventoryConfirm")
        }
    }
    check("inv radar chat arms: radar switches stood") {
        block("private fun disarmRadarArms() {", 500).let {
            it.contains("lureArmed = false") &&
                it.contains("requestArmed = false")
        } && count(activity, "disarmRadarArms()") >= 4
    }
    check("inv radar chat arms: chat stood") {
        block("private fun acceptSelectedChatSessionInvite() {", 1600)
            .let {
                it.contains("chatInviteArmedSessionId = null") &&
                    it.contains("chatInviteListStatus = \"NOT CONNECTED\"")
            } && block("private fun sendChatDraft() {", 700)
            .contains("chatStatus = \"NOTHING TO SEND\"")
    }
    profileLandmarkStatusArmsChecks(seed)
}
