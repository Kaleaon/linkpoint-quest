package app.linkpoint.quest.tools

import app.linkpoint.core.model.AvatarClassifiedDetail
import app.linkpoint.quest.xr.CLASSIFIED_DETAIL_DESC_WRAP_CHARS
import app.linkpoint.quest.xr.CLASSIFIED_DETAIL_STATUS_LOADING
import app.linkpoint.quest.xr.CLASSIFIED_DETAIL_STATUS_NO_ANSWER
import app.linkpoint.quest.xr.ClassifiedDetailFetch
import app.linkpoint.quest.xr.ClassifiedDetailPanelHit
import app.linkpoint.quest.xr.ClassifiedDetailPanelLayout
import app.linkpoint.quest.xr.ClassifiedDetailPanelState
import app.linkpoint.quest.xr.ClassifiedSearchPanelHit
import app.linkpoint.quest.xr.ClassifiedSearchPanelLayout
import app.linkpoint.quest.xr.classifiedDetailAnswers
import app.linkpoint.quest.xr.classifiedDetailLines
import app.linkpoint.quest.xr.classifiedDetailPageCount
import app.linkpoint.quest.xr.classifiedDetailPageLines
import app.linkpoint.quest.xr.classifiedDetailPositionText
import app.linkpoint.quest.xr.classifiedDetailTimedOut
import app.linkpoint.quest.xr.classifiedDetailTitle
import app.linkpoint.quest.xr.renderClassifiedDetailPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 413 (M6 step 359) lives in
 * its own file, like sections 332-412:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: step 358's classifieds search listed rows
 * read-only because no detail surface existed —
 * Messages.classifiedInfoRequest (Low 43), the
 * Incoming.ClassifiedInfoReply decode (Low 44) and
 * AvatarClassifiedDetail sat vendored with no caller
 * or dispatch. Now a row tap asks and the detail
 * sub-view shows the record, BACK returning to the
 * standing results.
 */
