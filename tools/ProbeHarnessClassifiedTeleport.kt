package app.linkpoint.quest.tools

import app.linkpoint.core.model.AvatarClassifiedDetail
import app.linkpoint.quest.xr.CLASSIFIED_TELEPORT_STATUS_NO_DETAIL
import app.linkpoint.quest.xr.CLASSIFIED_TELEPORT_STATUS_NO_POSITION
import app.linkpoint.quest.xr.CLASSIFIED_TELEPORT_STATUS_NO_REGION
import app.linkpoint.quest.xr.ClassifiedDetailPanelHit
import app.linkpoint.quest.xr.ClassifiedDetailPanelLayout
import app.linkpoint.quest.xr.ClassifiedDetailPanelState
import app.linkpoint.quest.xr.ClassifiedSearchPanelLayout
import app.linkpoint.quest.xr.TeleportForm
import app.linkpoint.quest.xr.classifiedTeleportDestination
import app.linkpoint.quest.xr.classifiedTeleportRefusal
import app.linkpoint.quest.xr.renderClassifiedDetailPanelPixels
import java.util.UUID
import kotlin.math.abs

/**
 * ProbeHarness section 414 (M6 step 360) lives in
 * its own file, like sections 332-413:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: step 359's classified detail showed the
 * region name + global position but claimed no
 * teleport. Now TELEPORT on the detail turns the
 * record into the step-19 destination (name lookup
 * + teleportTo), refusing honestly — nothing sent —
 * when no record has answered, the region name is
 * blank, or the position is absent / non-finite /
 * negative / out of the form's ranges.
 */
