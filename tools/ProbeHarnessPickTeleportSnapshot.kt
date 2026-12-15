package app.linkpoint.quest.tools

import app.linkpoint.core.image.TextureData
import app.linkpoint.core.model.AvatarPickDetail
import app.linkpoint.quest.xr.PICK_SNAPSHOT_STATUS_NO_DETAIL
import app.linkpoint.quest.xr.PICK_SNAPSHOT_STATUS_NO_SNAPSHOT
import app.linkpoint.quest.xr.PICK_TELEPORT_STATUS_NO_DETAIL
import app.linkpoint.quest.xr.PICK_TELEPORT_STATUS_NO_POSITION
import app.linkpoint.quest.xr.PICK_TELEPORT_STATUS_NO_REGION
import app.linkpoint.quest.xr.ProfileEntry
import app.linkpoint.quest.xr.ProfileListTab
import app.linkpoint.quest.xr.ProfilePanelHit
import app.linkpoint.quest.xr.ProfilePanelLayout
import app.linkpoint.quest.xr.ProfilePanelState
import app.linkpoint.quest.xr.TeleportForm
import app.linkpoint.quest.xr.TexturePreviewPanelHit
import app.linkpoint.quest.xr.TexturePreviewPanelLayout
import app.linkpoint.quest.xr.TexturePreviewPanelState
import app.linkpoint.quest.xr.pickSnapshotId
import app.linkpoint.quest.xr.pickSnapshotRefusal
import app.linkpoint.quest.xr.pickSnapshotTitle
import app.linkpoint.quest.xr.pickTeleportDestination
import app.linkpoint.quest.xr.pickTeleportRefusal
import app.linkpoint.quest.xr.renderProfilePanelPixels
import app.linkpoint.quest.xr.renderTexturePreviewPanelPixels
import java.util.UUID
import kotlin.math.abs

/**
 * ProbeHarness section 437 (M6 step 383) lives in
 * its own file, like sections 332-436:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: step 381's pick detail showed the region
 * name, global position and decoded snapshot id but
 * claimed neither teleport nor picture. Now the
 * pick band quarters into BACK / TELEPORT /
 * SNAPSHOT / REFRESH: TELEPORT turns the record
 * into the step-19 destination (name lookup +
 * teleportTo, the classified detail's step 360),
 * SNAPSHOT opens the texture preview over the
 * profile fetched by that id over GetTexture (step
 * 361), both refusing honestly — nothing sent,
 * nothing fetched — when no record has answered,
 * the region name is blank, the position is absent
 * / non-finite / negative / out of range, or the
 * record carries no snapshot id. Docs:
 * docs/M6-PICK-TELEPORT-SNAPSHOT.md.
 */