internal fun classifiedDetailChecks() {
    val id = UUID.randomUUID()
    val detail = AvatarClassifiedDetail(
        classifiedId = id, creatorId = UUID.randomUUID(),
        creationDate = 1_700_000_000L, // 2023-11-14 UTC
        expirationDate = 1_798_761_600L, // 2027-01-01 UTC
        category = 3, name = "Sofa", description = "A comfy sofa.",
        parcelId = UUID.randomUUID(), parentEstate = 7L,
        snapshotId = UUID.randomUUID(), simName = "Haven",
        posGlobalX = 256_128.4, posGlobalY = 256_064.6, posGlobalZ = 22.0,
        parcelName = "Corner Lot", flags = 5, priceForListing = 50,
    )
    val blank = detail.copy(
        name = "  ", description = "", simName = "", parcelName = "",
        creationDate = 0L, expirationDate = -1L,
        posGlobalX = Double.NaN, posGlobalY = Double.POSITIVE_INFINITY,
    )

    // --- 413. M6, classified detail, step 359
    // (docs/M6-CLASSIFIEDS-SEARCH.md).
    check("detail lines name every decoded field as sent") {
        val lines = classifiedDetailLines(detail, "Ada Resident")
        lines[0] == "NAME: Sofa" &&
            lines[1] == "CREATOR: Ada Resident" &&
            lines[2] == "CATEGORY: 3" &&
            lines[3] == "PRICE: L\$50" &&
            lines[4] == "CREATED: 2023-11-14" &&
            lines[5] == "EXPIRES: 2027-01-01" &&
            lines[6] == "REGION: Haven" &&
            lines[7] == "PARCEL: Corner Lot" &&
            lines[8] == "POSITION: 256128, 256065, 22" &&
            lines[9] == "ESTATE: 7  FLAGS: 5" &&
            lines[10] == "" && lines[11] == "DESCRIPTION:" &&
            lines[12] == "A comfy sofa." && lines.size == 13
    }
    check("blank fields read dash or UNNAMED, never invented") {
        val lines = classifiedDetailLines(blank, "")
        lines[0] == "NAME: UNNAMED" &&
            lines[1] == "CREATOR: -" &&
            lines[4] == "CREATED: -" && lines[5] == "EXPIRES: -" &&
            lines[6] == "REGION: -" && lines[7] == "PARCEL: -" &&
            lines[8] == "POSITION: -, -, 22" &&
            lines.last() == "-"
    }
    check("position rounds as sent, non-finite reads dash") {
        classifiedDetailPositionText(detail) == "256128, 256065, 22" &&
            classifiedDetailPositionText(
                detail.copy(posGlobalX = -0.4, posGlobalY = 0.5),
            ) == "0, 1, 22"
    }
    check("description wraps whole at the wrap width, breaks kept") {
        val long = detail.copy(
            description = ("word ".repeat(40)).trim() + "\nsecond line",
        )
        val lines = classifiedDetailLines(long, "Ada").drop(12)
        lines.all { it.length <= CLASSIFIED_DETAIL_DESC_WRAP_CHARS } &&
            lines.joinToString(" ").replace("  ", " ") ==
            (("word ".repeat(40)).trim() + " second line") &&
            lines.last() == "second line"
    }
    check("detail ask times out at 15 s, not before, never when none") {
        val f = ClassifiedDetailFetch(id, 1_000L)
        !classifiedDetailTimedOut(f, 15_999L) &&
            classifiedDetailTimedOut(f, 16_000L) &&
            !classifiedDetailTimedOut(null, Long.MAX_VALUE) &&
            CLASSIFIED_DETAIL_STATUS_LOADING == "LOADING..." &&
            CLASSIFIED_DETAIL_STATUS_NO_ANSWER == "NO ANSWER"
    }
    check("only the asked classified's reply answers, stale drops by id") {
        val f = ClassifiedDetailFetch(id, 0L)
        classifiedDetailAnswers(f, detail) &&
            !classifiedDetailAnswers(f, detail.copy(classifiedId = UUID.randomUUID())) &&
            !classifiedDetailAnswers(null, detail)
    }
    check("lines page at nine, clamped, order kept") {
        val lines = (1..20).map { "line $it" }
        classifiedDetailPageCount(emptyList()) == 1 &&
            classifiedDetailPageCount(lines) == 3 &&
            classifiedDetailPageLines(lines, 0).size == 9 &&
            classifiedDetailPageLines(lines, 2) == listOf("line 19", "line 20") &&
            classifiedDetailPageLines(lines, 99) ==
            classifiedDetailPageLines(lines, 2) &&
            classifiedDetailPageLines(lines, -1) ==
            classifiedDetailPageLines(lines, 0)
    }
    check("detail title carries the page only when many") {
        classifiedDetailTitle(0, 1) == "CLASSIFIED" &&
            classifiedDetailTitle(1, 3) == "CLASSIFIED (2/3)"
    }
    check("search rows now hit as rows, footer and filter unmoved") {
        ClassifiedSearchPanelLayout.hitAt(0.5f, 0.2f) ==
            ClassifiedSearchPanelHit.Row(1) &&
            ClassifiedSearchPanelLayout.hitAt(0.5f, 0.1f) ==
            ClassifiedSearchPanelHit.Row(0)
    }
    check("detail hits are footer plus band quarters (steps 360-361, 364, 372), NaN no hit") {
        val b = ClassifiedDetailPanelLayout.backButton
        val p = ClassifiedDetailPanelLayout.prevButton
        val n = ClassifiedDetailPanelLayout.nextButton
        val f = ClassifiedSearchPanelLayout.filterButton
        ClassifiedDetailPanelLayout.hitAt(b.x + b.w / 2, b.y + b.h / 2) ==
            ClassifiedDetailPanelHit.Back &&
            ClassifiedDetailPanelLayout.hitAt(p.x + p.w / 2, p.y + p.h / 2) ==
            ClassifiedDetailPanelHit.Prev &&
            ClassifiedDetailPanelLayout.hitAt(n.x + n.w / 2, n.y + n.h / 2) ==
            ClassifiedDetailPanelHit.Next &&
            ClassifiedDetailPanelLayout.hitAt(
                ClassifiedDetailPanelLayout.teleportButton.let { it.x + it.w / 2 },
                f.y + f.h / 2,
            ) == ClassifiedDetailPanelHit.Teleport &&
            ClassifiedDetailPanelLayout.hitAt(
                ClassifiedDetailPanelLayout.snapshotButton.let { it.x + it.w / 2 },
                f.y + f.h / 2,
            ) == ClassifiedDetailPanelHit.Snapshot &&
            ClassifiedDetailPanelLayout.hitAt(Float.NaN, 0.5f) == null &&
            b == ClassifiedSearchPanelLayout.backButton
    }
    check("detail panel renders lines, loading and unanswered distinctly") {
        val lines = classifiedDetailLines(detail, "Ada Resident")
        val shown = renderClassifiedDetailPanelPixels(
            ClassifiedDetailPanelState(
                lines = classifiedDetailPageLines(lines, 0),
                pageCount = classifiedDetailPageCount(lines),
            ), 1024, 512,
        )
        val loading = renderClassifiedDetailPanelPixels(
            ClassifiedDetailPanelState(
                loading = true, status = CLASSIFIED_DETAIL_STATUS_LOADING,
            ), 1024, 512,
        )
        val unanswered = renderClassifiedDetailPanelPixels(
            ClassifiedDetailPanelState(
                status = CLASSIFIED_DETAIL_STATUS_NO_ANSWER, statusError = true,
            ), 1024, 512,
        )
        val again = renderClassifiedDetailPanelPixels(
            ClassifiedDetailPanelState(
                lines = classifiedDetailPageLines(lines, 0),
                pageCount = classifiedDetailPageCount(lines),
            ), 1024, 512,
        )
        shown.size == 1024 * 512 * 4 && !shown.contentEquals(loading) &&
            !shown.contentEquals(unanswered) &&
            !loading.contentEquals(unanswered) &&
            shown.contentEquals(again)
    }
    check("second detail page renders its own lines") {
        val lines = classifiedDetailLines(detail, "Ada Resident")
        val first = renderClassifiedDetailPanelPixels(
            ClassifiedDetailPanelState(
                lines = classifiedDetailPageLines(lines, 0), page = 0,
                pageCount = classifiedDetailPageCount(lines),
            ), 1024, 512,
        )
        val second = renderClassifiedDetailPanelPixels(
            ClassifiedDetailPanelState(
                lines = classifiedDetailPageLines(lines, 1), page = 1,
                pageCount = classifiedDetailPageCount(lines),
            ), 1024, 512,
        )
        classifiedDetailPageCount(lines) == 2 && !first.contentEquals(second)
    }
}