internal fun classifiedTeleportChecks() {
    val detail = AvatarClassifiedDetail(
        classifiedId = UUID.randomUUID(), creatorId = UUID.randomUUID(),
        creationDate = 1_700_000_000L, expirationDate = 1_798_761_600L,
        category = 3, name = "Sofa", description = "A comfy sofa.",
        parcelId = UUID.randomUUID(), parentEstate = 7L,
        snapshotId = UUID.randomUUID(), simName = "Haven",
        posGlobalX = 256_128.4, posGlobalY = 256_064.6, posGlobalZ = 22.0,
        parcelName = "Corner Lot", flags = 5, priceForListing = 50,
    )

    // --- 414. M6, classified teleport, step 360
    // (docs/M6-CLASSIFIEDS-SEARCH.md).
    check("destination is region name + globals modulo one tile, Z as sent") {
        val d = classifiedTeleportDestination(detail)
        d != null && d.region == "Haven" &&
            abs(d.x - 128.4f) < 0.01f && abs(d.y - 64.6f) < 0.01f &&
            d.z == 22f && classifiedTeleportRefusal(detail) == null
    }
    check("tile boundary reads as tile origin, near-edge stays inside 0..256") {
        val edge = classifiedTeleportDestination(
            detail.copy(posGlobalX = 256_000.0, posGlobalY = 255.99999),
        )
        edge != null && edge.x == 0f && edge.y in 0f..256f
    }
    check("region name is trimmed, destination matches the form's parse") {
        val d = classifiedTeleportDestination(detail.copy(simName = "  Haven  "))
        val form = TeleportForm(region = "Haven", x = "128.4", y = "64.6", z = "22")
            .parse()
        d != null && form != null && d.region == form.region &&
            abs(d.x - form.x) < 0.01f && abs(d.y - form.y) < 0.01f &&
            d.z == form.z
    }
    check("no record answered yet refuses NO DETAIL YET, no destination") {
        classifiedTeleportRefusal(null) ==
            CLASSIFIED_TELEPORT_STATUS_NO_DETAIL &&
            CLASSIFIED_TELEPORT_STATUS_NO_DETAIL == "NO DETAIL YET" &&
            classifiedTeleportDestination(null) == null
    }
    check("blank region name refuses NO REGION even with a position") {
        classifiedTeleportRefusal(detail.copy(simName = "  ")) ==
            CLASSIFIED_TELEPORT_STATUS_NO_REGION &&
            CLASSIFIED_TELEPORT_STATUS_NO_REGION == "NO REGION" &&
            classifiedTeleportDestination(detail.copy(simName = "")) == null
    }
    check("non-finite position refuses NO POSITION, never a guessed spot") {
        classifiedTeleportRefusal(detail.copy(posGlobalX = Double.NaN)) ==
            CLASSIFIED_TELEPORT_STATUS_NO_POSITION &&
            classifiedTeleportRefusal(
                detail.copy(posGlobalY = Double.POSITIVE_INFINITY),
            ) == CLASSIFIED_TELEPORT_STATUS_NO_POSITION &&
            classifiedTeleportDestination(
                detail.copy(posGlobalZ = Double.NaN),
            ) == null
    }
    check("absent all-zero and negative positions refuse NO POSITION") {
        classifiedTeleportRefusal(
            detail.copy(posGlobalX = 0.0, posGlobalY = 0.0, posGlobalZ = 0.0),
        ) == CLASSIFIED_TELEPORT_STATUS_NO_POSITION &&
            classifiedTeleportRefusal(detail.copy(posGlobalX = -1.0)) ==
            CLASSIFIED_TELEPORT_STATUS_NO_POSITION &&
            classifiedTeleportRefusal(detail.copy(posGlobalZ = -0.5)) ==
            CLASSIFIED_TELEPORT_STATUS_NO_POSITION
    }
    check("Z validates to the form range: 4096 sends, past it refuses") {
        val top = classifiedTeleportDestination(detail.copy(posGlobalZ = 4096.0))
        top != null && top.z == 4096f &&
            classifiedTeleportRefusal(detail.copy(posGlobalZ = 4096.5)) ==
            CLASSIFIED_TELEPORT_STATUS_NO_POSITION &&
            classifiedTeleportDestination(detail.copy(posGlobalZ = 5000.0)) == null
    }
    check("refusal order is record, then region, then position") {
        classifiedTeleportRefusal(
            detail.copy(simName = "", posGlobalX = Double.NaN),
        ) == CLASSIFIED_TELEPORT_STATUS_NO_REGION &&
            CLASSIFIED_TELEPORT_STATUS_NO_POSITION == "NO POSITION"
    }
    check("TELEPORT hits in the free band left quarter (361, 364, 372), footer unmoved") {
        val t = ClassifiedDetailPanelLayout.teleportButton
        val band = ClassifiedSearchPanelLayout.filterButton
        ClassifiedDetailPanelLayout.hitAt(t.x + t.w / 2, t.y + t.h / 2) ==
            ClassifiedDetailPanelHit.Teleport &&
            t.x == band.x && t.y == band.y && t.h == band.h &&
            t.w < band.w &&
            ClassifiedDetailPanelLayout.backButton ==
            ClassifiedSearchPanelLayout.backButton &&
            ClassifiedDetailPanelLayout.prevButton ==
            ClassifiedSearchPanelLayout.prevButton &&
            ClassifiedDetailPanelLayout.nextButton ==
            ClassifiedSearchPanelLayout.nextButton
    }
    check("detail renders TELEPORT bright, dimmed while teleporting") {
        val bright = renderClassifiedDetailPanelPixels(
            ClassifiedDetailPanelState(lines = listOf("NAME: Sofa")), 1024, 512,
        )
        val dimmed = renderClassifiedDetailPanelPixels(
            ClassifiedDetailPanelState(
                lines = listOf("NAME: Sofa"), teleporting = true,
            ), 1024, 512,
        )
        val again = renderClassifiedDetailPanelPixels(
            ClassifiedDetailPanelState(lines = listOf("NAME: Sofa")), 1024, 512,
        )
        bright.size == 1024 * 512 * 4 && !bright.contentEquals(dimmed) &&
            bright.contentEquals(again)
    }
    check("same-region local position needs no tile arithmetic by hand") {
        val d = classifiedTeleportDestination(
            detail.copy(posGlobalX = 12.5, posGlobalY = 200.25, posGlobalZ = 30.0),
        )
        d != null && d.x == 12.5f && d.y == 200.25f && d.z == 30f
    }
}
