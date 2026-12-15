package app.linkpoint.quest.tools

import app.linkpoint.core.model.AvatarClassifiedDetail
import app.linkpoint.quest.xr.CLASSIFIED_DESCRIPTION_MAX_LENGTH
import app.linkpoint.quest.xr.CLASSIFIED_EDIT_SEND_LINE
import app.linkpoint.quest.xr.CLASSIFIED_EDIT_SENT_LINE
import app.linkpoint.quest.xr.CLASSIFIED_EDIT_TYPE_DESCRIPTION_LINE
import app.linkpoint.quest.xr.CLASSIFIED_EDIT_TYPE_NAME_LINE
import app.linkpoint.quest.xr.CLASSIFIED_NAME_MAX_LENGTH
import app.linkpoint.quest.xr.ClassifiedDetailPanelLayout
import app.linkpoint.quest.xr.ClassifiedDetailPanelState
import app.linkpoint.quest.xr.ClassifiedEditDraft
import app.linkpoint.quest.xr.ClassifiedSearchPanelLayout
import app.linkpoint.quest.xr.LoginFormField
import app.linkpoint.quest.xr.LoginFormLayout
import app.linkpoint.quest.xr.PanelRect
import app.linkpoint.quest.xr.classifiedDescriptionApplied
import app.linkpoint.quest.xr.classifiedEditDraftStale
import app.linkpoint.quest.xr.classifiedEditRefusal
import app.linkpoint.quest.xr.classifiedNameApplied
import app.linkpoint.quest.xr.renderClassifiedDetailPanelPixels
import app.linkpoint.quest.xr.validateClassifiedEdit
import java.util.UUID

/**
 * ProbeHarness section 426 (M6 step 372) lives
 * in its own file, like sections 332-425:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: Messages.classifiedInfoUpdate sat
 * vendored with no caller — the detail could
 * read, teleport to, picture and delete our own
 * classified, but not edit it. Now EDIT quarters
 * the detail band, the keyboards walk name then
 * description, the draft stands lit and the EDIT
 * tap sends the whole record echoed back apart
 * from name/description, EDIT SENT never EDITED.
 */
