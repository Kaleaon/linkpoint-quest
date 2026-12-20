package app.linkpoint.quest.tools

import app.linkpoint.core.model.MuteEntry
import app.linkpoint.core.model.ObjectPayPrice
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.xr.LedgerRow
import app.linkpoint.quest.xr.MuteKind
import app.linkpoint.quest.xr.MuteListFetchResult
import app.linkpoint.quest.xr.MuteListPanelMode
import app.linkpoint.quest.xr.MuteListPanelState
import app.linkpoint.quest.xr.MuteListSeed
import app.linkpoint.quest.xr.MutedObjectRow
import app.linkpoint.quest.xr.Nameplate
import app.linkpoint.quest.xr.ObjectInspectEntry
import app.linkpoint.quest.xr.ObjectInspectPanelState
import app.linkpoint.quest.xr.ObjectPayNotice
import app.linkpoint.quest.xr.ObjectPayPanelState
import app.linkpoint.quest.xr.PayNotice
import app.linkpoint.quest.xr.PendingObjectPayment
import app.linkpoint.quest.xr.PendingPayment
import app.linkpoint.quest.xr.RadarDot
import app.linkpoint.quest.xr.RadarPanelState
import app.linkpoint.quest.xr.RadarPlot
import app.linkpoint.quest.xr.RadarRow
import app.linkpoint.quest.xr.Resident
import app.linkpoint.quest.xr.ResidentPresence
import app.linkpoint.quest.xr.TransactionLedger
import app.linkpoint.quest.xr.TransactionLedgerEntry
import app.linkpoint.quest.xr.TransactionTotals
import app.linkpoint.quest.xr.TransactionsPanelState
import app.linkpoint.quest.xr.VrBalance
import app.linkpoint.quest.xr.VrMute
import app.linkpoint.quest.xr.VrObjectInspect
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 566 (M6 step 512)
 * lives in its own file, like sections
 * 332-565. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-511 redacted the login,
 * capture, keyboard, conversation,
 * stored-log, script-dialog, friendship,
 * teleport, offer, group, classified,
 * membership, title, group-search,
 * profile, search, notes, notecard,
 * inventory, landmark, history and
 * saved-account types, but the radar,
 * mute-list, object-inspect, pay and
 * transactions types still exposed
 * their text: resident and muted names,
 * object names and descriptions, payee
 * names, typed filter queries and
 * statuses, transaction descriptions,
 * and amounts and balances. All now
 * stand redacted; the fields still
 * carry the real values. No check
 * claims a radar, mute list, object,
 * payment or ledger was read on a
 * headset. Docs:
 * docs/M6-RADAR-MUTE-INSPECT-PAY-TRANSACTIONS-SECRET-TOSTRING.md.
 */
