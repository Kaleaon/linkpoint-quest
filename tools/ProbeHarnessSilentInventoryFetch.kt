package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.silentInventoryFetchStands
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 903 (M6 step 849)
 * lives in its own file, like sections
 * 332-902. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 848's candidate, verified in
 * code. The silent root fetch
 * (loadInventoryRoot) and Current Outfit
 * Folder fetch (loadOutfit) run once per
 * login with no loading flag, no clock and
 * no generation: each waits up to 15 s for
 * the caps map, then on an HTTP post that
 * gives up at 60 s, and merges into whatever
 * inventory / outfit stands when it lands.
 * A fresh login replaces both wholesale, so
 * a late reply merged the old account's
 * root contents into the new one's
 * inventory, or stood the old account's
 * worn set as the new one's — and loadOutfit
 * starting after a re-login read the new
 * skeleton's COF through the old login's
 * region connect. Step 849 captures the
 * login generation where the inventory is
 * replaced, threads it to both fetches, and
 * judges silentInventoryFetchStands before
 * the caps wait, after it, and on landing.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-SILENT-INVENTORY-FETCH.md.
 */
internal fun silentInventoryFetchChecks(seed: File) {
    val root = UUID.fromString(
        "11111111-1111-1111-1111-111111111111",
    )
    val other = UUID.fromString(
        "22222222-2222-2222-2222-222222222222",
    )
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()

    // --- 903. M6, silent inventory fetch, step 849
    // (docs/M6-SILENT-INVENTORY-FETCH.md).
    check("silent fetch: same login, same folder stands") {
        silentInventoryFetchStands(3, 3, root, root)
    }
    check("silent fetch: later login drops") {
        !silentInventoryFetchStands(3, 4, root, root)
    }
    check("silent fetch: folder moved drops") {
        !silentInventoryFetchStands(3, 3, root, other)
    }
    check("silent fetch: no current folder drops") {
        !silentInventoryFetchStands(3, 3, root, null)
    }
    check("silent fetch: no captured folder never stands") {
        !silentInventoryFetchStands(3, 3, null, null) &&
            !silentInventoryFetchStands(3, 3, null, root)
    }
    check("silent fetch: generation bumped at login") {
        activity.contains(
            "val loginGeneration = ++loginInventoryGeneration",
        )
    }
    check("silent fetch: both fetches carry the generation") {
        activity.contains(
            "loadInventoryRoot(rc, loginGeneration)",
        ) && activity.contains(
            "loadOutfit(rc, loginGeneration)",
        ) && activity.contains(
            "private suspend fun loadInventoryRoot(" +
                "rc: RegionConnect, generation: Int)",
        ) && activity.contains(
            "private suspend fun loadOutfit(" +
                "rc: RegionConnect, generation: Int)",
        )
    }
    check("silent fetch: root judged on landing") {
        activity.split("silentInventoryFetchStands(")
            .size - 1 >= 6
    }
    check("silent fetch: outfit folder re-derived") {
        activity.contains(
            "inventory.folderByType(COF_FOLDER_TYPE),\n" +
                "            )\n        ) return\n" +
                "        outfit = VrOutfit.fromContents",
        )
    }
    check("silent fetch: loaded root stands over snapshot") {
        activity.contains(
            "if (root in inventory.state.loaded) return\n" +
                "        inventory = inventory.withContents(contents)",
        )
    }
}
