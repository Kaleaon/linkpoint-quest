package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.DUPLICATE_ARM_LINE
import app.linkpoint.quest.xr.DUPLICATE_OFFSET
import app.linkpoint.quest.xr.DUPLICATE_SENT_LINE
import app.linkpoint.quest.xr.ObjectDuplicateArm
import app.linkpoint.quest.xr.ObjectDuplicateTap
import app.linkpoint.quest.xr.ObjectInspectEntry
import app.linkpoint.quest.xr.ObjectInspectPanelHit
import app.linkpoint.quest.xr.ObjectInspectPanelLayout
import app.linkpoint.quest.xr.ObjectInspectPanelState
import app.linkpoint.quest.xr.duplicateRefusal
import app.linkpoint.quest.xr.duplicateVisible
import app.linkpoint.quest.xr.renderObjectInspectPanelPixels
import app.linkpoint.quest.xr.returnVisible
import java.util.UUID

/**
 * ProbeHarness section 420 (M6 step 366) lives in
 * its own file, like sections 332-419:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: Messages.objectDuplicate
 * (ObjectDuplicate, Low 90) sat vendored with no
 * caller in this shell, the trunk or base — the
 * wearer could take, take-copy, delete and
 * return an inspected object, but not duplicate
 * one in-world. Now DUPLICATE takes RETURN's
 * title-row slot for an object the wearer owns,
 * two taps arm and send the copy one metre east,
 * DUPLICATE SENT never DUPLICATED.
 */
internal fun objectDuplicateChecks() {
    val selfId = UUID.randomUUID()
    val otherId = UUID.randomUUID()
    val objectId = UUID.randomUUID()
    val own = ObjectInspectEntry(objectId, selfId, UUID(0, 0), "Crate", "")
    val theirs = ObjectInspectEntry(objectId, otherId, UUID(0, 0), "Crate", "")

    // --- 420. M6, object duplicate, step 366
    // (docs/M6-OBJECT-DUPLICATE.md).
    check("own object shows duplicate, another's never does") {
        duplicateVisible(own, selfId) &&
            !duplicateVisible(theirs, selfId) &&
            !duplicateVisible(null, selfId) &&
            !duplicateVisible(own, null)
    }
    check("duplicate and return never show together") {
        duplicateVisible(own, selfId) && !returnVisible(own, selfId) &&
            returnVisible(theirs, selfId) && !duplicateVisible(theirs, selfId)
    }
    check("own object may duplicate, no refusal") {
        duplicateRefusal(own, selfId) == null
    }
    check("no record refuses, nothing arms") {
        duplicateRefusal(null, selfId) == "NO OBJECT YET"
    }
    check("unknown own id refuses") {
        duplicateRefusal(own, null) == "OWN ID UNKNOWN"
    }
    check("another's object refuses by name") {
        duplicateRefusal(theirs, selfId) == "NOT YOUR OBJECT"
    }
    check("refusal order is record, own id, ownership") {
        duplicateRefusal(null, null) == "NO OBJECT YET" &&
            duplicateRefusal(theirs, null) == "OWN ID UNKNOWN"
    }
    check("offset is one metre east, named on the arm line") {
        DUPLICATE_OFFSET.x == 1f && DUPLICATE_OFFSET.y == 0f &&
            DUPLICATE_OFFSET.z == 0f &&
            DUPLICATE_ARM_LINE == "TAP AGAIN - COPY 1M EAST"
    }
    check("arm first tap pends, second confirms, other re-targets") {
        val (a1, t1) = ObjectDuplicateArm.EMPTY.tap(objectId)
        val (a2, t2) = a1.tap(objectId)
        val other = UUID.randomUUID()
        val (a3, t3) = a2.tap(other)
        t1 is ObjectDuplicateTap.FirstTap && a1.pendingId == objectId &&
            t2 is ObjectDuplicateTap.Confirm && a2.pendingId == objectId &&
            t3 is ObjectDuplicateTap.FirstTap && a3.pendingId == other &&
            a3.disarm() == ObjectDuplicateArm.EMPTY &&
            a3.clearPending().pendingId == null && a3.clearPending().armed
    }
    check("sent line never claims duplicated") {
        DUPLICATE_SENT_LINE == "DUPLICATE SENT - GRID DECIDES" &&
            !DUPLICATE_SENT_LINE.contains("DUPLICATED")
    }
    check("slot hits duplicate only while own, return slot else inert") {
        val r = ObjectInspectPanelLayout.duplicateButton
        val u = r.x + r.w / 2
        val v = r.y + r.h / 2
        ObjectInspectPanelLayout.hitAt(u, v, duplicateVisible = true) ==
            ObjectInspectPanelHit.Duplicate &&
            ObjectInspectPanelLayout.hitAt(u, v, duplicateVisible = false) == null &&
            ObjectInspectPanelLayout.hitAt(u, v) == null
    }
    check("duplicate renders apart, armed lit, label fits slot clear of title and hide") {
        val plain = renderObjectInspectPanelPixels(
            ObjectInspectPanelState(entry = own), 1024, 512,
        )
        val shown = renderObjectInspectPanelPixels(
            ObjectInspectPanelState(entry = own, duplicateVisible = true),
            1024, 512,
        )
        val armed = renderObjectInspectPanelPixels(
            ObjectInspectPanelState(
                entry = own, duplicateVisible = true,
                duplicatePending = true,
            ),
            1024, 512,
        )
        // DUPLICATE at value type (scale 3, 18 px a
        // char) inside the slot's 175 px; the slot
        // starts right of the centred title's end
        // (x 584) and ends left of HIDE (x 784).
        val r = ObjectInspectPanelLayout.duplicateButton
        val slotPx = (r.w * 1024).toInt()
        !plain.contentEquals(shown) &&
            !shown.contentEquals(armed) &&
            "DUPLICATE".length * 18 <= slotPx &&
            (r.x * 1024).toInt() > 584 &&
            ((r.x + r.w) * 1024).toInt() < 784
    }
}