internal fun radarMuteInspectPayTransactionsSecretToStringChecks(
    seed: File,
) {
    // --- 566. M6, radar / mute-list /
    // object-inspect / pay / transactions
    // secret toString, step 512
    // (docs/M6-RADAR-MUTE-INSPECT-PAY-TRANSACTIONS-SECRET-TOSTRING.md).
    val id = UUID(0L, 512L)
    val dot = RadarDot(
        id, 1f, 2f, 3f, "name-secret", true,
    )
    val row = RadarRow(id, "name-secret", 3f, true)
    check("radar dot and row words hide name") {
        !dot.toString().contains("secret") &&
            dot.toString()
                .contains("displayName=<redacted>") &&
            !row.toString().contains("secret") &&
            row.toString().contains("name=<redacted>") &&
            dot.displayName == "name-secret" &&
            row.name == "name-secret"
    }
    val plot = RadarPlot(listOf(dot), 7)
    val radarState = RadarPanelState(
        plot = plot, rows = listOf(row),
        status = "status-secret",
        filterQuery = "filter-secret",
        matchedCount = 1, listedCount = 7,
    )
    check("radar plot and panel words hide names") {
        !plot.toString().contains("secret") &&
            plot.toString()
                .contains("dots=<redacted:1>") &&
            plot.toString().contains("totalInRange=7") &&
            !radarState.toString().contains("secret") &&
            radarState.toString()
                .contains("rows=<redacted:1>") &&
            radarState.toString()
                .contains("filterQuery=<redacted>") &&
            radarState.toString()
                .contains("listedCount=7") &&
            radarState.filterQuery == "filter-secret"
    }
    val resident = Resident(
        id, Vec3(1f, 2f, 3f), 4f,
        "name-secret", true,
    )
    val plate = Nameplate(
        id, "plate-secret", Vec3(1f, 2f, 3f),
        Quat(0f, 0f, 0f, 1f), 1f, 0.2f, true,
        subText = "group-secret",
    )
    val presence = ResidentPresence(
        listOf(resident), listOf(plate),
    )
    check("presence words hide resident names") {
        !resident.toString().contains("secret") &&
            resident.toString()
                .contains("displayName=<redacted>") &&
            !plate.toString().contains("secret") &&
            plate.toString().contains("text=<redacted>") &&
            plate.toString()
                .contains("subText=<redacted>") &&
            !presence.toString().contains("secret") &&
            presence.toString()
                .contains("residents=<redacted:1>") &&
            plate.text == "plate-secret"
    }
    val mute = VrMute(
        mutedObjectIds = setOf(id),
        mutedResidentIds = setOf(id),
    )
    val mutedRow = MutedObjectRow(
        id, "muted-secret", true, MuteKind.RESIDENT,
    )
    check("mute words hide who is muted") {
        mute.toString()
            .contains("mutedObjectIds=<redacted:1>") &&
            mute.toString()
                .contains("mutedResidentIds=<redacted:1>") &&
            mute.toString()
                .contains("mutedGroupIds=<redacted:0>") &&
            !mutedRow.toString().contains("secret") &&
            mutedRow.toString()
                .contains("name=<redacted>") &&
            mutedRow.name == "muted-secret"
    }
    val muteState = MuteListPanelState(
        mode = MuteListPanelMode.LIST,
        rows = listOf(mutedRow), row = mutedRow,
        status = "status-secret",
        filterQuery = "filter-secret",
        listedCount = 1, totalCount = 9,
        detailFilterQuery = "detail-secret",
    )
    check("mute panel word hides names, queries") {
        val word = muteState.toString()
        !word.contains("secret") &&
            word.contains("rows=<redacted:1>") &&
            word.contains("row=<redacted>") &&
            word.contains("status=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains("detailFilterQuery=<redacted>") &&
            word.contains("totalCount=9") &&
            muteState.filterQuery == "filter-secret"
    }
    val muteSeed = MuteListSeed(
        objectIds = setOf(id),
        entries = listOf(
            MuteEntry(id, "muted-secret"),
        ),
        crc = 42L, rawText = "raw-secret",
    )
    val muteFetch = MuteListFetchResult(
        seed = muteSeed, failed = "failed-secret",
    )
    check("mute seed and fetch words hide list") {
        !muteSeed.toString().contains("secret") &&
            muteSeed.toString()
                .contains("entries=<redacted:1>") &&
            muteSeed.toString()
                .contains("rawText=<redacted>") &&
            muteSeed.toString().contains("crc=42") &&
            !muteFetch.toString().contains("secret") &&
            muteFetch.toString()
                .contains("seed=<redacted>") &&
            muteFetch.toString()
                .contains("failed=<redacted>") &&
            muteSeed.rawText == "raw-secret"
    }
    val entry = ObjectInspectEntry(
        objectId = id, ownerId = id, groupId = id,
        name = "object-secret",
        description = "desc-secret",
        salePrice = 25,
    )
    check("inspect entry word hides name, desc") {
        val word = entry.toString()
        !word.contains("secret") &&
            word.contains("name=<redacted>") &&
            word.contains("description=<redacted>") &&
            word.contains("salePrice=25") &&
            entry.name == "object-secret" &&
            entry.description == "desc-secret"
    }
    val inspect = VrObjectInspect(
        entries = mapOf(id to entry),
        loading = setOf(id),
        payPrices = mapOf(
            id to ObjectPayPrice(id, 987654, listOf(1)),
        ),
    )
    check("inspect word hides objects, prices") {
        val word = inspect.toString()
        !word.contains("secret") &&
            !word.contains("987654") &&
            word.contains("entries=<redacted:1>") &&
            word.contains("payPrices=<redacted:1>") &&
            inspect.entries[id]?.name == "object-secret"
    }
    val inspectState = ObjectInspectPanelState(
        entry = entry,
        ownerName = "owner-secret",
        creatorName = "creator-secret",
        groupName = "group-secret",
        status = "status-secret",
        buyPendingPrice = 987654,
        descriptionFilterQuery = "filter-secret",
    )
    check("inspect panel word hides names, query") {
        val word = inspectState.toString()
        !word.contains("secret") &&
            !word.contains("987654") &&
            word.contains("entry=<redacted>") &&
            word.contains("ownerName=<redacted>") &&
            word.contains("buyPendingPrice=<redacted>") &&
            word.contains(
                "descriptionFilterQuery=<redacted>",
            ) &&
            inspectState.ownerName == "owner-secret"
    }
    val pending = PendingPayment(id, 987654)
    val notices = listOf(
        PayNotice.Confirmed(id, 987654),
        PayNotice.Failed(id, 987654),
        PayNotice.Received(id, 987654),
        PayNotice.Sent(id, 987654),
    )
    check("pay words hide the amount") {
        !pending.toString().contains("987654") &&
            pending.toString()
                .contains("amount=<redacted>") &&
            notices.none {
                it.toString().contains("987654")
            } &&
            notices.all {
                it.toString().contains("amount=<redacted>")
            } &&
            pending.amount == 987654
    }
    val objectPending = PendingObjectPayment(
        id, 987654, "object-secret",
    )
    val objectNotices = listOf(
        ObjectPayNotice.Confirmed(
            id, 987654, "object-secret",
        ),
        ObjectPayNotice.Failed(
            id, 987654, "object-secret",
        ),
    )
    check("object pay words hide name, amount") {
        !objectPending.toString().contains("secret") &&
            !objectPending.toString().contains("987654") &&
            objectPending.toString()
                .contains("name=<redacted>") &&
            objectNotices.none {
                it.toString().contains("secret") ||
                    it.toString().contains("987654")
            } &&
            objectPending.name == "object-secret" &&
            objectPending.amount == 987654
    }
    val payState = ObjectPayPanelState(
        payPrice = ObjectPayPrice(id, 987654, listOf(1)),
        objectName = "object-secret",
        selected = 987654,
        customDraft = "987654",
        status = "status-secret",
    )
    check("object pay panel word hides draft") {
        val word = payState.toString()
        !word.contains("secret") &&
            !word.contains("987654") &&
            word.contains("payPrice=<redacted>") &&
            word.contains("objectName=<redacted>") &&
            word.contains("selected=<redacted>") &&
            word.contains("customDraft=<redacted>") &&
            payState.customDraft == "987654"
    }
    val ledgerEntry = TransactionLedgerEntry(
        typeCode = 5000, incoming = false,
        counterpartId = id,
        counterpartIsGroup = false,
        signedAmount = -987654,
        balanceAfter = 987654,
        atEpochMs = 123L, success = true,
        description = "memo-secret",
    )
    check("ledger entry word hides memo, amounts") {
        val word = ledgerEntry.toString()
        !word.contains("secret") &&
            !word.contains("987654") &&
            word.contains("signedAmount=<redacted>") &&
            word.contains("balanceAfter=<redacted>") &&
            word.contains("description=<redacted>") &&
            word.contains("typeCode=5000") &&
            ledgerEntry.description == "memo-secret" &&
            ledgerEntry.signedAmount == -987654L
    }
    val totals = TransactionTotals(987654, 987653, 3)
    val ledger = TransactionLedger(listOf(ledgerEntry))
    val ledgerRow = LedgerRow("row-secret", false)
    check("totals, ledger and row words hide text") {
        !totals.toString().contains("98765") &&
            totals.toString().contains("earned=<redacted>") &&
            totals.toString().contains("count=3") &&
            !ledger.toString().contains("secret") &&
            ledger.toString()
                .contains("entries=<redacted:1>") &&
            !ledgerRow.toString().contains("secret") &&
            ledgerRow.toString()
                .contains("text=<redacted>") &&
            totals.earned == 987654L &&
            ledgerRow.text == "row-secret"
    }
    val transactionsState = TransactionsPanelState(
        rows = listOf(ledgerRow),
        summary = "summary-secret",
        status = "status-secret",
        filterQuery = "filter-secret",
        listedCount = 5, matchedCount = 1,
    )
    val balance = VrBalance(987654)
    check("transactions panel and balance hide text") {
        val word = transactionsState.toString()
        !word.contains("secret") &&
            word.contains("rows=<redacted:1>") &&
            word.contains("summary=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains("listedCount=5") &&
            !balance.toString().contains("987654") &&
            balance.toString()
                .contains("balance=<redacted>") &&
            VrBalance().toString()
                .contains("balance=null") &&
            balance.balance == 987654
    }
    check("a list of the states hides every text") {
        !listOf(
            dot, row, plot, radarState, resident,
            plate, presence, mute, mutedRow,
            muteState, muteSeed, muteFetch, entry,
            inspect, inspectState, pending,
            objectPending, payState, ledgerEntry,
            totals, ledger, ledgerRow,
            transactionsState, balance,
        ).toString().contains("secret")
    }
    check("all thirty words are overridden") {
        val xr = "app/src/main/kotlin/app/linkpoint/" +
            "quest/xr/"
        fun overrides(file: String): Int =
            File(seed, xr + file).readText()
                .split("override fun toString").size - 1
        overrides("VrRadar.kt") == 4 &&
            overrides("ResidentPresence.kt") == 3 &&
            overrides("VrMute.kt") == 1 &&
            overrides("VrMuteList.kt") == 1 &&
            overrides("VrMuteListPanel.kt") == 1 &&
            overrides("MuteListFetch.kt") == 2 &&
            overrides("VrObjectInspect.kt") == 2 &&
            overrides("VrObjectInspectPanel.kt") == 1 &&
            overrides("VrPay.kt") == 5 &&
            overrides("VrObjectPay.kt") == 3 &&
            overrides("VrObjectPayPanel.kt") == 1 &&
            overrides("VrTransactions.kt") == 4 &&
            overrides("VrTransactionsPanel.kt") == 1 &&
            overrides("VrBalance.kt") == 1
    }
}