internal fun classifiedEditChecks() {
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
    fun draft(name: String, description: String) =
        ClassifiedEditDraft(detail.classifiedId, name, description)

    // --- 426. M6, classified edit, step 372
    // (docs/M6-CLASSIFIED-EDIT.md).
    check("own listing may edit, refusals name themselves") {
        classifiedEditRefusal(detail, ownId) == null &&
            classifiedEditRefusal(null, ownId) == "NO DETAIL YET" &&
            classifiedEditRefusal(detail, null) == "OWN ID UNKNOWN" &&
            classifiedEditRefusal(other, ownId) ==
            "NOT YOUR CLASSIFIED"
    }
    check("refusal order is record, then own id, then creator") {
        classifiedEditRefusal(null, null) == "NO DETAIL YET" &&
            classifiedEditRefusal(other, null) == "OWN ID UNKNOWN"
    }
    check("blank name refuses, never clears, even with a new description") {
        validateClassifiedEdit(detail, draft("", "New.")) ==
            "NAME BLANK" &&
            validateClassifiedEdit(detail, draft("   ", "")) ==
            "NAME BLANK"
    }
    check("both unchanged refuses, trim-equal included") {
        validateClassifiedEdit(
            detail, draft("Sofa", "A comfy sofa."),
        ) == "CLASSIFIED UNCHANGED" &&
            validateClassifiedEdit(
                detail, draft("  Sofa ", " A comfy sofa.  "),
            ) == "CLASSIFIED UNCHANGED"
    }
    check("blank description clears, it never refuses as blank") {
        validateClassifiedEdit(detail, draft("Sofa", "")) == null &&
            validateClassifiedEdit(detail, draft("Sofa", "   ")) == null &&
            classifiedDescriptionApplied("   ") == ""
    }
    check("name-only and description-only changes may send") {
        validateClassifiedEdit(
            detail, draft("Armchair", "A comfy sofa."),
        ) == null &&
            validateClassifiedEdit(
                detail, draft("Sofa", "Very comfy."),
            ) == null
    }
    check("applied forms trim and cap at 254 name, 1024 description") {
        CLASSIFIED_NAME_MAX_LENGTH == 254 &&
            CLASSIFIED_DESCRIPTION_MAX_LENGTH == 1024 &&
            classifiedNameApplied("  Sofa  ") == "Sofa" &&
            classifiedNameApplied("x".repeat(300)).length == 254 &&
            classifiedDescriptionApplied("  hi  ") == "hi" &&
            classifiedDescriptionApplied("y".repeat(2000)).length == 1024
    }
    check("differing only past a cap reads unchanged") {
        val long = detail.copy(
            name = "n".repeat(254), description = "d".repeat(1024),
        )
        validateClassifiedEdit(
            long,
            ClassifiedEditDraft(
                long.classifiedId,
                "n".repeat(254) + "x",
                "d".repeat(1024) + "y",
            ),
        ) == "CLASSIFIED UNCHANGED"
    }
    check("draft over a replaced or closed detail is stale, same is not") {
        val standing = draft("Armchair", "Very comfy.")
        !classifiedEditDraftStale(standing, detail) &&
            classifiedEditDraftStale(standing, other) &&
            classifiedEditDraftStale(standing, null)
    }
    check("band quarters in order, no overlap, gaps, footer unmoved") {
        val l = ClassifiedDetailPanelLayout
        val band = ClassifiedSearchPanelLayout.filterButton
        val quarters = listOf(
            l.teleportButton, l.snapshotButton,
            l.editButton, l.deleteButton,
        )
        quarters.all { it.y == band.y && it.h == band.h } &&
            quarters.all { it.w == quarters[0].w } &&
            l.teleportButton.x == band.x &&
            l.teleportButton.x + l.teleportButton.w <
            l.snapshotButton.x &&
            l.snapshotButton.x + l.snapshotButton.w <
            l.editButton.x &&
            l.editButton.x + l.editButton.w < l.deleteButton.x &&
            kotlin.math.abs(
                (l.deleteButton.x + l.deleteButton.w) -
                    (band.x + band.w),
            ) < 0.001f &&
            l.backButton == ClassifiedSearchPanelLayout.backButton &&
            l.prevButton == ClassifiedSearchPanelLayout.prevButton &&
            l.nextButton == ClassifiedSearchPanelLayout.nextButton
    }
    check("standing, available and unavailable edit render apart, label fits") {
        val available = renderClassifiedDetailPanelPixels(
            ClassifiedDetailPanelState(
                lines = listOf("NAME: Sofa"), editAvailable = true,
            ), 1024, 512,
        )
        val standing = renderClassifiedDetailPanelPixels(
            ClassifiedDetailPanelState(
                lines = listOf("NAME: Sofa"), editAvailable = true,
                editDraftStanding = true,
            ), 1024, 512,
        )
        val unavailable = renderClassifiedDetailPanelPixels(
            ClassifiedDetailPanelState(lines = listOf("NAME: Sofa")),
            1024, 512,
        )
        // EDIT at value type (scale 3, 18 px a
        // char) inside the quarter's 208 px.
        val quarterPx =
            (ClassifiedDetailPanelLayout.editButton.w * 1024).toInt()
        !available.contentEquals(standing) &&
            !available.contentEquals(unavailable) &&
            "EDIT".length * 18 <= quarterPx &&
            "SNAPSHOT".length * 18 <= quarterPx
    }
    check("edit fields are zero-rect NAME/DESC outside the form, lines honest") {
        LoginFormLayout.rect(LoginFormField.CLASSIFIED_NAME) ==
            PanelRect(0f, 0f, 0f, 0f) &&
            LoginFormLayout.rect(LoginFormField.CLASSIFIED_DESCRIPTION) ==
            PanelRect(0f, 0f, 0f, 0f) &&
            LoginFormField.CLASSIFIED_NAME !in
            LoginFormLayout.formFields &&
            LoginFormField.CLASSIFIED_DESCRIPTION !in
            LoginFormLayout.formFields &&
            LoginFormLayout.label(LoginFormField.CLASSIFIED_NAME) ==
            "NAME" &&
            LoginFormLayout.label(
                LoginFormField.CLASSIFIED_DESCRIPTION,
            ) == "DESC" &&
            CLASSIFIED_EDIT_TYPE_NAME_LINE == "TYPE THE NEW NAME" &&
            CLASSIFIED_EDIT_TYPE_DESCRIPTION_LINE ==
            "TYPE THE DESCRIPTION" &&
            CLASSIFIED_EDIT_SEND_LINE == "TAP EDIT TO SEND" &&
            CLASSIFIED_EDIT_SENT_LINE == "EDIT SENT - GRID DECIDES" &&
            !CLASSIFIED_EDIT_SENT_LINE.contains("EDITED")
    }
}
