package app.linkpoint.quest.tools

import app.linkpoint.core.image.TextureData
import app.linkpoint.core.model.AvatarClassifiedDetail
import app.linkpoint.quest.xr.CLASSIFIED_SNAPSHOT_STATUS_NO_DETAIL
import app.linkpoint.quest.xr.CLASSIFIED_SNAPSHOT_STATUS_NO_SNAPSHOT
import app.linkpoint.quest.xr.ClassifiedDetailPanelHit
import app.linkpoint.quest.xr.ClassifiedDetailPanelLayout
import app.linkpoint.quest.xr.ClassifiedDetailPanelState
import app.linkpoint.quest.xr.ClassifiedSearchPanelLayout
import app.linkpoint.quest.xr.TexturePreviewPanelHit
import app.linkpoint.quest.xr.TexturePreviewPanelLayout
import app.linkpoint.quest.xr.TexturePreviewPanelState
import app.linkpoint.quest.xr.classifiedSnapshotId
import app.linkpoint.quest.xr.classifiedSnapshotRefusal
import app.linkpoint.quest.xr.classifiedSnapshotTitle
import app.linkpoint.quest.xr.renderClassifiedDetailPanelPixels
import app.linkpoint.quest.xr.renderTexturePreviewPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 415 (M6 step 361) lives in
 * its own file, like sections 332-414:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: step 359's classified detail decoded the
 * snapshot id and did not render it — an id is not
 * a picture. Now SNAPSHOT on the detail (the free
 * band's right half, TELEPORT keeping the left)
 * opens the texture preview's panel over the
 * detail, fetched by that id over GetTexture,
 * refusing honestly — nothing opened, nothing
 * fetched — when no record has answered or the
 * record carries no snapshot id.
 */
internal fun classifiedSnapshotChecks() {
    val snapshotId = UUID.randomUUID()
    val detail = AvatarClassifiedDetail(
        classifiedId = UUID.randomUUID(), creatorId = UUID.randomUUID(),
        creationDate = 1_700_000_000L, expirationDate = 1_798_761_600L,
        category = 3, name = "Sofa", description = "A comfy sofa.",
        parcelId = UUID.randomUUID(), parentEstate = 7L,
        snapshotId = snapshotId, simName = "Haven",
        posGlobalX = 256_128.4, posGlobalY = 256_064.6, posGlobalZ = 22.0,
        parcelName = "Corner Lot", flags = 5, priceForListing = 50,
    )

    // --- 415. M6, classified snapshot, step 361
    // (docs/M6-CLASSIFIEDS-SEARCH.md).
    check("snapshot id is the record's own, no refusal") {
        classifiedSnapshotId(detail) == snapshotId &&
            classifiedSnapshotRefusal(detail) == null
    }
    check("no record answered yet refuses NO DETAIL YET, no id") {
        classifiedSnapshotRefusal(null) ==
            CLASSIFIED_SNAPSHOT_STATUS_NO_DETAIL &&
            CLASSIFIED_SNAPSHOT_STATUS_NO_DETAIL == "NO DETAIL YET" &&
            classifiedSnapshotId(null) == null
    }
    check("null snapshot id refuses NO SNAPSHOT, never fetched") {
        val none = detail.copy(snapshotId = UUID(0L, 0L))
        classifiedSnapshotRefusal(none) ==
            CLASSIFIED_SNAPSHOT_STATUS_NO_SNAPSHOT &&
            CLASSIFIED_SNAPSHOT_STATUS_NO_SNAPSHOT == "NO SNAPSHOT" &&
            classifiedSnapshotId(none) == null
    }
    check("title is the classified's name, SNAPSHOT when none sent") {
        classifiedSnapshotTitle(detail) == "Sofa" &&
            classifiedSnapshotTitle(detail.copy(name = "  ")) ==
            "SNAPSHOT" &&
            classifiedSnapshotTitle(null) == "SNAPSHOT"
    }
    check("band halves: TELEPORT left, SNAPSHOT right, gap inert") {
        val t = ClassifiedDetailPanelLayout.teleportButton
        val sn = ClassifiedDetailPanelLayout.snapshotButton
        val band = ClassifiedSearchPanelLayout.filterButton
        ClassifiedDetailPanelLayout.hitAt(t.x + t.w / 2, t.y + t.h / 2) ==
            ClassifiedDetailPanelHit.Teleport &&
            ClassifiedDetailPanelLayout.hitAt(
                sn.x + sn.w / 2, sn.y + sn.h / 2,
            ) == ClassifiedDetailPanelHit.Snapshot &&
            t.x == band.x && t.y == band.y && t.h == band.h &&
            sn.y == band.y && sn.h == band.h &&
            kotlin.math.abs((sn.x + sn.w) - (band.x + band.w)) < 0.001f &&
            ClassifiedDetailPanelLayout.hitAt(
                (t.x + t.w + sn.x) / 2, t.y + t.h / 2,
            ) == null
    }
    check("footer rects unmoved by the band split") {
        ClassifiedDetailPanelLayout.backButton ==
            ClassifiedSearchPanelLayout.backButton &&
            ClassifiedDetailPanelLayout.prevButton ==
            ClassifiedSearchPanelLayout.prevButton &&
            ClassifiedDetailPanelLayout.nextButton ==
            ClassifiedSearchPanelLayout.nextButton
    }
    check("detail renders both band buttons, teleporting dims only its half") {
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
    check("snapshot refusal order is record, then picture") {
        classifiedSnapshotRefusal(null) ==
            CLASSIFIED_SNAPSHOT_STATUS_NO_DETAIL &&
            classifiedSnapshotRefusal(
                detail.copy(snapshotId = UUID(0L, 0L), name = ""),
            ) == CLASSIFIED_SNAPSHOT_STATUS_NO_SNAPSHOT
    }
    check("a second classified's snapshot is its own id, never the first") {
        val other = UUID.randomUUID()
        classifiedSnapshotId(detail.copy(snapshotId = other)) == other &&
            classifiedSnapshotId(detail) == snapshotId
    }
    check("detail lines still claim no snapshot id as text") {
        val lines = app.linkpoint.quest.xr.classifiedDetailLines(
            detail, "Ada Resident",
        )
        lines.none { it.contains(snapshotId.toString()) }
    }
}