internal fun pickTeleportSnapshotChecks() {
    val snapshotId = UUID.randomUUID()
    val detail = AvatarPickDetail(
        pickId = UUID.randomUUID(), creatorId = UUID.randomUUID(),
        topPick = true, parcelId = UUID.randomUUID(),
        name = "Home", description = "Where I live",
        snapshotId = snapshotId, userName = "Peer Resident",
        originalName = "Peer", simName = "Haven",
        posGlobalX = 256_128.4, posGlobalY = 256_064.6, posGlobalZ = 22.0,
        sortOrder = 0, enabled = true,
    )

    // --- 437. M6, pick teleport + snapshot, step 383
    // (docs/M6-PICK-TELEPORT-SNAPSHOT.md).
    check("destination is region name + globals modulo one tile, Z as sent") {
        val d = pickTeleportDestination(detail)
        d != null && d.region == "Haven" &&
            abs(d.x - 128.4f) < 0.01f && abs(d.y - 64.6f) < 0.01f &&
            d.z == 22f && pickTeleportRefusal(detail) == null
    }
    check("tile boundary reads as tile origin, near-edge stays inside 0..256") {
        val edge = pickTeleportDestination(
            detail.copy(posGlobalX = 256_000.0, posGlobalY = 255.99999),
        )
        edge != null && edge.x == 0f && edge.y in 0f..256f
    }
    check("region name is trimmed, destination matches the form's parse") {
        val d = pickTeleportDestination(detail.copy(simName = "  Haven  "))
        val form = TeleportForm(region = "Haven", x = "128.4", y = "64.6", z = "22")
            .parse()
        d != null && form != null && d.region == form.region &&
            abs(d.x - form.x) < 0.01f && abs(d.y - form.y) < 0.01f &&
            d.z == form.z
    }
    check("no record answered yet refuses NO DETAIL YET, no destination") {
        pickTeleportRefusal(null) == PICK_TELEPORT_STATUS_NO_DETAIL &&
            PICK_TELEPORT_STATUS_NO_DETAIL == "NO DETAIL YET" &&
            pickTeleportDestination(null) == null
    }
    check("blank region name refuses NO REGION even with a position") {
        pickTeleportRefusal(detail.copy(simName = "  ")) ==
            PICK_TELEPORT_STATUS_NO_REGION &&
            PICK_TELEPORT_STATUS_NO_REGION == "NO REGION" &&
            pickTeleportDestination(detail.copy(simName = "")) == null
    }
    check("non-finite position refuses NO POSITION, never a guessed spot") {
        pickTeleportRefusal(detail.copy(posGlobalX = Double.NaN)) ==
            PICK_TELEPORT_STATUS_NO_POSITION &&
            pickTeleportRefusal(
                detail.copy(posGlobalY = Double.POSITIVE_INFINITY),
            ) == PICK_TELEPORT_STATUS_NO_POSITION &&
            pickTeleportDestination(detail.copy(posGlobalZ = Double.NaN)) == null
    }
    check("absent all-zero and negative positions refuse NO POSITION") {
        pickTeleportRefusal(
            detail.copy(posGlobalX = 0.0, posGlobalY = 0.0, posGlobalZ = 0.0),
        ) == PICK_TELEPORT_STATUS_NO_POSITION &&
            pickTeleportRefusal(detail.copy(posGlobalX = -1.0)) ==
            PICK_TELEPORT_STATUS_NO_POSITION &&
            pickTeleportRefusal(detail.copy(posGlobalZ = -0.5)) ==
            PICK_TELEPORT_STATUS_NO_POSITION
    }
    check("Z validates to the form range: 4096 sends, past it refuses") {
        val top = pickTeleportDestination(detail.copy(posGlobalZ = 4096.0))
        top != null && top.z == 4096f &&
            pickTeleportRefusal(detail.copy(posGlobalZ = 4096.5)) ==
            PICK_TELEPORT_STATUS_NO_POSITION &&
            pickTeleportDestination(detail.copy(posGlobalZ = 5000.0)) == null
    }
    check("teleport refusal order is record, then region, then position") {
        pickTeleportRefusal(detail.copy(simName = "", posGlobalX = Double.NaN)) ==
            PICK_TELEPORT_STATUS_NO_REGION &&
            PICK_TELEPORT_STATUS_NO_POSITION == "NO POSITION"
    }
    check("snapshot id is the record's own, no refusal") {
        pickSnapshotId(detail) == snapshotId &&
            pickSnapshotRefusal(detail) == null
    }
    check("snapshot: no record refuses NO DETAIL YET, null id NO SNAPSHOT") {
        pickSnapshotRefusal(null) == PICK_SNAPSHOT_STATUS_NO_DETAIL &&
            pickSnapshotId(null) == null &&
            pickSnapshotRefusal(detail.copy(snapshotId = UUID(0L, 0L))) ==
            PICK_SNAPSHOT_STATUS_NO_SNAPSHOT &&
            PICK_SNAPSHOT_STATUS_NO_SNAPSHOT == "NO SNAPSHOT" &&
            pickSnapshotId(detail.copy(snapshotId = UUID(0L, 0L))) == null
    }
    check("snapshot title is the pick's name, SNAPSHOT when none sent") {
        pickSnapshotTitle(detail) == "Home" &&
            pickSnapshotTitle(detail.copy(name = "  ")) == "SNAPSHOT" &&
            pickSnapshotTitle(null) == "SNAPSHOT"
    }
    check("band quarters BACK/TELEPORT/SNAPSHOT/REFRESH, gaps inert") {
        fun centre(rect: app.linkpoint.quest.xr.PanelRect) =
            (rect.x + rect.w / 2) to (rect.y + rect.h / 2)
        val (bx, by) = centre(ProfilePanelLayout.pickBackButton)
        val (tx, _) = centre(ProfilePanelLayout.pickTeleportButton)
        val (sx, _) = centre(ProfilePanelLayout.pickSnapshotButton)
        val (rx, _) = centre(ProfilePanelLayout.pickRefreshButton)
        val gapX = (ProfilePanelLayout.pickBackButton.x +
            ProfilePanelLayout.pickBackButton.w +
            ProfilePanelLayout.pickTeleportButton.x) / 2
        ProfilePanelLayout.hitAt(bx, by, listTabShowing = true, pickDetailShowing = true) ==
            ProfilePanelHit.PickBack &&
            ProfilePanelLayout.hitAt(tx, by, listTabShowing = true, pickDetailShowing = true) ==
            ProfilePanelHit.PickTeleport &&
            ProfilePanelLayout.hitAt(sx, by, listTabShowing = true, pickDetailShowing = true) ==
            ProfilePanelHit.PickSnapshot &&
            ProfilePanelLayout.hitAt(rx, by, listTabShowing = true, pickDetailShowing = true) ==
            ProfilePanelHit.Refresh &&
            ProfilePanelLayout.hitAt(gapX, by, listTabShowing = true, pickDetailShowing = true) ==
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
                listTab = ProfileListTab.PICKS, pickDetailOpen = true,
                pickDetail = detail, pickTeleporting = teleporting,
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
                title = pickSnapshotTitle(detail),
                texture = TextureData(4, 4, false, listOf(bytes)),
            ), 1024, 512,
        )
        val loading = renderTexturePreviewPanelPixels(
            TexturePreviewPanelState(
                title = pickSnapshotTitle(detail), loading = true,
            ), 1024, 512,
        )
        val failed = renderTexturePreviewPanelPixels(
            TexturePreviewPanelState(
                title = pickSnapshotTitle(detail), failed = true,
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
