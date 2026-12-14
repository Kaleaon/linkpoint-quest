package app.linkpoint.quest.tools

import app.linkpoint.core.model.InventoryFolder
import app.linkpoint.quest.xr.COPY_FOLDER_FILTER_MAX_LENGTH
import app.linkpoint.quest.xr.LINK_FOLDER_FILTER_MAX_LENGTH
import app.linkpoint.quest.xr.LinkFolderFilterHit
import app.linkpoint.quest.xr.LinkFolderFilterPanelLayout
import app.linkpoint.quest.xr.LinkFolderFilterTap
import app.linkpoint.quest.xr.LoginFormField
import app.linkpoint.quest.xr.LoginFormLayout
import app.linkpoint.quest.xr.MoveFolderHit
import app.linkpoint.quest.xr.MoveFolderPanelLayout
import app.linkpoint.quest.xr.MoveFolderPanelState
import app.linkpoint.quest.xr.MoveFolderRow
import app.linkpoint.quest.xr.PanelRect
import app.linkpoint.quest.xr.VrInventory
import app.linkpoint.quest.xr.linkFolderFilter
import app.linkpoint.quest.xr.linkFolderFilterApply
import app.linkpoint.quest.xr.linkFolderFilterStatus
import app.linkpoint.quest.xr.linkFolderFilterTap
import app.linkpoint.quest.xr.linkFolderTargets
import app.linkpoint.quest.xr.linkFolderTitle
import app.linkpoint.quest.xr.linkItemTargets
import app.linkpoint.quest.xr.moveFolderPageCount
import app.linkpoint.quest.xr.moveFolderPageRows
import app.linkpoint.quest.xr.renderMoveFolderPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 404 (M6 step 350) lives in its
 * own file, like sections 332-403: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap docs/M6-INVENTORY.md step 348 explicitly
 * left: the link destination picker paged nine rows
 * a page with no FILTER band — the last picker on
 * the shared move-folder renderer without one, the
 * shared hit test leaving the band no-hit. Now
 * FILTER holds the band, mirroring the copy
 * picker's step 227 exactly: the showFilter gate,
 * the picker's own wrapper hit test, the keyboard
 * field, and the query clearing on open / BACK /
 * the link / panel close / fresh login while
 * standing across a refused link.
 */
