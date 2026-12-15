package app.linkpoint.quest.tools

import app.linkpoint.core.model.EstateCovenantInfo
import app.linkpoint.quest.xr.EstateCovenantPanelHit
import app.linkpoint.quest.xr.EstateCovenantPanelLayout
import app.linkpoint.quest.xr.EstateCovenantPanelState
import app.linkpoint.quest.xr.TeleportPanelItem
import app.linkpoint.quest.xr.TeleportPanelLayout
import app.linkpoint.quest.xr.VrEstateCovenant
import app.linkpoint.quest.xr.estateCovenantLine
import app.linkpoint.quest.xr.estateNameLine
import app.linkpoint.quest.xr.estateOwnerLine
import app.linkpoint.quest.xr.estateUpdatedLine
import app.linkpoint.quest.xr.renderEstateCovenantPanelPixels
import app.linkpoint.quest.xr.renderTeleportPanelPixels
import app.linkpoint.quest.xr.TeleportPanelState
import app.linkpoint.quest.xr.utcDateOf
import java.util.UUID

/**
 * ProbeHarness section 408 (M6 step 354) lives in its
 * own file, like sections 332-407: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: Messages.estateCovenantRequest (Low 203) and
 * the EstateCovenantReply (Low 204) decode sat vendored
 * with no caller and no dispatch arm — the flat viewer
 * asks on opening its estate tools, this shell could
 * not read whose estate it stood in at all. Now the
 * teleport HISTORY band halves for COVENANT, opening
 * asks at once, and the view shows estate / owner /
 * updated / covenant with REFRESH re-asking.
 */
internal fun estateCovenantChecks() {
    val covenantId = UUID.fromString("55555555-5555-5555-5555-555555555555")
    val ownerId = UUID.fromString("66666666-6666-6666-6666-666666666666")
    val info = EstateCovenantInfo(
        covenantId = covenantId,
        timestamp = 1_767_225_600L, // 2026-01-01T00:00:00Z
        estateName = "Heliotrope",
        estateOwnerId = ownerId,
    )

    // --- 408. M6, the estate covenant, step 354
    // (docs/M6-ESTATE-COVENANT.md).
    check("covenant starts empty, ask marks loading in its region") {
        val s = VrEstateCovenant.EMPTY.markLoading("Heliotrope")
        VrEstateCovenant.EMPTY.info == null &&
            s.loading && !s.failed && s.regionName == "Heliotrope" && s.info == null
    }
    check("covenant reply replaces whole and clears the ask") {
        val s = VrEstateCovenant.EMPTY.markLoading("Heliotrope")
            .markFailed().withInfo(info)
        s.info == info && !s.loading && !s.failed && s.regionName == "Heliotrope"
    }
    check("covenant re-ask in the same region keeps the record on show") {
        val s = VrEstateCovenant.EMPTY.markLoading("Heliotrope")
            .withInfo(info).markLoading("Heliotrope")
        s.info == info && s.loading
    }
    check("covenant ask after a teleport drops the old region's record") {
        val s = VrEstateCovenant.EMPTY.markLoading("Heliotrope")
            .withInfo(info).markLoading("Elsewhere")
        s.info == null && s.loading && s.regionName == "Elsewhere"
    }
    check("covenant failed ask keeps the record, names the failure state") {
        val s = VrEstateCovenant.EMPTY.markLoading("Heliotrope")
            .withInfo(info).markLoading("Heliotrope").markFailed()
        s.info == info && s.failed && !s.loading
    }
    check("covenant lines name estate, owner, date and notecard whole") {
        estateNameLine(info) == "ESTATE: Heliotrope" &&
            estateOwnerLine("Joe Resident") == "OWNER: Joe Resident" &&
            estateUpdatedLine(info) == "UPDATED: 2026-01-01 UTC" &&
            estateCovenantLine(info) == "COVENANT: $covenantId"
    }
    check("covenant blank fields read unnamed, Resident, dash and none") {
        val blank = EstateCovenantInfo(UUID(0, 0), 0L, "  ", UUID(0, 0))
        estateNameLine(blank) == "ESTATE: UNNAMED ESTATE" &&
            estateOwnerLine("") == "OWNER: Resident" &&
            estateUpdatedLine(blank) == "UPDATED: -" &&
            estateCovenantLine(blank) == "COVENANT: NONE"
    }
    check("covenant UTC date holds epoch, leap day and year ends") {
        utcDateOf(0L) == "1970-01-01" &&
            utcDateOf(951_782_400L) == "2000-02-29" &&
            utcDateOf(1_735_603_200L) == "2024-12-31" &&
            utcDateOf(1_735_689_600L) == "2025-01-01"
    }
    check("covenant panel hits refresh and back, gaps and non-finite miss") {
        EstateCovenantPanelLayout.itemAt(0.5f, 0.70f) ==
            EstateCovenantPanelHit.Refresh &&
            EstateCovenantPanelLayout.itemAt(0.5f, 0.80f) ==
            EstateCovenantPanelHit.Back &&
            EstateCovenantPanelLayout.itemAt(0.5f, 0.30f) == null &&
            EstateCovenantPanelLayout.itemAt(Float.NaN, 0.70f) == null
    }
    check("covenant teleport band thirds since step 355: covenant middle") {
        TeleportPanelLayout.itemAt(0.19f, 0.70f) == TeleportPanelItem.HISTORY &&
            TeleportPanelLayout.itemAt(0.50f, 0.70f) == TeleportPanelItem.COVENANT &&
            TeleportPanelLayout.itemAt(0.34f, 0.70f) == null
    }
    check("covenant render draws record rows, loading differs from loaded") {
        val loaded = renderEstateCovenantPanelPixels(
            EstateCovenantPanelState(
                covenant = VrEstateCovenant.EMPTY.markLoading("Heliotrope").withInfo(info),
                ownerName = "Joe Resident",
            ), 1024, 512,
        )
        val loading = renderEstateCovenantPanelPixels(
            EstateCovenantPanelState(
                covenant = VrEstateCovenant.EMPTY.markLoading("Heliotrope"),
            ), 1024, 512,
        )
        val teleport = renderTeleportPanelPixels(TeleportPanelState(), 1024, 512)
        loaded.size == 1024 * 512 * 4 &&
            !loaded.contentEquals(loading) &&
            teleport.size == 1024 * 512 * 4
    }
}
