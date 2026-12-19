package app.linkpoint.quest.tools

import app.linkpoint.core.model.InventoryFolder
import app.linkpoint.core.model.InventoryItem
import app.linkpoint.core.model.InventoryState
import app.linkpoint.core.model.TaskInventoryItem
import app.linkpoint.quest.xr.GiveRecipientPanelState
import app.linkpoint.quest.xr.GiveRecipientRow
import app.linkpoint.quest.xr.InventoryEntry
import app.linkpoint.quest.xr.InventoryGiveSend
import app.linkpoint.quest.xr.InventoryPanelState
import app.linkpoint.quest.xr.LandmarkEntry
import app.linkpoint.quest.xr.LandmarkPanelState
import app.linkpoint.quest.xr.LoginPrefill
import app.linkpoint.quest.xr.MoveFolderPanelState
import app.linkpoint.quest.xr.MoveFolderRow
import app.linkpoint.quest.xr.SavedAccountsForget
import app.linkpoint.quest.xr.SavedAccountsForgetTap
import app.linkpoint.quest.xr.SavedAccountsPanelState
import app.linkpoint.quest.xr.TaskCopyPick
import app.linkpoint.quest.xr.TaskDeleteTap
import app.linkpoint.quest.xr.TaskInventoryFetchResult
import app.linkpoint.quest.xr.TaskInventoryPanelState
import app.linkpoint.quest.xr.TaskMovePick
import app.linkpoint.quest.xr.TeleportHistory
import app.linkpoint.quest.xr.TeleportHistoryEntry
import app.linkpoint.quest.xr.TeleportHistoryPanelState
import app.linkpoint.quest.xr.VrInventory
import app.linkpoint.quest.xr.VrTaskContents
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 565 (M6 step 511)
 * lives in its own file, like sections
 * 332-564. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-510 redacted the login,
 * capture, keyboard, conversation,
 * stored-log, script-dialog, friendship,
 * teleport, offer, group, classified,
 * membership, title, group-search,
 * profile, search, notes and notecard
 * types, but the inventory, landmark,
 * teleport-history and saved-accounts
 * types still exposed their text: folder
 * / item names and descriptions, typed
 * filter queries and statuses embedding
 * private names, landmark names, visited
 * regions, and the saved username (no
 * password is stored in these types at
 * all). All now stand redacted; the
 * fields still carry the real values.
 * No check claims an inventory, landmark,
 * history or account was read on a
 * headset. Docs:
 * docs/M6-INVENTORY-LANDMARK-HISTORY-ACCOUNTS-SECRET-TOSTRING.md.
 */