internal fun linkFolderFilterChecks() {
    fun id(n: Int): UUID = UUID.fromString(
        "00000000-0000-4000-8000-%012d".format(n),
    )

    // --- 404. M6, filter the link destination
    // picker by its displayed label, step 350
    // (docs/M6-INVENTORY.md): the picker already
    // paged nine a page (step 348) but had no
    // filter. The row shows the folder label —
    // the name, the parent riding a shared name,
    // the root as INVENTORY; the folder id never
    // is a haystack. An item target lists every
    // folder (its own included) and a folder
    // target excludes itself and its known
    // descendants while keeping its parent —
    // filtering narrows whichever list stands and
    // never resurrects an excluded destination.
    // Its state + renderer + hit test are shared
    // with the move, copy, task move/copy,
    // notice-attachment and picture pickers, so
    // FILTER rides the showFilter gate (default
    // off, every picker now sets it) behind the
    // link picker's own wrapper and the shared
    // layout is untouched.
    check("the link-folder filter matches the displayed label, order kept") {
        val clothing = MoveFolderRow(
            UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa"), "Clothing",
        )
        val clothes = MoveFolderRow(id(2), "Clothes \u2014 in Outfits")
        val objects = MoveFolderRow(id(3), "Objects")
        val root = MoveFolderRow(id(4), "INVENTORY")
        val archived = MoveFolderRow(id(5), "Clothing \u2014 in Archive")
        val rows = listOf(clothing, clothes, objects, root, archived)
        linkFolderFilter(rows, "") == rows &&
            linkFolderFilter(rows, "   ") == rows &&
            linkFolderFilter(rows, "cloth") == listOf(clothing, clothes, archived) &&
            linkFolderFilter(rows, " CLOTHING ") == listOf(clothing, archived) &&
            linkFolderFilter(rows, "in outfits") == listOf(clothes) &&
            linkFolderFilter(rows, "inventory") == listOf(root) &&
            linkFolderFilter(rows, "aaaaaaaa").isEmpty() &&
            linkFolderFilter(rows, "zzz").isEmpty()
    }
    check("filtering narrows the listed targets and never resurrects an excluded one") {
        val root = id(100)
        val alpha = id(101)
        val beta = id(102)
        val gamma = id(103)
        val delta = id(104)
        // Root
        //   Alpha -> Beta -> Gamma
        //   Delta
        val inv = VrInventory.fromLogin(
            root.toString(),
            listOf(
                InventoryFolder(root, null, "My Inventory", -1, 1),
                InventoryFolder(alpha, root, "Alpha", -1, 1),
                InventoryFolder(beta, alpha, "Beta", -1, 1),
                InventoryFolder(gamma, beta, "Gamma", -1, 1),
                InventoryFolder(delta, root, "Delta", -1, 1),
            ),
        )
        val itemRows = linkItemTargets(inv)
        val folderRows = linkFolderTargets(inv, alpha)
        // Item target: every folder listed, its own
        // included, and the filter keeps matches.
        linkFolderFilter(itemRows, "alpha").map { it.folderId } ==
            listOf(alpha) &&
            linkFolderFilter(itemRows, "inventory").map { it.folderId } ==
            listOf(root) &&
            // Folder target: itself and its known
            // descendants stay excluded under any
            // query; the parent (root) stays listed
            // and matchable.
            linkFolderFilter(folderRows, "alpha").isEmpty() &&
            linkFolderFilter(folderRows, "beta").isEmpty() &&
            linkFolderFilter(folderRows, "gamma").isEmpty() &&
            linkFolderFilter(folderRows, "inventory").map { it.folderId } ==
            listOf(root) &&
            linkFolderFilter(folderRows, "").map { it.folderId }.toSet() ==
            setOf(root, delta)
    }
    check("the link-folder FILTER tap toggles clear, and DONE applies trimmed or blank-clears") {
        linkFolderFilterTap("") == LinkFolderFilterTap.OpenKeyboard &&
            linkFolderFilterTap("cloth") == LinkFolderFilterTap.Clear &&
            linkFolderFilterApply("  cloth ") == "cloth" &&
            linkFolderFilterApply("   ") == "" &&
            linkFolderFilterApply("x".repeat(80)).length ==
                LINK_FOLDER_FILTER_MAX_LENGTH &&
            LINK_FOLDER_FILTER_MAX_LENGTH == COPY_FOLDER_FILTER_MAX_LENGTH &&
            linkFolderFilterStatus("cloth", 3, 40) == "FILTER \"cloth\": 3 OF 40" &&
            linkFolderFilterStatus("", 40, 40) == ""
    }
    check("the link-folder FILTER holds the free band full width and the shared hit test is untouched") {
        val filter = LinkFolderFilterPanelLayout.filterButton
        filter == PanelRect(0.0469f, 0.6641f, 0.9062f, 0.0859f) &&
            filter.y >= 0.586f && filter.y + filter.h <= 0.7656f &&
            LinkFolderFilterPanelLayout.hitAt(filter.x + filter.w / 2, filter.y + filter.h / 2) ==
                LinkFolderFilterHit.Filter &&
            LinkFolderFilterPanelLayout.hitAt(0.1641f, 0.7071f) == LinkFolderFilterHit.Filter &&
            LinkFolderFilterPanelLayout.hitAt(0.836f, 0.7071f) == LinkFolderFilterHit.Filter &&
            LinkFolderFilterPanelLayout.hitAt(0.5f, 0.61f) == null &&
            LinkFolderFilterPanelLayout.hitAt(0.1641f, 0.8086f) == LinkFolderFilterHit.Prev &&
            LinkFolderFilterPanelLayout.hitAt(0.5f, 0.8086f) == LinkFolderFilterHit.Back &&
            LinkFolderFilterPanelLayout.hitAt(0.836f, 0.8086f) == LinkFolderFilterHit.Next &&
            LinkFolderFilterPanelLayout.hitAt(0.5f, 0.1211f) == LinkFolderFilterHit.FolderRow(0) &&
            LinkFolderFilterPanelLayout.hitAt(Float.NaN, 0.5f) == null &&
            // The shared-renderer trap, pinned: the
            // shared hit test still reads the band
            // as no hit, footer and rows unchanged,
            // so every other picker keeps its hits.
            MoveFolderPanelLayout.hitAt(0.5f, 0.7071f) == null &&
            MoveFolderPanelLayout.hitAt(0.1641f, 0.7071f) == null &&
            MoveFolderPanelLayout.hitAt(0.836f, 0.7071f) == null &&
            MoveFolderPanelLayout.hitAt(0.5f, 0.8086f) == MoveFolderHit.Back &&
            MoveFolderPanelLayout.hitAt(0.5f, 0.1211f) == MoveFolderHit.FolderRow(0) &&
            LoginFormLayout.rect(LoginFormField.LINK_FOLDER_FILTER) == PanelRect(0f, 0f, 0f, 0f) &&
            LoginFormField.LINK_FOLDER_FILTER !in LoginFormLayout.formFields &&
            LoginFormLayout.label(LoginFormField.LINK_FOLDER_FILTER) == "FILTER"
    }
    check("a filtered link-folder title carries matches of listed, and NO MATCHES is not NO FOLDERS YET") {
        val noMatches = renderMoveFolderPanelPixels(
            MoveFolderPanelState(
                title = "LINK TO", rows = emptyList(), pageCount = 1, showFilter = true,
                filterQuery = "zzz", listedCount = 40, matchedCount = 0,
            ), 1024, 512,
        )
        val none = renderMoveFolderPanelPixels(
            MoveFolderPanelState(title = "LINK TO", showFilter = true), 1024, 512,
        )
        // A query standing over an emptied list
        // (listedCount 0) still reads the
        // no-folders state, never NO MATCHES —
        // the shared renderer's count gate: its
        // pixels differ from the NO MATCHES render
        // above (title counts aside, the hint
        // itself is the empty text).
        val emptied = renderMoveFolderPanelPixels(
            MoveFolderPanelState(
                title = "LINK TO", rows = emptyList(), pageCount = 1, showFilter = true,
                filterQuery = "zzz", listedCount = 0, matchedCount = 0,
            ), 1024, 512,
        )
        val one = listOf(MoveFolderRow(id(1), "Clothing"))
        val lit = renderMoveFolderPanelPixels(
            MoveFolderPanelState(
                title = "LINK TO", rows = one, pageCount = 1, showFilter = true,
                filterQuery = "cloth", listedCount = 40, matchedCount = 1,
            ), 1024, 512,
        )
        val unlit = renderMoveFolderPanelPixels(
            MoveFolderPanelState(
                title = "LINK TO", rows = one, pageCount = 1, showFilter = true,
                listedCount = 40, matchedCount = 40,
            ), 1024, 512,
        )
        linkFolderTitle("LINK TO", 0, 1, "cloth", 3, 40) == "LINK TO (3/40)" &&
            linkFolderTitle("LINK TO", 0, 1, "zzz", 0, 40) == "LINK TO (0/40)" &&
            linkFolderTitle("LINK TO", 28, 29, "a", 255, 255) == "LINK TO (255/255) (29/29)" &&
            linkFolderTitle("LINK TO", 28, 29, "a", 255, 255).length <= 42 &&
            linkFolderTitle("LINK TO", 1, 3) == "LINK TO (2/3)" &&
            linkFolderTitle("LINK TO", 0, 1) == "LINK TO" &&
            !noMatches.contentEquals(none) &&
            !emptied.contentEquals(noMatches) &&
            !lit.contentEquals(unlit)
    }
    check("the other shared modes draw exact pixels with the filter gated off") {
        val one = listOf(MoveFolderRow(id(1), "Clothing"))
        // A standing query in the state changes
        // nothing while showFilter is off — no
        // FILTER, no title counts.
        val plain = renderMoveFolderPanelPixels(
            MoveFolderPanelState(
                title = "LINK TO", rows = one, pageCount = 1,
                listedCount = 40, matchedCount = 40,
            ), 1024, 512,
        )
        val gated = renderMoveFolderPanelPixels(
            MoveFolderPanelState(
                title = "LINK TO", rows = one, pageCount = 1,
                filterQuery = "zzz", listedCount = 40, matchedCount = 0,
            ), 1024, 512,
        )
        // The mode's own empty text stands, never
        // NO MATCHES, while the gate is off.
        val emptyPlain = renderMoveFolderPanelPixels(
            MoveFolderPanelState(
                title = "ATTACH", rows = emptyList(), pageCount = 1,
                emptyText = "EMPTY FOLDER",
            ), 1024, 512,
        )
        val emptyGated = renderMoveFolderPanelPixels(
            MoveFolderPanelState(
                title = "ATTACH", rows = emptyList(), pageCount = 1,
                emptyText = "EMPTY FOLDER",
                filterQuery = "zzz", listedCount = 40, matchedCount = 0,
            ), 1024, 512,
        )
        // And the gate is what draws it: the same
        // state with showFilter on differs.
        val shown = renderMoveFolderPanelPixels(
            MoveFolderPanelState(
                title = "LINK TO", rows = one, pageCount = 1,
                showFilter = true,
                filterQuery = "zzz", listedCount = 40, matchedCount = 0,
            ), 1024, 512,
        )
        plain.contentEquals(gated) &&
            emptyPlain.contentEquals(emptyGated) &&
            !plain.contentEquals(shown) &&
            linkFolderTitle("LINK TO", 1, 3) == "LINK TO (2/3)"
    }
    check("filtered link-folder paging and row resolution walk the matches, not the whole list") {
        val rows = (1..20).map { n ->
            MoveFolderRow(id(n), if (n <= 14) "Folder $n" else "Archive $n")
        }
        val filtered = linkFolderFilter(rows, "folder")
        filtered.size == 14 &&
            moveFolderPageCount(filtered) == 2 &&
            moveFolderPageCount(rows) == 3 &&
            moveFolderPageCount(emptyList()) == 1 &&
            moveFolderPageRows(filtered, 0).first().label == "Folder 1" &&
            moveFolderPageRows(filtered, 1).map { it.label } ==
                (10..14).map { "Folder $it" } &&
            moveFolderPageRows(filtered, 0).getOrNull(1)?.label == "Folder 2" &&
            // A page past the filtered end clamps to
            // the last filtered page, never reads
            // past the matches.
            moveFolderPageRows(filtered, 99).map { it.label } ==
                (10..14).map { "Folder $it" } &&
            moveFolderPageRows(emptyList(), 0).isEmpty()
    }
    check("a filtered link-folder row links into its own folder, own folder included") {
        val clothing = MoveFolderRow(id(1), "Clothing")
        val objects = MoveFolderRow(id(2), "Objects")
        val rows = moveFolderPageRows(linkFolderFilter(listOf(clothing, objects), "objects"), 0)
        val row = rows.single()
        // The item's own folder (here Clothing,
        // where the picked item lives) is a match
        // like any other: filtering never removes
        // the link-beside-its-target destination.
        val own = linkFolderFilter(listOf(clothing, objects), "clothing").single()
        val list = renderMoveFolderPanelPixels(
            MoveFolderPanelState(
                title = "LINK TO", rows = rows, pageCount = 1, showFilter = true,
                filterQuery = "objects", listedCount = 2, matchedCount = 1,
            ), 1024, 512,
        )
        val whole = renderMoveFolderPanelPixels(
            MoveFolderPanelState(
                title = "LINK TO", rows = listOf(clothing, objects), pageCount = 1,
                showFilter = true,
                listedCount = 2, matchedCount = 2,
            ), 1024, 512,
        )
        row.folderId == objects.folderId &&
            row.folderId != clothing.folderId &&
            own.folderId == clothing.folderId &&
            !list.contentEquals(whole)
    }
    check("clearing the link-folder filter restores the whole listed list from page one") {
        val rows = (1..20).map { n ->
            MoveFolderRow(id(n), if (n <= 14) "Folder $n" else "Archive $n")
        }
        val narrowed = linkFolderFilter(rows, "archive")
        // The clear paths (second FILTER tap, blank
        // DONE) apply the blank query and reset the
        // page to 0 in the activity; the model half
        // pinned here: blank is the identity, so
        // page one of the cleared list is the whole
        // list's first page again.
        narrowed.size == 6 &&
            linkFolderFilter(rows, linkFolderFilterApply("   ")) == rows &&
            moveFolderPageRows(linkFolderFilter(rows, ""), 0).map { it.label } ==
                (1..9).map { "Folder $it" } &&
            moveFolderPageCount(linkFolderFilter(rows, "")) == 3 &&
            linkFolderFilterStatus("", rows.size, rows.size) == ""
    }
    check("the link FILTER band is the copy band, and its title counts fit the panel") {
        // Same rect as every sibling picker's FILTER
        // (copy pinned here), so the band can never
        // drift between pickers; the longest
        // realistic filtered title fits the
        // 42-character clip at 1024 wide.
        LinkFolderFilterPanelLayout.filterButton ==
            PanelRect(0.0469f, 0.6641f, 0.9062f, 0.0859f) &&
            linkFolderTitle("LINK TO", 28, 29, "a", 255, 255).length == 25 &&
            linkFolderTitle("LINK TO", 0, 1, "a", 0, 1) == "LINK TO (0/1)" &&
            LINK_FOLDER_FILTER_MAX_LENGTH == 63
    }
}
