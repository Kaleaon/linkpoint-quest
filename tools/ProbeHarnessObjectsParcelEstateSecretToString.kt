package app.linkpoint.quest.tools

import app.linkpoint.core.model.EstateCovenantInfo
import app.linkpoint.core.scene.MediaEntry
import app.linkpoint.core.scene.MediaVersion
import app.linkpoint.core.scene.ObjectMediaPlayback
import app.linkpoint.quest.session.ObjectMediaFetchRequest
import app.linkpoint.quest.session.ObjectMediaFetchResult
import app.linkpoint.quest.session.ParcelMediaClickDecision
import app.linkpoint.quest.session.ParcelMediaClickOutcome
import app.linkpoint.quest.xr.BuyNotice
import app.linkpoint.quest.xr.DeleteNotice
import app.linkpoint.quest.xr.EstateCovenantPanelState
import app.linkpoint.quest.xr.ObjectRow
import app.linkpoint.quest.xr.ObjectsPanelState
import app.linkpoint.quest.xr.ParcelAccessAddReply
import app.linkpoint.quest.xr.ParcelAccessAddSearch
import app.linkpoint.quest.xr.ParcelAccessKind
import app.linkpoint.quest.xr.ParcelAccessListEntry
import app.linkpoint.quest.xr.ParcelAccessPanelState
import app.linkpoint.quest.xr.ParcelAccessRow
import app.linkpoint.quest.xr.ParcelMusicPlan
import app.linkpoint.quest.xr.ParcelMusicPlanResult
import app.linkpoint.quest.xr.ParcelReturnArm
import app.linkpoint.quest.xr.ParcelStreamPlan
import app.linkpoint.quest.xr.PendingBuy
import app.linkpoint.quest.xr.PendingDelete
import app.linkpoint.quest.xr.PendingReturn
import app.linkpoint.quest.xr.PendingTake
import app.linkpoint.quest.xr.ReturnNotice
import app.linkpoint.quest.xr.TakeNotice
import app.linkpoint.quest.xr.VrEstateCovenant
import app.linkpoint.quest.xr.VrParcelAccess
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 567 (M6 step 513)
 * lives in its own file, like sections
 * 332-566. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-512 redacted the login,
 * capture, keyboard, conversation,
 * stored-log, script-dialog, friendship,
 * teleport, offer, group, classified,
 * membership, title, group-search,
 * profile, search, notes, notecard,
 * inventory, landmark, history,
 * saved-account, radar, mute-list,
 * object-inspect, pay and transactions
 * types, but the objects, parcel and
 * estate types still exposed their
 * text: object names and hover text,
 * typed filter queries and statuses,
 * who stands on a parcel's access
 * lists, typed add names, stream and
 * media addresses, and the estate
 * covenant and owner names. All now
 * stand redacted; the fields still
 * carry the real values. No check
 * claims an object, parcel or estate
 * was read on a headset. Docs:
 * docs/M6-OBJECTS-PARCEL-ESTATE-SECRET-TOSTRING.md.
 */
