package app.linkpoint.quest.tools

import app.linkpoint.core.image.TextureData
import app.linkpoint.core.model.AvatarClassifiedDetail
import app.linkpoint.quest.xr.CLASSIFIED_SNAPSHOT_STATUS_NO_DETAIL
import app.linkpoint.quest.xr.CLASSIFIED_SNAPSHOT_STATUS_NO_SNAPSHOT
import app.linkpoint.quest.xr.CLASSIFIED_TELEPORT_STATUS_NO_DETAIL
import app.linkpoint.quest.xr.CLASSIFIED_TELEPORT_STATUS_NO_POSITION
import app.linkpoint.quest.xr.CLASSIFIED_TELEPORT_STATUS_NO_REGION
import app.linkpoint.quest.xr.ProfileEntry
import app.linkpoint.quest.xr.ProfileListTab
import app.linkpoint.quest.xr.ProfilePanelHit
import app.linkpoint.quest.xr.ProfilePanelLayout
import app.linkpoint.quest.xr.ProfilePanelState
import app.linkpoint.quest.xr.TeleportForm
import app.linkpoint.quest.xr.TexturePreviewPanelHit
import app.linkpoint.quest.xr.TexturePreviewPanelLayout
import app.linkpoint.quest.xr.TexturePreviewPanelState
import app.linkpoint.quest.xr.classifiedSnapshotId
import app.linkpoint.quest.xr.classifiedSnapshotRefusal
import app.linkpoint.quest.xr.classifiedSnapshotTitle
import app.linkpoint.quest.xr.classifiedTeleportDestination
import app.linkpoint.quest.xr.classifiedTeleportRefusal
import app.linkpoint.quest.xr.renderProfilePanelPixels
import app.linkpoint.quest.xr.renderTexturePreviewPanelPixels
import java.util.UUID
import kotlin.math.abs

/**
 * ProbeHarness section 438 (M6 step 384) lives in
 * its own file, like sections 332-437:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: step 382's profile classified detail
 * was read-only (BACK TO CLASSIFIEDS / REFRESH
 * halves) while the search view's classified
 * detail could teleport (step 360) and show its
 * snapshot (step 361), and the pick detail gained
 * both in step 383. Now the profile classified
 * band quarters into BACK / TELEPORT / SNAPSHOT /
 * REFRESH on the pick band's own rects: TELEPORT
 * turns the record into the step-19 destination
 * through the standing pure model, SNAPSHOT opens
 * the texture preview over the profile fetched by
 * that id over GetTexture, both refusing honestly
 * — nothing sent, nothing fetched — when no record
 * has answered, the region name is blank, the
 * position is absent / non-finite / negative / out
 * of range, or the record carries no snapshot id.
 * Docs: docs/M6-PROFILE-CLASSIFIED-TELEPORT-SNAPSHOT.md.
 */
