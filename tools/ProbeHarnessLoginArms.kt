package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.VrAlwaysRun
import java.io.File

/**
 * ProbeHarness section 926 (M6 step 872)
 * lives in its own file, like sections
 * 332-925. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 871's candidate — the
 * inspector and its arms, the media
 * keyboard mirror, always-run and the
 * resident-teleport pending across a
 * fresh login and Exit VR. Fresh login
 * already closed the inspector whole,
 * forgot always-run and cleared the
 * pending; Exit VR disarmed the arms
 * through closeChatPanel and cleared
 * the pending. The real set was the
 * media mirror standing on both legs
 * (password included), the selected
 * local id never deselected on the
 * panel close Exit VR rides, and Exit
 * VR forgetting a standing always-run
 * ON without telling the grid — same
 * login, so the avatar ran under an
 * OFF button. Shell-owned, no SEAM.
 * Docs: docs/M6-LOGIN-ARMS.md.
 */
internal fun loginArmsChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    val login = activity
        .substringAfter("private fun onLoginClicked() {")
        .substringBefore("val facts = result.region")
    val panelClose = activity
        .substringAfter("private fun closeChatPanel() {")
        .substringBefore("private fun onChatToggle()")
    val vr = activity
        .substringAfter("private fun onVrClicked() {")
        .substringBefore("private fun onLoginClicked()")

    // --- 926. M6, login arms, step 872
    // (docs/M6-LOGIN-ARMS.md).
    check("login arms: doc referenced") {
        activity.contains("M6-LOGIN-ARMS")
    }
    check("login arms: fresh login inspector whole") {
        listOf(
            "inspectOpen = false",
            "inspectObjectId = null",
            "inspectSelectedLocalId = null",
            "objectInspect = VrObjectInspect.EMPTY",
            "buyArm = buyArm.disarm()",
            "takeArm = takeArm.disarm()",
            "takeCopyArm = takeCopyArm.disarm()",
            "deleteArm = deleteArm.disarm()",
            "returnArm = returnArm.disarm()",
            "duplicateArm = duplicateArm.disarm()",
            "delinkArm = delinkArm.disarm()",
            "clearObjectRename()",
            "clearObjectDescriptionEdit()",
            "closePayObjectView()",
            "closeMediaControlsView()",
        ).all { login.contains(it) } &&
            !login.contains("deselectObject")
    }
    check("login arms: fresh login media mirror goes") {
        login.contains(
            "keyboardField = null\n" +
                "                        keyboard.reset()",
        ) && login.contains("clearMediaKeyboard()")
    }
    check("login arms: panel close mirror goes") {
        panelClose.contains(
            "stopTyping()\n" +
                "        keyboardField = null\n" +
                "        keyboard.reset()\n" +
                "        clearMediaKeyboard()",
        )
    }
    check("login arms: panel close deselects selection") {
        panelClose.contains(
            "inspectStatusError = false",
        ) && panelClose.contains(
            "inspectSelectedLocalId?.let { " +
                "regionConnect?.deselectObject(it) }\n" +
                "        inspectSelectedLocalId = null",
        )
    }
    check("login arms: panel close arms pinned") {
        listOf(
            "buyArm = buyArm.disarm()",
            "takeArm = takeArm.disarm()",
            "takeCopyArm = takeCopyArm.disarm()",
            "deleteArm = deleteArm.disarm()",
            "returnArm = returnArm.disarm()",
            "duplicateArm = duplicateArm.disarm()",
            "delinkArm = delinkArm.disarm()",
            "clearObjectRename()",
            "clearObjectDescriptionEdit()",
            "closePayObjectView()",
            "closeMediaControlsView()",
            "closeTaskContents()",
        ).all { panelClose.contains(it) }
    }
    check("login arms: Exit VR always-run told or kept") {
        vr.contains(
            "if (!alwaysRun.enabled ||\n" +
                "                        regionConnect" +
                "?.setAlwaysRun(false) == true\n" +
                "                    ) {\n" +
                "                        alwaysRun = " +
                "VrAlwaysRun.EMPTY\n" +
                "                    }",
        ) &&
            !VrAlwaysRun.EMPTY.enabled &&
            VrAlwaysRun(true).next == false &&
            VrAlwaysRun.EMPTY.afterSuccessfulSend(false)
                .enabled == false
    }
    check("login arms: fresh login always-run forgotten") {
        login.contains("alwaysRun = VrAlwaysRun.EMPTY") &&
            !login.contains("setAlwaysRun")
    }
    check("login arms: resident pending both legs") {
        login.contains(
            "teleportToResidentPeer = null\n" +
                "                        " +
                "teleportToResidentName = null",
        ) && vr.contains(
            "teleportToResidentPeer = null\n" +
                "                    " +
                "teleportToResidentName = null",
        )
    }
    check("login arms: cache and sent money stand") {
        !panelClose.contains("objectInspect =") &&
            !panelClose.contains("derendered =") &&
            !panelClose.contains("pendingBuy =") &&
            !panelClose.contains("pendingObjectPayment =") &&
            vr.contains("closeChatPanel()")
    }
}
