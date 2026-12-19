package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.AnimationEntry
import app.linkpoint.quest.xr.AttachmentPickerPanelState
import app.linkpoint.quest.xr.AttachmentPointRow
import app.linkpoint.quest.xr.GestureEntry
import app.linkpoint.quest.xr.LoginFormHover
import app.linkpoint.quest.xr.VrOutfit
import app.linkpoint.quest.xr.VrWear
import app.linkpoint.quest.xr.VrWearables
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 569 (M6 step 515)
 * lives in its own file, like sections
 * 332-568. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-514 redacted the login,
 * capture, keyboard, conversation,
 * stored-log, script-dialog, friendship,
 * teleport, offer, group, classified,
 * membership, title, group-search,
 * profile, search, notes, notecard,
 * inventory, landmark, history,
 * saved-account, radar, mute-list,
 * object-inspect, pay, transactions,
 * objects, parcel, estate and media
 * types. The attachment-point picker,
 * outfit, wearables, animations and
 * gestures types still exposed their
 * text: the animation and gesture names,
 * the worn item id maps and set whole,
 * the picker row label, and the picker
 * panel's item title, rows, status and
 * typed filter query. All now stand
 * redacted; the fields still carry the
 * real values. No check claims wear was
 * read on a headset. Docs:
 * docs/M6-WEAR-OUTFIT-ANIMATION-GESTURE-SECRET-TOSTRING.md.
 */
internal fun wearOutfitAnimationGestureSecretToStringChecks(
    seed: File,
) {
    // --- 569. M6, wear / outfit /
    // animation / gesture secret
    // toString, step 515
    // (docs/M6-WEAR-OUTFIT-ANIMATION-GESTURE-SECRET-TOSTRING.md).
    val itemId = UUID(0L, 515L)
    val assetId = UUID(0L, 516L)
    val animation = AnimationEntry(
        itemId, assetId, "animation-secret",
    )
    check("animation word hides name") {
        !animation.toString().contains("secret") &&
            animation.toString()
                .contains("name=<redacted>") &&
            animation.toString()
                .contains("itemId=$itemId") &&
            animation.name == "animation-secret" &&
            animation.label == "animation-secret"
    }
    val gesture = GestureEntry(
        itemId, assetId, "gesture-secret",
    )
    check("gesture word hides name") {
        !gesture.toString().contains("secret") &&
            gesture.toString()
                .contains("name=<redacted>") &&
            gesture.toString()
                .contains("assetId=$assetId") &&
            gesture.name == "gesture-secret"
    }
    val wear = VrWear(mapOf(itemId to 3))
    check("wear word hides worn ids") {
        !wear.toString().contains(itemId.toString()) &&
            wear.toString()
                .contains("worn=<redacted:1>") &&
            wear.pointFor(itemId) == 3
    }
    val outfit = VrOutfit(setOf(itemId, assetId))
    check("outfit word hides worn ids") {
        !outfit.toString().contains(itemId.toString()) &&
            !outfit.toString()
                .contains(assetId.toString()) &&
            outfit.toString().contains(
                "wornAttachmentIds=<redacted:2>",
            ) &&
            outfit.isWornAttachment(itemId)
    }
    val wearables = VrWearables(
        mapOf(itemId to 4), lastSerial = 7L,
    )
    check("wearables word hides worn ids") {
        !wearables.toString()
            .contains(itemId.toString()) &&
            wearables.toString()
                .contains("worn=<redacted:1>") &&
            wearables.toString()
                .contains("lastSerial=7") &&
            wearables.typeFor(itemId) == 4
    }
    val row = AttachmentPointRow(3, "label-secret")
    check("picker row word hides label") {
        !row.toString().contains("secret") &&
            row.toString()
                .contains("label=<redacted>") &&
            row.toString().contains("pointId=3") &&
            row.label == "label-secret"
    }
    val panel = AttachmentPickerPanelState(
        title = "POINT FOR title-secret",
        rows = listOf(row),
        page = 1,
        pageCount = 7,
        hover = LoginFormHover(0.5f, 0.25f),
        status = "status-secret",
        statusError = true,
        filterQuery = "query-secret",
        listedCount = 56,
        matchedCount = 1,
    )
    check("picker panel word hides title, status, query") {
        val word = panel.toString()
        !word.contains("secret") &&
            word.contains("title=<redacted>") &&
            word.contains("rows=<redacted:1>") &&
            word.contains("status=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains("page=1") &&
            word.contains("matchedCount=1") &&
            panel.title == "POINT FOR title-secret" &&
            panel.filterQuery == "query-secret"
    }
    check("a list of the states hides every text") {
        val word = listOf(
            animation, gesture, wear, outfit,
            wearables, row, panel,
        ).toString()
        !word.contains("secret")
    }
    check("all seven words are overridden") {
        val xr = "app/src/main/kotlin/app/linkpoint/" +
            "quest/xr/"
        fun overrides(path: String): Int =
            File(seed, path).readText()
                .split("override fun toString").size - 1
        overrides(xr + "VrAnimations.kt") == 1 &&
            overrides(xr + "VrGestures.kt") == 1 &&
            overrides(xr + "VrWear.kt") == 1 &&
            overrides(xr + "VrOutfit.kt") == 1 &&
            overrides(xr + "VrWearables.kt") == 1 &&
            overrides(
                xr + "VrAttachmentPointPicker.kt",
            ) == 2
    }
}
