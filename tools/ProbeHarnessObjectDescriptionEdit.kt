package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.DESCRIPTION_SENT_LINE
import app.linkpoint.quest.xr.DESCRIPTION_TYPE_LINE
import app.linkpoint.quest.xr.OBJECT_DESCRIPTION_MAX_LENGTH
import app.linkpoint.quest.xr.ObjectInspectEntry
import app.linkpoint.quest.xr.ObjectInspectPanelHit
import app.linkpoint.quest.xr.ObjectInspectPanelLayout
import app.linkpoint.quest.xr.ObjectInspectPanelState
import app.linkpoint.quest.xr.descriptionApplyLine
import app.linkpoint.quest.xr.descriptionEditRefusal
import app.linkpoint.quest.xr.descriptionEditVisible
import app.linkpoint.quest.xr.objectDescriptionApplied
import app.linkpoint.quest.xr.renderObjectInspectPanelPixels
import app.linkpoint.quest.xr.validateObjectDescription
import java.util.UUID

/**
 * ProbeHarness section 422 (M6 step 368) lives in
 * its own file, like sections 332-421:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: Messages.objectDescription
 * (ObjectDescription, Low 108) sat vendored with
 * no caller in this shell; the inspector's
 * DESCRIPTION rows were read-only, so the wearer
 * could rename an own object (step 367) but not
 * describe it. Now EDIT rides the DESCRIPTION
 * label band right of NEXT for an object the
 * wearer owns, the keyboard opens prefilled,
 * DONE names the edit to apply (blank names the
 * clear), the second tap sends, DESCRIPTION SENT
 * never a claim it stands.
 */
internal fun objectDescriptionEditChecks() {
    val selfId = UUID.randomUUID()
    val otherId = UUID.randomUUID()
    val objectId = UUID.randomUUID()
    val own = ObjectInspectEntry(objectId, selfId, UUID(0, 0), "Crate", "A wooden crate")
    val theirs = ObjectInspectEntry(objectId, otherId, UUID(0, 0), "Crate", "A wooden crate")

    // --- 422. M6, object description edit, step
    // 368 (docs/M6-OBJECT-DESCRIPTION-EDIT.md).
    check("own object shows edit, another's never does") {
        descriptionEditVisible(own, selfId) &&
            !descriptionEditVisible(theirs, selfId) &&
            !descriptionEditVisible(null, selfId) &&
            !descriptionEditVisible(own, null)
    }
    check("own object may edit, no refusal") {
        descriptionEditRefusal(own, selfId) == null
    }
    check("no record refuses, keyboard never opens") {
        descriptionEditRefusal(null, selfId) == "NO OBJECT YET"
    }
    check("unknown own id refuses") {
        descriptionEditRefusal(own, null) == "OWN ID UNKNOWN"
    }
    check("another's object refuses by name") {
        descriptionEditRefusal(theirs, selfId) == "NOT YOUR OBJECT"
    }
    check("refusal order is record, own id, ownership") {
        descriptionEditRefusal(null, null) == "NO OBJECT YET" &&
            descriptionEditRefusal(theirs, null) == "OWN ID UNKNOWN"
    }
    check("applied description trims and caps at the builder's 127") {
        OBJECT_DESCRIPTION_MAX_LENGTH == 127 &&
            objectDescriptionApplied("  Fragile  ") == "Fragile" &&
            objectDescriptionApplied("x".repeat(200)).length == 127 &&
            objectDescriptionApplied("   ") == ""
    }
    check("blank draft clears a standing description") {
        validateObjectDescription("A wooden crate", "") == null &&
            validateObjectDescription("A wooden crate", "   ") == null &&
            descriptionApplyLine("") == "TAP EDIT - (CLEAR)"
    }
    check("unchanged draft refuses, trim cap and blank-over-blank included") {
        validateObjectDescription("A wooden crate", "A wooden crate") ==
            "DESCRIPTION UNCHANGED" &&
            validateObjectDescription("A wooden crate", " A wooden crate ") ==
            "DESCRIPTION UNCHANGED" &&
            validateObjectDescription("", "") == "DESCRIPTION UNCHANGED" &&
            validateObjectDescription(
                "x".repeat(127),
                "x".repeat(127) + "tail",
            ) == "DESCRIPTION UNCHANGED"
    }
    check("a real new description validates, lines name it whole") {
        validateObjectDescription("A wooden crate", "Fragile") == null &&
            DESCRIPTION_TYPE_LINE == "TYPE THE NEW DESCRIPTION" &&
            descriptionApplyLine(" Fragile ") == "TAP EDIT - Fragile" &&
            descriptionApplyLine("x".repeat(200)).length ==
            "TAP EDIT - ".length + 127
    }
    check("sent line never claims the description stands") {
        DESCRIPTION_SENT_LINE == "DESCRIPTION SENT - GRID DECIDES"
    }
    check("slot hits edit only while own, else inert, clear of next and the rows") {
        val r = ObjectInspectPanelLayout.descriptionEditButton
        val u = r.x + r.w / 2
        val v = r.y + r.h / 2
        val next = ObjectInspectPanelLayout.descriptionNextButton
        val label = ObjectInspectPanelLayout.descriptionLabelRow
        val area = ObjectInspectPanelLayout.descriptionArea
        ObjectInspectPanelLayout.hitAt(
            u, v, descriptionFilterVisible = true,
            descriptionEditVisible = true,
        ) == ObjectInspectPanelHit.EditDescription &&
            ObjectInspectPanelLayout.hitAt(
                u, v, descriptionFilterVisible = true,
                descriptionEditVisible = false,
            ) == null &&
            ObjectInspectPanelLayout.hitAt(u, v) == null &&
            (r.x * 1024).toInt() > ((next.x + next.w) * 1024).toInt() &&
            ((r.x + r.w) * 1024).toInt() <= 976 &&
            r.y == label.y && r.h == label.h &&
            ((r.y + r.h) * 512).toInt() <= (area.y * 512).toInt() &&
            "EDIT".length * 18 <= (r.w * 1024).toInt()
    }
    check("edit renders apart, draft standing lit") {
        val plain = renderObjectInspectPanelPixels(
            ObjectInspectPanelState(entry = own), 1024, 512,
        )
        val shown = renderObjectInspectPanelPixels(
            ObjectInspectPanelState(entry = own, descriptionEditVisible = true),
            1024, 512,
        )
        val armed = renderObjectInspectPanelPixels(
            ObjectInspectPanelState(
                entry = own, descriptionEditVisible = true,
                descriptionEditPending = true,
            ),
            1024, 512,
        )
        !plain.contentEquals(shown) && !shown.contentEquals(armed)
    }
}
