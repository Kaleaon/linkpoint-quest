package app.linkpoint.quest.tools

import app.linkpoint.core.model.DirClassifiedResult
import app.linkpoint.quest.xr.CLASSIFIED_SEARCH_FILTER_MAX_LENGTH
import app.linkpoint.quest.xr.CLASSIFIED_SEARCH_STATUS_NO_ANSWER
import app.linkpoint.quest.xr.CLASSIFIED_SEARCH_STATUS_SEARCHING
import app.linkpoint.quest.xr.CLASSIFIED_SEARCH_TEXT_MAX_LENGTH
import app.linkpoint.quest.xr.ClassifiedSearchFilterTap
import app.linkpoint.quest.xr.ClassifiedSearchPanelHit
import app.linkpoint.quest.xr.ClassifiedSearchPanelLayout
import app.linkpoint.quest.xr.ClassifiedSearchPanelState
import app.linkpoint.quest.xr.ClassifiedSearchRow
import app.linkpoint.quest.xr.ClassifiedSearchSearch
import app.linkpoint.quest.xr.DIR_CLASSIFIED_QUERY_CATEGORY
import app.linkpoint.quest.xr.DIR_CLASSIFIED_QUERY_FLAGS
import app.linkpoint.quest.xr.LoginFormField
import app.linkpoint.quest.xr.LoginFormLayout
import app.linkpoint.quest.xr.PanelRect
import app.linkpoint.quest.xr.TeleportPanelItem
import app.linkpoint.quest.xr.TeleportPanelLayout
import app.linkpoint.quest.xr.TeleportPanelState
import app.linkpoint.quest.xr.classifiedSearchDisplayName
import app.linkpoint.quest.xr.classifiedSearchFilter
import app.linkpoint.quest.xr.classifiedSearchFilterApply
import app.linkpoint.quest.xr.classifiedSearchFilterStatus
import app.linkpoint.quest.xr.classifiedSearchFilterTap
import app.linkpoint.quest.xr.classifiedSearchPageCount
import app.linkpoint.quest.xr.classifiedSearchPageRows
import app.linkpoint.quest.xr.classifiedSearchRowText
import app.linkpoint.quest.xr.classifiedSearchTextValid
import app.linkpoint.quest.xr.classifiedSearchTitle
import app.linkpoint.quest.xr.classifiedSearchTimedOut
import app.linkpoint.quest.xr.renderClassifiedSearchPanelPixels
import app.linkpoint.quest.xr.renderTeleportPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 412 (M6 step 358) lives in
 * its own file, like sections 332-411:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: Messages.dirClassifiedQuery (Low 39), the
 * Incoming.DirClassifiedReply decode (Low 41) and
 * DirClassifiedResult were vendored with no caller or
 * dispatch in the Quest shell. Now the teleport view's
 * CLASSIFIEDS button searches and lists the grid's
 * answer, read-only (no detail surface yet).
 */
