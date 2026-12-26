package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.VrAlwaysRun
import java.io.File

/**
 * ProbeHarness section 925 (M6 step 871)
 * lives in its own file, like sections
 * 332-924. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 870's candidate — the
 * remaining activity transient state
 * across region change / kick /
 * teleport arrival. Most inspector
 * sends already refused a gone object
 * and the cache / derender / pending
 * money stood by design; the real set
 * was the inspector standing open with
 * its arms and sub-views (pay sends by
 * full id, no snapshot guard), the
 * selected local id deselected into
 * the new numbering, the media
 * keyboard mirror over a dead page,
 * the resident-teleport pending, and
 * always-run told to the old region
 * only. Shell-owned, no SEAM.
 * Docs: docs/M6-REGION-ARMS.md.
 */
internal fun regionArmsChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    val helper = activity
        .substringAfter(
            "private fun clearRegionTransientState" +
                "(nextSitState: VrSitState) {",
        )
        .substringBefore("\n    }\n")

    // --- 925. M6, region arms, step 871
    // (docs/M6-REGION-ARMS.md).
    check("region arms: doc referenced") {
        activity.contains("M6-REGION-ARMS")
    }
    check("region arms: inspector closes whole") {
        helper.contains(
            "inspectOpen = false\n" +
                "        inspectObjectId = null\n" +
                "        inspectOpenedPanel = false\n" +
                "        inspectStatus = \"\"\n" +
                "        inspectStatusError = false\n" +
                "        inspectRequestedAtMs = 0",
        )
    }
    check("region arms: selected local id forgotten, never deselected") {
        helper.contains("inspectSelectedLocalId = null") &&
            !helper.contains("deselectObject") &&
            activity.contains(
                "inspectSelectedLocalId?.let { " +
                    "regionConnect?.deselectObject(it) }",
            )
    }
    check("region arms: every arm disarms, drafts clear") {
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
        ).all { helper.contains(it) }
    }
    check("region arms: sub-views and filter close") {
        listOf(
            "clearObjectDescriptionFilter()",
            "closePayObjectView()",
            "closeMediaControlsView()",
            "closeTaskContents()",
        ).all { helper.contains(it) } &&
            helper.contains(
                "val hidePanel = inspectOpenedPanel ||\n" +
                    "            mediaKeyboardOpenedPanel",
            ) &&
            helper.contains("if (hidePanel) panelController?.hide()")
    }
    check("region arms: media mirror and its keyboard go") {
        helper.contains("clearMediaKeyboard()") &&
            listOf(
                "LoginFormField.MEDIA_PAGE",
                "LoginFormField.OBJECT_NAME",
                "LoginFormField.OBJECT_DESCRIPTION",
                "LoginFormField.OBJECT_DESCRIPTION_FILTER",
                "LoginFormField.PAY_OBJECT_AMOUNT",
            ).all { helper.contains(it) } &&
            helper.contains("keyboardField = null") &&
            helper.contains("keyboard.reset()")
    }
    check("region arms: resident teleport pending clears") {
        helper.contains(
            "teleportToResidentPeer = null\n" +
                "        teleportToResidentName = null",
        ) &&
            activity.contains("teleportToResidentArrivedLine(pendingName)")
    }
    check("region arms: always-run re-told or forgotten") {
        helper.contains(
            "if (alwaysRun.enabled &&\n" +
                "            regionConnect?.setAlwaysRun(true) != true\n" +
                "        ) {\n" +
                "            alwaysRun = VrAlwaysRun.EMPTY\n" +
                "        }",
        ) &&
            !VrAlwaysRun.EMPTY.enabled &&
            VrAlwaysRun.EMPTY.afterSuccessfulSend(true).enabled &&
            VrAlwaysRun(true).next == false &&
            VrAlwaysRun(true).buttonLabel == "ALWAYS RUN: ON"
    }
    check("region arms: gone guards and stands pinned") {
        activity.split("\"OBJECT GONE\"").size >= 11 &&
            !helper.contains("objectInspect =") &&
            !helper.contains("derendered =") &&
            !helper.contains("pendingBuy =") &&
            !helper.contains("pendingObjectPayment =") &&
            activity.contains("a region crossing keeps it")
    }
    check("region arms: four legs, one helper, seat stands") {
        activity.split("clearRegionTransientState(").size == 6 &&
            activity.contains("sitState.afterRegionChange()") &&
            helper.contains("mediaTapLocalId = null") &&
            helper.contains("mediaTouchLocalId = null")
    }
}
