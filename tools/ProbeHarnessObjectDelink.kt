package app.linkpoint.quest.tools

import app.linkpoint.core.scene.SimObject
import app.linkpoint.quest.xr.DELINK_MAX_PRIMS
import app.linkpoint.quest.xr.DELINK_SENT_LINE
import app.linkpoint.quest.xr.ObjectDelinkArm
import app.linkpoint.quest.xr.ObjectDelinkTap
import app.linkpoint.quest.xr.ObjectInspectEntry
import app.linkpoint.quest.xr.ObjectInspectPanelHit
import app.linkpoint.quest.xr.ObjectInspectPanelLayout
import app.linkpoint.quest.xr.ObjectInspectPanelState
import app.linkpoint.quest.xr.delinkArmLine
import app.linkpoint.quest.xr.delinkLocalIds
import app.linkpoint.quest.xr.delinkRefusal
import app.linkpoint.quest.xr.delinkVisible
import app.linkpoint.quest.xr.renderObjectInspectPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 424 (M6 step 370) lives
 * in its own file, like sections 332-423.
 * UNVERIFIED-ON-DEVICE.
 *
 * The gap: Messages.objectDelink (ObjectDelink,
 * Low 116) sat vendored with no caller while
 * the inspector could duplicate, rename and
 * re-describe an owned object but not unlink
 * it. Now DELINK rides the NAME row's right
 * span for an owned linked root, two taps arm
 * and send every member's local id, DELINK
 * SENT never DELINKED.
 */
internal fun objectDelinkChecks() {
    val selfId = UUID.randomUUID()
    val otherId = UUID.randomUUID()
    val objectId = UUID.randomUUID()
    val own = ObjectInspectEntry(objectId, selfId, UUID(0, 0), "House", "")
    val theirs = ObjectInspectEntry(objectId, otherId, UUID(0, 0), "House", "")
    val root = SimObject(localId = 10, fullId = objectId)
    val child = SimObject(localId = 11, fullId = UUID.randomUUID(), parentId = 10)
    val grandchild = SimObject(localId = 12, fullId = UUID.randomUUID(), parentId = 11)
    val stranger = SimObject(localId = 99, fullId = UUID.randomUUID())
    val objects = listOf(grandchild, stranger, child, root)

    // --- 424. M6, object delink, step 370
    // (docs/M6-OBJECT-DELINK.md).
    check("linkset ids are root first, every descendant, strangers out") {
        delinkLocalIds(objects, objectId) == listOf(10L, 11L, 12L)
    }
    check("child prim and missing object yield no linkset") {
        delinkLocalIds(objects, child.fullId!!).isEmpty() &&
            delinkLocalIds(objects, UUID.randomUUID()).isEmpty() &&
            delinkLocalIds(emptyList(), objectId).isEmpty()
    }
    check("own linked object shows delink, unlinked and another's never do") {
        delinkVisible(own, selfId, 3) &&
            !delinkVisible(own, selfId, 1) &&
            !delinkVisible(own, selfId, 0) &&
            !delinkVisible(theirs, selfId, 3) &&
            !delinkVisible(null, selfId, 3) &&
            !delinkVisible(own, null, 3) &&
            !delinkVisible(own, selfId, DELINK_MAX_PRIMS + 1) &&
            delinkVisible(own, selfId, DELINK_MAX_PRIMS)
    }
    check("own linked object may delink, no refusal") {
        delinkRefusal(own, selfId, 3) == null
    }
    check("refusals name record, own id, ownership in order") {
        delinkRefusal(null, null, null) == "NO OBJECT YET" &&
            delinkRefusal(theirs, null, null) == "OWN ID UNKNOWN" &&
            delinkRefusal(theirs, selfId, null) == "NOT YOUR OBJECT"
    }
    check("gone, unlinked and too many refuse by name") {
        delinkRefusal(own, selfId, null) == "OBJECT GONE" &&
            delinkRefusal(own, selfId, 1) == "NOT LINKED" &&
            delinkRefusal(own, selfId, DELINK_MAX_PRIMS + 1) == "TOO MANY PRIMS"
    }
    check("arm line names the prim count") {
        delinkArmLine(3) == "TAP AGAIN - UNLINK 3 PRIMS"
    }
    check("arm first tap pends, second confirms, other re-targets") {
        val (a1, t1) = ObjectDelinkArm.EMPTY.tap(objectId)
        val (a2, t2) = a1.tap(objectId)
        val other = UUID.randomUUID()
        val (a3, t3) = a2.tap(other)
        t1 is ObjectDelinkTap.FirstTap && a1.pendingId == objectId &&
            t2 is ObjectDelinkTap.Confirm && a2.pendingId == objectId &&
            t3 is ObjectDelinkTap.FirstTap && a3.pendingId == other &&
            a3.disarm() == ObjectDelinkArm.EMPTY &&
            a3.clearPending().pendingId == null && a3.clearPending().armed
    }
    check("sent line never claims delinked") {
        DELINK_SENT_LINE == "DELINK SENT - GRID DECIDES" &&
            !DELINK_SENT_LINE.contains("DELINKED")
    }
    check("slot hits delink only while visible, else inert") {
        val r = ObjectInspectPanelLayout.delinkButton
        val u = r.x + r.w / 2
        val v = r.y + r.h / 2
        ObjectInspectPanelLayout.hitAt(u, v, delinkVisible = true) ==
            ObjectInspectPanelHit.Delink &&
            ObjectInspectPanelLayout.hitAt(u, v, delinkVisible = false) == null &&
            ObjectInspectPanelLayout.hitAt(u, v) == null
    }
    check("delink slot is the name row right span, label fits, clear of edit row") {
        val r = ObjectInspectPanelLayout.delinkButton
        val edit = ObjectInspectPanelLayout.descriptionEditButton
        (r.x * 1024).toInt() == 835 &&
            ((r.x + r.w) * 1024).toInt() == 975 &&
            (r.y * 512).toInt() == 52 &&
            ((r.y + r.h) * 512).toInt() == 80 &&
            "DELINK".length * 18 <= (r.w * 1024).toInt() &&
            ((r.y + r.h) * 512).toInt() <= (edit.y * 512).toInt()
    }
    check("delink renders apart, armed lit, long name fits left of it") {
        val longOwn = ObjectInspectEntry(
            objectId, selfId, UUID(0, 0), "H".repeat(120), "",
        )
        val plain = renderObjectInspectPanelPixels(
            ObjectInspectPanelState(entry = longOwn), 1024, 512,
        )
        val shown = renderObjectInspectPanelPixels(
            ObjectInspectPanelState(entry = longOwn, delinkVisible = true),
            1024, 512,
        )
        val armed = renderObjectInspectPanelPixels(
            ObjectInspectPanelState(
                entry = longOwn, delinkVisible = true, delinkPending = true,
            ),
            1024, 512,
        )
        !plain.contentEquals(shown) && !shown.contentEquals(armed)
    }
}