internal fun classifiedSearchChecks() {
    fun hit(name: String, price: Int, expires: Long) = DirClassifiedResult(
        classifiedId = UUID.randomUUID(), name = name,
        creationDate = 1_700_000_000L, expirationDate = expires,
        priceForListing = price,
    )
    val sofa = hit("Sofa", 50, 1_798_761_600L) // 2027-01-01 UTC
    val blank = hit("  ", 0, 0L)
    val many = (1..20).map { hit("Ad $it", it, 0L) }

    // --- 412. M6, classifieds search, step 358
    // (docs/M6-CLASSIFIEDS-SEARCH.md).
    check("blank classifieds text never searches, real text does") {
        !classifiedSearchTextValid("") && !classifiedSearchTextValid("   ") &&
            classifiedSearchTextValid(" sofa ") &&
            CLASSIFIED_SEARCH_TEXT_MAX_LENGTH == 64
    }
    check("classified query flags/category are the builder defaults, named") {
        DIR_CLASSIFIED_QUERY_FLAGS == 0x0000000EL &&
            DIR_CLASSIFIED_QUERY_CATEGORY == 0L
    }
    check("row names name, price and expiry date as sent") {
        classifiedSearchRowText("Sofa", 50, 1_798_761_600L) ==
            "Sofa (L\$50, expires 2027-01-01)" &&
            classifiedSearchRowText("Sofa", -5, 1_798_761_600L)
                .contains("L\$-5")
    }
    check("no expiry reads dash, blank name reads UNNAMED, never invented") {
        classifiedSearchRowText(classifiedSearchDisplayName(blank.name), 0, 0L) ==
            "UNNAMED (L\$0, expires -)" &&
            classifiedSearchDisplayName(" Sofa ") == " Sofa " &&
            classifiedSearchRowText("X", 1, -9L).endsWith("expires -)")
    }
    check("search times out at 15 s, not before, never when none") {
        val s = ClassifiedSearchSearch(UUID.randomUUID(), "sofa", 1_000L)
        !classifiedSearchTimedOut(s, 15_999L) &&
            classifiedSearchTimedOut(s, 16_000L) &&
            !classifiedSearchTimedOut(null, Long.MAX_VALUE) &&
            CLASSIFIED_SEARCH_STATUS_SEARCHING == "SEARCHING..." &&
            CLASSIFIED_SEARCH_STATUS_NO_ANSWER == "NO ANSWER"
    }
    check("pages of nine, clamped, grid order kept") {
        classifiedSearchPageCount(emptyList()) == 1 &&
            classifiedSearchPageCount(many) == 3 &&
            classifiedSearchPageRows(many, 0).size == 9 &&
            classifiedSearchPageRows(many, 2).size == 2 &&
            classifiedSearchPageRows(many, 99) == classifiedSearchPageRows(many, 2) &&
            classifiedSearchPageRows(many, -1) == classifiedSearchPageRows(many, 0) &&
            classifiedSearchPageRows(many, 0).first().name == "Ad 1"
    }
    check("title carries counts filtered and page when many") {
        classifiedSearchTitle(0, 1) == "SEARCH CLASSIFIEDS" &&
            classifiedSearchTitle(1, 3) == "SEARCH CLASSIFIEDS (2/3)" &&
            classifiedSearchTitle(0, 1, "sofa", 0, 20) ==
                "SEARCH CLASSIFIEDS (0/20)" &&
            classifiedSearchTitle(1, 3, "ad", 20, 20) ==
                "SEARCH CLASSIFIEDS (20/20) (2/3)"
    }
    check("filter narrows by row text, blank is identity, id never a haystack") {
        val all = listOf(sofa, blank) + many
        classifiedSearchFilter(all, "  ") == all &&
            classifiedSearchFilter(all, "SOFA") == listOf(sofa) &&
            classifiedSearchFilter(all, "expires 2027") == listOf(sofa) &&
            classifiedSearchFilter(all, sofa.classifiedId.toString()).isEmpty() &&
            classifiedSearchFilter(all, "ad 2").map { it.name } ==
                listOf("Ad 2", "Ad 20")
    }
    check("filter tap toggles, apply trims and caps, status counts") {
        classifiedSearchFilterTap("") == ClassifiedSearchFilterTap.OpenKeyboard &&
            classifiedSearchFilterTap("sofa") == ClassifiedSearchFilterTap.Clear &&
            classifiedSearchFilterApply("  sofa  ") == "sofa" &&
            classifiedSearchFilterApply("   ") == "" &&
            classifiedSearchFilterApply("x".repeat(100)).length ==
                CLASSIFIED_SEARCH_FILTER_MAX_LENGTH &&
            classifiedSearchFilterStatus("sofa", 1, 20) ==
                "FILTER \"sofa\": 1 OF 20" &&
            classifiedSearchFilterStatus("", 0, 20) == ""
    }
    check("panel hits are footer, filter and rows (detail, step 359)") {
        val f = ClassifiedSearchPanelLayout.filterButton
        val b = ClassifiedSearchPanelLayout.backButton
        val p = ClassifiedSearchPanelLayout.prevButton
        val n = ClassifiedSearchPanelLayout.nextButton
        ClassifiedSearchPanelLayout.hitAt(f.x + f.w / 2, f.y + f.h / 2) ==
            ClassifiedSearchPanelHit.Filter &&
            ClassifiedSearchPanelLayout.hitAt(b.x + b.w / 2, b.y + b.h / 2) ==
                ClassifiedSearchPanelHit.Back &&
            ClassifiedSearchPanelLayout.hitAt(p.x + p.w / 2, p.y + p.h / 2) ==
                ClassifiedSearchPanelHit.Prev &&
            ClassifiedSearchPanelLayout.hitAt(n.x + n.w / 2, n.y + n.h / 2) ==
                ClassifiedSearchPanelHit.Next &&
            ClassifiedSearchPanelLayout.hitAt(0.5f, 0.2f) ==
                ClassifiedSearchPanelHit.Row(1) &&
            ClassifiedSearchPanelLayout.hitAt(Float.NaN, 0.5f) == null
    }
    check("CLASSIFIEDS button sits left of BACK, overlapping nothing") {
        val c = TeleportPanelLayout.classifiedsButton
        val back = TeleportPanelLayout.backButton
        c.x + c.w <= back.x && c.y == back.y && c.h == back.h &&
            TeleportPanelLayout.itemAt(c.x + c.w / 2, c.y + c.h / 2) ==
                TeleportPanelItem.CLASSIFIEDS &&
            TeleportPanelItem.entries.all { item ->
                item == TeleportPanelItem.CLASSIFIEDS ||
                    !rectsOverlap(c, TeleportPanelLayout.rect(item))
            }
    }
    check("keyboard fields have no form rect and read NAME / FILTER") {
        LoginFormLayout.rect(LoginFormField.CLASSIFIED_SEARCH_NAME) ==
            PanelRect(0f, 0f, 0f, 0f) &&
            LoginFormField.CLASSIFIED_SEARCH_NAME !in LoginFormLayout.formFields &&
            LoginFormLayout.label(LoginFormField.CLASSIFIED_SEARCH_NAME) == "NAME" &&
            LoginFormLayout.rect(LoginFormField.CLASSIFIED_SEARCH_FILTER) ==
                PanelRect(0f, 0f, 0f, 0f) &&
            LoginFormField.CLASSIFIED_SEARCH_FILTER !in LoginFormLayout.formFields &&
            LoginFormLayout.label(LoginFormField.CLASSIFIED_SEARCH_FILTER) == "FILTER"
    }
    check("panel renders rows, searching and empty states distinctly") {
        val rows = renderClassifiedSearchPanelPixels(
            ClassifiedSearchPanelState(
                rows = listOf(
                    ClassifiedSearchRow(
                        sofa.classifiedId, "Sofa", 50, sofa.expirationDate,
                    ),
                ),
                listedCount = 1, matchedCount = 1,
            ), 1024, 512,
        )
        val searching = renderClassifiedSearchPanelPixels(
            ClassifiedSearchPanelState(searching = true), 1024, 512,
        )
        val empty = renderClassifiedSearchPanelPixels(
            ClassifiedSearchPanelState(), 1024, 512,
        )
        val again = renderClassifiedSearchPanelPixels(
            ClassifiedSearchPanelState(
                rows = listOf(
                    ClassifiedSearchRow(
                        sofa.classifiedId, "Sofa", 50, sofa.expirationDate,
                    ),
                ),
                listedCount = 1, matchedCount = 1,
            ), 1024, 512,
        )
        rows.size == 1024 * 512 * 4 && !rows.contentEquals(searching) &&
            !rows.contentEquals(empty) && !searching.contentEquals(empty) &&
            rows.contentEquals(again)
    }
    check("teleport view draws CLASSIFIEDS, lit while armed") {
        val plain = renderTeleportPanelPixels(TeleportPanelState(), 1024, 512)
        val armed = renderTeleportPanelPixels(
            TeleportPanelState(classifiedSearchArmed = true), 1024, 512,
        )
        plain.size == 1024 * 512 * 4 && !plain.contentEquals(armed)
    }
}

private fun rectsOverlap(a: PanelRect, b: PanelRect): Boolean =
    a.x < b.x + b.w && b.x < a.x + a.w && a.y < b.y + b.h && b.y < a.y + a.h