internal fun profileClassifiedTeleportSnapshotChecks() {
    val snapshotId = UUID.randomUUID()
    val detail = AvatarClassifiedDetail(
        classifiedId = UUID.randomUUID(), creatorId = UUID.randomUUID(),
        creationDate = 1_700_000_000L, expirationDate = 1_798_761_600L,
        category = 3, name = "Sofa for sale",
        description = "A comfy sofa.", parcelId = UUID.randomUUID(),
        parentEstate = 7L, snapshotId = snapshotId, simName = "Haven",
        posGlobalX = 256_128.4, posGlobalY = 256_064.6,
        posGlobalZ = 22.0, parcelName = "Corner Lot", flags = 5,
        priceForListing = 50,
    )

    // --- 438. M6, profile classified teleport +
    // snapshot, step 384
    // (docs/M6-PROFILE-CLASSIFIED-TELEPORT-SNAPSHOT.md).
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
        classifiedTeleportRefusal(null) == CLASSIFIED_TELEPORT_STATUS_NO_DETAIL &&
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
            classifiedTeleportDestination(detail.copy(posGlobalZ = Double.NaN)) == null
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
    check("teleport refusal order is record, then region, then position") {
        classifiedTeleportRefusal(detail.copy(simName = "", posGlobalX = Double.NaN)) ==
            CLASSIFIED_TELEPORT_STATUS_NO_REGION &&
            CLASSIFIED_TELEPORT_STATUS_NO_POSITION == "NO POSITION"
    }
    check("snapshot id is the record's own, no refusal") {
        classifiedSnapshotId(detail) == snapshotId &&
            classifiedSnapshotRefusal(detail) == null
    }
    check("snapshot: no record refuses NO DETAIL YET, null id NO SNAPSHOT") {
        classifiedSnapshotRefusal(null) == CLASSIFIED_SNAPSHOT_STATUS_NO_DETAIL &&
            classifiedSnapshotId(null) == null &&
            classifiedSnapshotRefusal(detail.copy(snapshotId = UUID(0L, 0L))) ==
            CLASSIFIED_SNAPSHOT_STATUS_NO_SNAPSHOT &&
            CLASSIFIED_SNAPSHOT_STATUS_NO_SNAPSHOT == "NO SNAPSHOT" &&
            classifiedSnapshotId(detail.copy(snapshotId = UUID(0L, 0L))) == null
    }
    check("snapshot title is the classified's name, SNAPSHOT when none sent") {
        classifiedSnapshotTitle(detail) == "Sofa for sale" &&
            classifiedSnapshotTitle(detail.copy(name = "  ")) == "SNAPSHOT" &&
            classifiedSnapshotTitle(null) == "SNAPSHOT"
    }
    check("classified quarters share the pick band's own rects") {
        ProfilePanelLayout.classifiedBackButton ==
            ProfilePanelLayout.pickBackButton &&
            ProfilePanelLayout.classifiedTeleportButton ==
            ProfilePanelLayout.pickTeleportButton &&
            ProfilePanelLayout.classifiedSnapshotButton ==
            ProfilePanelLayout.pickSnapshotButton &&
            ProfilePanelLayout.classifiedRefreshButton ==
            ProfilePanelLayout.pickRefreshButton
    }
    check("band quarters BACK/TELEPORT/SNAPSHOT/REFRESH, gaps inert") {
        fun centre(rect: app.linkpoint.quest.xr.PanelRect) =
            (rect.x + rect.w / 2) to (rect.y + rect.h / 2)
        val (bx, by) = centre(ProfilePanelLayout.classifiedBackButton)
        val (tx, _) = centre(ProfilePanelLayout.classifiedTeleportButton)
        val (sx, _) = centre(ProfilePanelLayout.classifiedSnapshotButton)
        val (rx, _) = centre(ProfilePanelLayout.classifiedRefreshButton)
        val gapX = (ProfilePanelLayout.classifiedBackButton.x +
            ProfilePanelLayout.classifiedBackButton.w +
            ProfilePanelLayout.classifiedTeleportButton.x) / 2
        ProfilePanelLayout.hitAt(bx, by, listTabShowing = true, classifiedDetailShowing = true) ==
            ProfilePanelHit.ClassifiedBack &&
            ProfilePanelLayout.hitAt(tx, by, listTabShowing = true, classifiedDetailShowing = true) ==
            ProfilePanelHit.ClassifiedTeleport &&
            ProfilePanelLayout.hitAt(sx, by, listTabShowing = true, classifiedDetailShowing = true) ==
            ProfilePanelHit.ClassifiedSnapshot &&
            ProfilePanelLayout.hitAt(rx, by, listTabShowing = true, classifiedDetailShowing = true) ==
            ProfilePanelHit.Refresh &&
            ProfilePanelLayout.hitAt(gapX, by, listTabShowing = true, classifiedDetailShowing = true) ==
            null &&
            ProfilePanelLayout.hitAt(tx, by, listTabShowing = true) ==
            ProfilePanelHit.Refresh
    }
    check("detail renders band quarters, teleporting dims only its quarter") {
        val entry = ProfileEntry(
            avatarId = detail.creatorId, aboutText = "about", bornOn = "",
            partnerId = UUID(0, 0), profileUrl = "", imageId = UUID(0, 0),
        )
        fun render(teleporting: Boolean) = renderProfilePanelPixels(
            ProfilePanelState(
                displayName = "Peer Resident", entry = entry,
                listTab = ProfileListTab.CLASSIFIEDS,
                classifiedDetailOpen = true,
                classifiedDetail = detail,
                classifiedTeleporting = teleporting,
            ),
            1024, 512,
        )
        val bright = render(false)
        val dimmed = render(true)
        bright.size == 1024 * 512 * 4 &&
            !bright.contentEquals(dimmed) &&
            bright.contentEquals(render(false))
    }
    check("snapshot picture renders fitted, loading and failed distinct") {
        val bytes = ByteArray(4 * 4 * 4) { 0x7F }
        val picture = renderTexturePreviewPanelPixels(
            TexturePreviewPanelState(
                title = classifiedSnapshotTitle(detail),
                texture = TextureData(4, 4, false, listOf(bytes)),
            ), 1024, 512,
        )
        val loading = renderTexturePreviewPanelPixels(
            TexturePreviewPanelState(
                title = classifiedSnapshotTitle(detail), loading = true,
            ), 1024, 512,
        )
        val failed = renderTexturePreviewPanelPixels(
            TexturePreviewPanelState(
                title = classifiedSnapshotTitle(detail), failed = true,
                status = "COULD NOT LOAD", statusError = true,
            ), 1024, 512,
        )
        picture.size == 1024 * 512 * 4 &&
            !picture.contentEquals(loading) &&
            !loading.contentEquals(failed) &&
            !picture.contentEquals(failed)
    }
    check("picture view hit is BACK only, picture itself inert") {
        val b = TexturePreviewPanelLayout.backButton
        TexturePreviewPanelLayout.hitAt(b.x + b.w / 2, b.y + b.h / 2) ==
            TexturePreviewPanelHit.Back &&
            TexturePreviewPanelLayout.hitAt(0.5f, 0.35f) == null &&
            TexturePreviewPanelLayout.hitAt(Float.NaN, 0.5f) == null
    }
}