internal fun inventoryLandmarkHistoryAccountsSecretToStringChecks(
    seed: File,
) {
    // --- 565. M6, inventory / landmark /
    // teleport-history / saved-accounts
    // secret toString, step 511
    // (docs/M6-INVENTORY-LANDMARK-HISTORY-ACCOUNTS-SECRET-TOSTRING.md).
    val id = UUID(0L, 101L)
    val folder = InventoryFolder(
        id, null, "folder-secret", -1, 1,
    )
    val item = InventoryItem(
        id, id, "item-secret", 6, 6,
        "desc-secret", id,
    )
    val inventory = VrInventory(
        InventoryState(
            rootId = id,
            folders = mapOf(id to folder),
            items = mapOf(id to listOf(item)),
        ),
    )
    check("inventory word hides trunk names") {
        val word = inventory.toString()
        !word.contains("secret") &&
            word.contains("state=<redacted:1>") &&
            inventory.state.folders[id]?.name ==
            "folder-secret"
    }
    val folderEntry = InventoryEntry.Folder(folder)
    val itemEntry = InventoryEntry.Item(item)
    check("inventory entry words hide names") {
        !folderEntry.toString().contains("secret") &&
            folderEntry.toString()
                .contains("folder=<redacted>") &&
            !itemEntry.toString().contains("secret") &&
            itemEntry.toString()
                .contains("item=<redacted>") &&
            itemEntry.item.name == "item-secret"
    }
    val invState = InventoryPanelState(
        folderTitle = "title-secret",
        entries = listOf(folderEntry, itemEntry),
        status = "status-secret",
        mutedCount = 3,
        filterQuery = "filter-secret",
        listedCount = 2, totalCount = 9,
    )
    check("inventory panel word hides title, query") {
        val word = invState.toString()
        !word.contains("secret") &&
            word.contains("folderTitle=<redacted>") &&
            word.contains("entries=<redacted:2>") &&
            word.contains("status=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains("mutedCount=3") &&
            word.contains("totalCount=9") &&
            invState.filterQuery == "filter-secret"
    }
    val recipient = GiveRecipientRow(id, "label-secret")
    val giveSend = InventoryGiveSend(item, id)
    check("give row and send words hide names") {
        !recipient.toString().contains("secret") &&
            recipient.toString()
                .contains("label=<redacted>") &&
            !giveSend.toString().contains("secret") &&
            giveSend.toString()
                .contains("item=<redacted>") &&
            giveSend.item.name == "item-secret"
    }
    val giveState = GiveRecipientPanelState(
        rows = listOf(recipient),
        status = "status-secret",
        filterQuery = "filter-secret",
        listedCount = 4, matchedCount = 1,
    )
    check("give panel word hides status, query") {
        val word = giveState.toString()
        !word.contains("secret") &&
            word.contains("rows=<redacted:1>") &&
            word.contains("status=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains("listedCount=4") &&
            giveState.status == "status-secret"
    }
    val moveRow = MoveFolderRow(id, "label-secret")
    val moveState = MoveFolderPanelState(
        title = "title-secret",
        rows = listOf(moveRow),
        status = "status-secret",
        emptyText = "empty-secret",
        showFilter = true,
        filterQuery = "filter-secret",
        listedCount = 5, matchedCount = 1,
    )
    check("move row and panel words hide labels") {
        !moveRow.toString().contains("secret") &&
            moveRow.toString()
                .contains("label=<redacted>") &&
            !moveState.toString().contains("secret") &&
            moveState.toString()
                .contains("title=<redacted>") &&
            moveState.toString()
                .contains("rows=<redacted:1>") &&
            moveState.toString()
                .contains("filterQuery=<redacted>") &&
            moveState.toString()
                .contains("listedCount=5") &&
            moveState.title == "title-secret"
    }
    val landmark = LandmarkEntry(id, "name-secret")
    val landmarkState = LandmarkPanelState(
        entries = listOf(landmark),
        status = "status-secret",
        filterQuery = "filter-secret",
        listedCount = 1, totalCount = 7,
    )
    check("landmark words hide name, query") {
        !landmark.toString().contains("secret") &&
            landmark.toString()
                .contains("name=<redacted>") &&
            !landmarkState.toString()
                .contains("secret") &&
            landmarkState.toString()
                .contains("entries=<redacted:1>") &&
            landmarkState.toString()
                .contains("totalCount=7") &&
            landmark.name == "name-secret"
    }
    val historyEntry = TeleportHistoryEntry(
        "region-secret", 128, 64, 30, 123L,
    )
    val history = TeleportHistory(listOf(historyEntry))
    val historyState = TeleportHistoryPanelState(
        entries = listOf(historyEntry),
        status = "status-secret",
        filterQuery = "filter-secret",
        listedCount = 1, totalCount = 6,
    )
    check("history words hide visited region") {
        !historyEntry.toString().contains("secret") &&
            historyEntry.toString()
                .contains("region=<redacted>") &&
            historyEntry.toString().contains("x=128") &&
            !history.toString().contains("secret") &&
            history.toString()
                .contains("entries=<redacted:1>") &&
            !historyState.toString()
                .contains("secret") &&
            historyState.toString()
                .contains("filterQuery=<redacted>") &&
            historyEntry.region == "region-secret"
    }
    val account = LoginPrefill("agni", "user-secret")
    check("saved account word hides username") {
        val word = account.toString()
        !word.contains("secret") &&
            word.contains("grid=agni") &&
            word.contains("username=<redacted>") &&
            account.username == "user-secret"
    }
    val forget = SavedAccountsForget(
        armed = true, pending = account,
    )
    val firstTap = SavedAccountsForgetTap.FirstTap(account)
    val confirm = SavedAccountsForgetTap.Confirm(account)
    check("forget words hide the account") {
        !forget.toString().contains("secret") &&
            forget.toString()
                .contains("pending=<redacted>") &&
            forget.toString().contains("armed=true") &&
            !firstTap.toString().contains("secret") &&
            !confirm.toString().contains("secret") &&
            forget.pending?.username == "user-secret"
    }
    val accountsState = SavedAccountsPanelState(
        accounts = listOf(account),
        forget = forget,
        status = "status-secret",
        filterQuery = "filter-secret",
        matchedCount = 1, totalCount = 2,
    )
    check("accounts panel word hides accounts, query") {
        val word = accountsState.toString()
        !word.contains("secret") &&
            word.contains("accounts=<redacted:1>") &&
            word.contains("status=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains("totalCount=2") &&
            accountsState.accounts[0].username ==
            "user-secret"
    }
    val taskItem = TaskInventoryItem(
        id, id, id, "task-secret",
        "desc-secret", 7, 7,
    )
    val fetch = TaskInventoryFetchResult(
        items = listOf(taskItem),
        failed = "failed-secret",
    )
    val contents = VrTaskContents(
        items = mapOf(id to listOf(taskItem)),
        loading = setOf(id),
    )
    check("task fetch and contents hide items") {
        !fetch.toString().contains("secret") &&
            fetch.toString()
                .contains("items=<redacted:1>") &&
            fetch.toString()
                .contains("failed=<redacted>") &&
            !contents.toString().contains("secret") &&
            contents.toString()
                .contains("items=<redacted:1>") &&
            fetch.items?.get(0)?.name == "task-secret"
    }
    val copyPick = TaskCopyPick.Picked(taskItem)
    val movePick = TaskMovePick.Picked(taskItem)
    val marked = TaskDeleteTap.Marked(taskItem)
    val confirmed = TaskDeleteTap.Confirmed(taskItem)
    check("task pick and delete words hide item") {
        listOf(copyPick, movePick, marked, confirmed)
            .none { it.toString().contains("secret") } &&
            copyPick.toString()
                .contains("item=<redacted>") &&
            confirmed.item.name == "task-secret"
    }
    val taskState = TaskInventoryPanelState(
        items = listOf(taskItem),
        listedCount = 1, hasList = true,
        status = "status-secret",
        filterQuery = "filter-secret",
        totalCount = 8,
    )
    check("task panel word hides items, query") {
        val word = taskState.toString()
        !word.contains("secret") &&
            word.contains("items=<redacted:1>") &&
            word.contains("status=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains("totalCount=8") &&
            taskState.items[0].name == "task-secret"
    }
    check("a list of the states hides every text") {
        !listOf(
            inventory, folderEntry, itemEntry,
            invState, recipient, giveSend,
            giveState, moveRow, moveState,
            landmark, landmarkState,
            historyEntry, history, historyState,
            account, forget, firstTap, confirm,
            accountsState, fetch, contents,
            copyPick, movePick, marked, confirmed,
            taskState,
        ).toString().contains("secret")
    }
    check("all twenty-six words are overridden") {
        val xr = "app/src/main/kotlin/app/linkpoint/" +
            "quest/xr/"
        fun overrides(file: String): Int =
            File(seed, xr + file).readText()
                .split("override fun toString").size - 1
        overrides("VrInventory.kt") == 1 &&
            overrides("VrInventoryPanel.kt") == 3 &&
            overrides("VrInventoryGive.kt") == 2 &&
            overrides("VrInventoryGivePanel.kt") == 1 &&
            overrides("VrInventoryMove.kt") == 1 &&
            overrides("VrInventoryMovePanel.kt") == 1 &&
            overrides("VrLandmarks.kt") == 1 &&
            overrides("VrLandmarkPanel.kt") == 1 &&
            overrides("VrTeleportHistory.kt") == 2 &&
            overrides("VrTeleportHistoryPanel.kt") == 1 &&
            overrides("VrLoginPrefill.kt") == 1 &&
            overrides("VrSavedAccountsForget.kt") == 3 &&
            overrides("VrSavedAccountsPanel.kt") == 1 &&
            overrides("VrTaskInventory.kt") == 6 &&
            overrides("VrTaskInventoryPanel.kt") == 1
    }
}
