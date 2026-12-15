package app.linkpoint.quest.tools

import app.linkpoint.core.model.AvatarClassifiedDetail
import app.linkpoint.quest.xr.CLASSIFIED_DELETE_ARM_LINE
import app.linkpoint.quest.xr.CLASSIFIED_DELETE_SENT_LINE
import app.linkpoint.quest.xr.ClassifiedDetailPanelHit
import app.linkpoint.quest.xr.ClassifiedDetailPanelLayout
import app.linkpoint.quest.xr.ClassifiedDetailPanelState
import app.linkpoint.quest.xr.ClassifiedSearchPanelLayout
import app.linkpoint.quest.xr.classifiedDeleteArm
import app.linkpoint.quest.xr.classifiedDeleteArmStale
import app.linkpoint.quest.xr.classifiedDeleteRefusal
import app.linkpoint.quest.xr.renderClassifiedDetailPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 418 (M6 step 364) lives in
 * its own file, like sections 332-417:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: Messages.classifiedDelete
 * (ClassifiedDelete, Low 46) sat vendored with no
 * caller — the detail could read, teleport to
 * and picture a classified, but the wearer could
 * not take their own listing down. Now DELETE
 * thirds the detail band, two taps arm and send
 * our own listing only, DELETE SENT never
 * DELETED.
 */
internal fun classifiedDeleteChecks() {
    val ownId = UUID.randomUUID()
    val detail = AvatarClassifiedDetail(
        classifiedId = UUID.randomUUID(), creatorId = ownId,
        creationDate = 1_700_000_000L, expirationDate = 1_798_761_600L,
        category = 3, name = "Sofa", description = "A comfy sofa.",
        parcelId = UUID.randomUUID(), parentEstate = 7L,
        snapshotId = UUID.randomUUID(), simName = "Haven",
        posGlobalX = 256_128.4, posGlobalY = 256_064.6, posGlobalZ = 22.0,
        parcelName = "Corner Lot", flags = 5, priceForListing = 50,
    )
    val other = detail.copy(
        classifiedId = UUID.randomUUID(), creatorId = UUID.randomUUID(),
    )

    // --- 418. M6, classified delete, step 364
    // (docs/M6-CLASSIFIEDS-SEARCH.md).
    check("own listing arms carrying its classified id") {
        classifiedDeleteRefusal(detail, ownId) == null &&
            classifiedDeleteArm(detail, ownId)?.classifiedId ==
            detail.classifiedId
    }
    check("no record answered yet refuses, nothing arms") {
        classifiedDeleteRefusal(null, ownId) == "NO DETAIL YET" &&
            classifiedDeleteArm(null, ownId) == null
    }
    check("own id unknown refuses, ownership unproven") {
        classifiedDeleteRefusal(detail, null) == "OWN ID UNKNOWN" &&
            classifiedDeleteArm(detail, null) == null
    }
    check("another resident's listing refuses, never sent") {
        classifiedDeleteRefusal(other, ownId) ==
            "NOT YOUR CLASSIFIED" &&
            classifiedDeleteArm(other, ownId) == null
    }
    check("refusal order is record, then own id, then creator") {
        classifiedDeleteRefusal(null, null) == "NO DETAIL YET" &&
            classifiedDeleteRefusal(other, null) == "OWN ID UNKNOWN"
    }
    check("arm over the same detail is not stale") {
        val arm = classifiedDeleteArm(detail, ownId)
        arm != null && !classifiedDeleteArmStale(arm, detail)
    }
    check("arm over a replaced or closed detail is stale") {
        val arm = classifiedDeleteArm(detail, ownId)
        arm != null && classifiedDeleteArmStale(arm, other) &&
            classifiedDeleteArmStale(arm, null)
    }
    check("arm line names the second tap whole") {
        CLASSIFIED_DELETE_ARM_LINE ==
            "TAP AGAIN TO DELETE CLASSIFIED"
    }
    check("sent line never claims deleted") {
        CLASSIFIED_DELETE_SENT_LINE == "DELETE SENT - GRID DECIDES" &&
            !CLASSIFIED_DELETE_SENT_LINE.contains("DELETED")
    }
    // Step 372 quarters the band (EDIT joins), so
    // the thirds geometry checks read quarters now.
    check("band quarters hit teleport snapshot edit delete, gaps miss") {
        val l = ClassifiedDetailPanelLayout
        fun centre(r: app.linkpoint.quest.xr.PanelRect) =
            l.hitAt(r.x + r.w / 2, r.y + r.h / 2)
        centre(l.teleportButton) == ClassifiedDetailPanelHit.Teleport &&
            centre(l.snapshotButton) ==
            ClassifiedDetailPanelHit.Snapshot &&
            centre(l.editButton) == ClassifiedDetailPanelHit.Edit &&
            centre(l.deleteButton) == ClassifiedDetailPanelHit.Delete &&
            l.hitAt(
                (l.teleportButton.x + l.teleportButton.w +
                    l.snapshotButton.x) / 2,
                l.teleportButton.y + l.teleportButton.h / 2,
            ) == null &&
            l.hitAt(
                (l.snapshotButton.x + l.snapshotButton.w +
                    l.editButton.x) / 2,
                l.snapshotButton.y + l.snapshotButton.h / 2,
            ) == null &&
            l.hitAt(
                (l.editButton.x + l.editButton.w +
                    l.deleteButton.x) / 2,
                l.editButton.y + l.editButton.h / 2,
            ) == null
    }
    check("band quarters share the band row and span, footer unmoved") {
        val l = ClassifiedDetailPanelLayout
        val band = ClassifiedSearchPanelLayout.filterButton
        l.teleportButton.x == band.x &&
            l.teleportButton.y == band.y &&
            l.snapshotButton.y == band.y &&
            l.editButton.y == band.y &&
            l.deleteButton.y == band.y &&
            l.teleportButton.h == band.h &&
            l.teleportButton.w == l.snapshotButton.w &&
            l.snapshotButton.w == l.editButton.w &&
            l.editButton.w == l.deleteButton.w &&
            kotlin.math.abs(
                (l.deleteButton.x + l.deleteButton.w) -
                    (band.x + band.w),
            ) < 0.001f &&
            l.backButton == ClassifiedSearchPanelLayout.backButton &&
            l.prevButton == ClassifiedSearchPanelLayout.prevButton &&
            l.nextButton == ClassifiedSearchPanelLayout.nextButton
    }
    check("armed and unavailable delete render apart, label fits") {
        val standing = renderClassifiedDetailPanelPixels(
            ClassifiedDetailPanelState(
                lines = listOf("NAME: Sofa"), deleteAvailable = true,
            ), 1024, 512,
        )
        val armed = renderClassifiedDetailPanelPixels(
            ClassifiedDetailPanelState(
                lines = listOf("NAME: Sofa"), deleteAvailable = true,
                deleteArmed = true,
            ), 1024, 512,
        )
        val unavailable = renderClassifiedDetailPanelPixels(
            ClassifiedDetailPanelState(lines = listOf("NAME: Sofa")),
            1024, 512,
        )
        // DELETE at value type (scale 3, 18 px a
        // char) inside the quarter's 208 px (step
        // 372 quartered the band).
        val quarterPx =
            (ClassifiedDetailPanelLayout.deleteButton.w * 1024).toInt()
        !standing.contentEquals(armed) &&
            !standing.contentEquals(unavailable) &&
            "DELETE".length * 18 <= quarterPx &&
            "TELEPORT".length * 18 <= quarterPx
    }
}