internal fun objectsParcelEstateSecretToStringChecks(
    seed: File,
) {
    // --- 567. M6, objects / parcel /
    // estate secret toString, step 513
    // (docs/M6-OBJECTS-PARCEL-ESTATE-SECRET-TOSTRING.md).
    val id = UUID(0L, 513L)
    val pendingBuy = PendingBuy(
        id, id, 987654, "object-secret",
    )
    val buyNotices = listOf(
        BuyNotice.Confirmed(id, 987654, "object-secret"),
        BuyNotice.Failed(id, 987654, "object-secret"),
    )
    check("buy words hide name, amount") {
        !pendingBuy.toString().contains("secret") &&
            !pendingBuy.toString().contains("987654") &&
            pendingBuy.toString()
                .contains("name=<redacted>") &&
            pendingBuy.toString()
                .contains("amount=<redacted>") &&
            buyNotices.none {
                it.toString().contains("secret") ||
                    it.toString().contains("987654")
            } &&
            pendingBuy.name == "object-secret" &&
            pendingBuy.amount == 987654
    }
    val pendingDelete = PendingDelete(
        id, "object-secret", 7L,
    )
    val deleteNotice = DeleteNotice.Confirmed(
        "object-secret",
    )
    check("delete words hide name") {
        !pendingDelete.toString().contains("secret") &&
            pendingDelete.toString()
                .contains("name=<redacted>") &&
            pendingDelete.toString()
                .contains("regionHandle=7") &&
            !deleteNotice.toString().contains("secret") &&
            deleteNotice.toString()
                .contains("name=<redacted>") &&
            pendingDelete.name == "object-secret"
    }
    val pendingReturn = PendingReturn(
        id, "object-secret", 7L, 8L,
    )
    val returnNotice = ReturnNotice.Confirmed(
        "object-secret",
    )
    check("return words hide name") {
        !pendingReturn.toString().contains("secret") &&
            pendingReturn.toString()
                .contains("name=<redacted>") &&
            pendingReturn.toString()
                .contains("sentAtMs=8") &&
            !returnNotice.toString().contains("secret") &&
            returnNotice.toString()
                .contains("name=<redacted>") &&
            pendingReturn.name == "object-secret"
    }
    val pendingTake = PendingTake(
        id, "object-secret", 7L,
    )
    val takeNotice = TakeNotice.Confirmed(
        "object-secret",
    )
    check("take words hide name") {
        !pendingTake.toString().contains("secret") &&
            pendingTake.toString()
                .contains("name=<redacted>") &&
            pendingTake.toString()
                .contains("regionHandle=7") &&
            !takeNotice.toString().contains("secret") &&
            takeNotice.toString()
                .contains("name=<redacted>") &&
            pendingTake.name == "object-secret"
    }
    val objectRow = ObjectRow(
        7L, id, "Prim", "hover-secret", 3f,
    )
    check("object row word hides hover text") {
        !objectRow.toString().contains("secret") &&
            objectRow.toString()
                .contains("hoverText=<redacted>") &&
            objectRow.toString().contains("kind=Prim") &&
            ObjectRow(7L, id, "Prim", null, 3f)
                .toString().contains("hoverText=null") &&
            objectRow.hoverText == "hover-secret"
    }
    val objectsState = ObjectsPanelState(
        rows = listOf(objectRow),
        header = "header-secret",
        status = "status-secret",
        filterQuery = "filter-secret",
        listedCount = 5, matchedCount = 1,
    )
    check("objects panel word hides rows, query") {
        val word = objectsState.toString()
        !word.contains("secret") &&
            word.contains("rows=<redacted:1>") &&
            word.contains("header=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains("listedCount=5") &&
            objectsState.filterQuery == "filter-secret"
    }
    val accessEntry = ParcelAccessListEntry(id, 7, 2L)
    val accessRow = ParcelAccessRow(
        ParcelAccessKind.BANNED, id,
    )
    val access = VrParcelAccess(
        regionName = "region-secret",
        parcelLocalId = 7,
        parcelName = "parcel-secret",
        allowed = listOf(accessEntry),
        banned = listOf(accessEntry),
        pending = setOf(1L),
    )
    check("access words hide lists, names") {
        !accessEntry.toString().contains("513") &&
            accessEntry.toString()
                .contains("agentId=<redacted>") &&
            accessEntry.toString().contains("flags=2") &&
            !accessRow.toString().contains("513") &&
            accessRow.toString()
                .contains("agentId=<redacted>") &&
            !access.toString().contains("secret") &&
            !access.toString().contains("513") &&
            access.toString()
                .contains("allowed=<redacted:1>") &&
            access.toString()
                .contains("banned=<redacted:1>") &&
            access.toString()
                .contains("pending=<redacted:1>") &&
            access.toString()
                .contains("parcelLocalId=7") &&
            VrParcelAccess().toString()
                .contains("allowed=null") &&
            access.parcelName == "parcel-secret" &&
            access.allowed?.first()?.agentId == id
    }
    val addSearch = ParcelAccessAddSearch(
        id, ParcelAccessKind.ALLOWED,
        "region-secret", 7, "name-secret", 8L,
    )
    val addReply = ParcelAccessAddReply(
        ParcelAccessKind.ALLOWED,
        "region-secret", 7, "name-secret", id,
    )
    check("access add words hide typed name") {
        !addSearch.toString().contains("secret") &&
            addSearch.toString()
                .contains("name=<redacted>") &&
            addSearch.toString()
                .contains("regionName=<redacted>") &&
            !addReply.toString().contains("secret") &&
            addReply.toString()
                .contains("name=<redacted>") &&
            addReply.toString().contains("matchId=$id") &&
            addSearch.name == "name-secret"
    }
    val accessState = ParcelAccessPanelState(
        access = access,
        names = mapOf(id to "name-secret"),
        pendingRemoval = accessRow,
        status = "status-secret",
    )
    val returnArm = ParcelReturnArm("region-secret", 7)
    check("access panel and return arm hide text") {
        val word = accessState.toString()
        !word.contains("secret") &&
            !word.contains("513") &&
            word.contains("access=<redacted>") &&
            word.contains("names=<redacted:1>") &&
            word.contains("pendingRemoval=<redacted>") &&
            word.contains("status=<redacted>") &&
            !returnArm.toString().contains("secret") &&
            returnArm.toString()
                .contains("regionName=<redacted>") &&
            returnArm.toString()
                .contains("parcelLocalId=7") &&
            accessState.names[id] == "name-secret"
    }
    val streamPlan = ParcelStreamPlan(
        "https://secret.example/stream", true, true, 0.5f,
    )
    val musicPlan = ParcelMusicPlan(
        streamPlan, streamPlan, 7000,
    )
    val musicResult = ParcelMusicPlanResult(
        musicPlan, 7f, "https://secret.example/stream",
    )
    check("parcel music words hide addresses") {
        !streamPlan.toString().contains("secret") &&
            streamPlan.toString()
                .contains("url=<redacted>") &&
            ParcelStreamPlan(null, false, false, 0f)
                .toString().contains("url=null") &&
            !musicPlan.toString().contains("secret") &&
            musicPlan.toString()
                .contains("music=<redacted>") &&
            musicPlan.toString()
                .contains("mediaSeekMs=7000") &&
            !musicResult.toString().contains("secret") &&
            musicResult.toString()
                .contains("plan=<redacted>") &&
            musicResult.toString()
                .contains("lastSeekUrl=<redacted>") &&
            streamPlan.url ==
                "https://secret.example/stream"
    }
    val covenant = VrEstateCovenant(
        info = EstateCovenantInfo(
            id, 7L, "estate-secret", id,
        ),
        regionName = "region-secret",
    )
    check("covenant word hides estate, region") {
        !covenant.toString().contains("secret") &&
            covenant.toString()
                .contains("info=<redacted>") &&
            covenant.toString()
                .contains("regionName=<redacted>") &&
            VrEstateCovenant().toString()
                .contains("info=null") &&
            covenant.info?.estateName == "estate-secret"
    }
    val covenantState = EstateCovenantPanelState(
        covenant = covenant,
        ownerName = "owner-secret",
        status = "status-secret",
    )
    check("covenant panel word hides owner, status") {
        val word = covenantState.toString()
        !word.contains("secret") &&
            word.contains("covenant=<redacted>") &&
            word.contains("ownerName=<redacted>") &&
            word.contains("status=<redacted>") &&
            covenantState.ownerName == "owner-secret"
    }
    val mediaRequest = ObjectMediaFetchRequest(
        id, "x-mv:secret", MediaVersion(7L, id),
    )
    val mediaResult = ObjectMediaFetchResult(
        id,
        listOf(
            MediaEntry(
                homeUrl = "https://secret.example/",
            ),
        ),
        "x-mv:secret", MediaVersion(7L, id),
    )
    check("object media words hide entries, version") {
        !mediaRequest.toString().contains("secret") &&
            mediaRequest.toString()
                .contains("versionString=<redacted>") &&
            mediaRequest.toString()
                .contains("version=<redacted>") &&
            !mediaResult.toString().contains("secret") &&
            mediaResult.toString()
                .contains("entries=<redacted:1>") &&
            mediaResult.entries.first()?.homeUrl ==
                "https://secret.example/"
    }
    val clickDecision = ParcelMediaClickDecision(
        ObjectMediaPlayback.newImpl(
            id, -1, id,
            MediaEntry(
                homeUrl = "https://secret.example/",
            ),
        ),
        ParcelMediaClickOutcome.DELIVERED,
    )
    check("parcel click word hides impl addresses") {
        !clickDecision.toString().contains("secret") &&
            clickDecision.toString()
                .contains("impl=<redacted>") &&
            clickDecision.toString()
                .contains("outcome=DELIVERED") &&
            clickDecision.impl.homeUrl ==
                "https://secret.example/"
    }
    check("a list of the states hides every text") {
        !listOf(
            pendingBuy, pendingDelete, pendingReturn,
            pendingTake, objectRow, objectsState,
            accessEntry, accessRow, access, addSearch,
            addReply, accessState, returnArm,
            streamPlan, musicPlan, musicResult,
            covenant, covenantState, mediaRequest,
            mediaResult, clickDecision,
        ).toString().contains("secret")
    }
    check("all twenty-six words are overridden") {
        val xr = "app/src/main/kotlin/app/linkpoint/" +
            "quest/xr/"
        val session = "app/src/main/kotlin/app/" +
            "linkpoint/quest/session/"
        fun overrides(path: String): Int =
            File(seed, path).readText()
                .split("override fun toString").size - 1
        overrides(xr + "VrObjectBuy.kt") == 3 &&
            overrides(xr + "VrObjectDelete.kt") == 2 &&
            overrides(xr + "VrObjectReturn.kt") == 2 &&
            overrides(xr + "VrObjectTake.kt") == 2 &&
            overrides(xr + "VrObjects.kt") == 1 &&
            overrides(xr + "VrObjectsPanel.kt") == 1 &&
            overrides(xr + "VrParcelAccess.kt") == 3 &&
            overrides(xr + "VrParcelAccessAdd.kt") == 2 &&
            overrides(xr + "VrParcelAccessPanel.kt") == 1 &&
            overrides(xr + "VrParcelReturn.kt") == 1 &&
            overrides(xr + "VrParcelMusic.kt") == 3 &&
            overrides(xr + "VrEstateCovenant.kt") == 1 &&
            overrides(xr + "VrEstateCovenantPanel.kt") == 1 &&
            overrides(session + "ObjectMediaFetch.kt") == 2 &&
            overrides(session + "ParcelMediaVideo.kt") == 1
    }
}
