package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.OBJECT_NAME_MAX_LENGTH
import app.linkpoint.quest.xr.ObjectInspectEntry
import app.linkpoint.quest.xr.ObjectInspectPanelHit
import app.linkpoint.quest.xr.ObjectInspectPanelLayout
import app.linkpoint.quest.xr.ObjectInspectPanelState
import app.linkpoint.quest.xr.RENAME_SENT_LINE
import app.linkpoint.quest.xr.RENAME_TYPE_LINE
import app.linkpoint.quest.xr.objectRenameApplied
import app.linkpoint.quest.xr.renameApplyLine
import app.linkpoint.quest.xr.renameRefusal
import app.linkpoint.quest.xr.renameVisible
import app.linkpoint.quest.xr.renderObjectInspectPanelPixels
import app.linkpoint.quest.xr.validateObjectRename
import java.util.UUID

/**
 * ProbeHarness section 421 (M6 step 367) lives in
 * its own file, like sections 332-420:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: Messages.objectName (ObjectName, Low
 * 107) sat vendored with no caller in this
 * shell; the inspector's NAME row was read-only,
 * so the wearer could duplicate, take, delete
 * and return an own object but not rename it.
 * Now RENAME rides the title row between
 * CONTENTS and the centred title for an object
 * the wearer owns, the keyboard opens prefilled,
 * DONE names the rename to apply, the second
 * tap sends, RENAME SENT never RENAMED.
 */
internal fun objectRenameChecks() {
    val selfId = UUID.randomUUID()
    val otherId = UUID.randomUUID()
    val objectId = UUID.randomUUID()
    val own = ObjectInspectEntry(objectId, selfId, UUID(0, 0), "Crate", "")
    val theirs = ObjectInspectEntry(objectId, otherId, UUID(0, 0), "Crate", "")

    // --- 421. M6, object rename, step 367
    // (docs/M6-OBJECT-RENAME.md).
    check("own object shows rename, another's never does") {
        renameVisible(own, selfId) &&
            !renameVisible(theirs, selfId) &&
            !renameVisible(null, selfId) &&
            !renameVisible(own, null)
    }
    check("own object may rename, no refusal") {
        renameRefusal(own, selfId) == null
    }
    check("no record refuses, keyboard never opens") {
        renameRefusal(null, selfId) == "NO OBJECT YET"
    }
    check("unknown own id refuses") {
        renameRefusal(own, null) == "OWN ID UNKNOWN"
    }
    check("another's object refuses by name") {
        renameRefusal(theirs, selfId) == "NOT YOUR OBJECT"
    }
    check("refusal order is record, own id, ownership") {
        renameRefusal(null, null) == "NO OBJECT YET" &&
            renameRefusal(theirs, null) == "OWN ID UNKNOWN"
    }
    check("applied name trims and caps at the builder's 63") {
        OBJECT_NAME_MAX_LENGTH == 63 &&
            objectRenameApplied("  Barrel  ") == "Barrel" &&
            objectRenameApplied("x".repeat(80)).length == 63
    }
    check("blank draft refuses, blank never clears a name") {
        validateObjectRename("Crate", "") == "NAME BLANK" &&
            validateObjectRename("Crate", "   ") == "NAME BLANK"
    }
    check("unchanged draft refuses, trim and cap included") {
        validateObjectRename("Crate", "Crate") == "NAME UNCHANGED" &&
            validateObjectRename("Crate", " Crate ") == "NAME UNCHANGED" &&
            validateObjectRename(
                "x".repeat(63),
                "x".repeat(63) + "tail",
            ) == "NAME UNCHANGED"
    }
    check("a real new name validates, lines name it whole") {
        validateObjectRename("Crate", "Barrel") == null &&
            RENAME_TYPE_LINE == "TYPE THE NEW NAME" &&
            renameApplyLine(" Barrel ") == "TAP RENAME - Barrel"
    }
    check("sent line never claims renamed") {
        RENAME_SENT_LINE == "RENAME SENT - GRID DECIDES" &&
            !RENAME_SENT_LINE.contains("RENAMED")
    }
    check("slot hits rename only while own, else inert, clear of contents and title") {
        val r = ObjectInspectPanelLayout.renameButton
        val u = r.x + r.w / 2
        val v = r.y + r.h / 2
        val contents = ObjectInspectPanelLayout.contentsButton
        ObjectInspectPanelLayout.hitAt(u, v, renameVisible = true) ==
            ObjectInspectPanelHit.Rename &&
            ObjectInspectPanelLayout.hitAt(u, v, renameVisible = false) == null &&
            ObjectInspectPanelLayout.hitAt(u, v) == null &&
            (r.x * 1024).toInt() > ((contents.x + contents.w) * 1024).toInt() &&
            ((r.x + r.w) * 1024).toInt() < 440 &&
            "RENAME".length * 18 <= (r.w * 1024).toInt()
    }
    check("rename renders apart, draft standing lit") {
        val plain = renderObjectInspectPanelPixels(
            ObjectInspectPanelState(entry = own), 1024, 512,
        )
        val shown = renderObjectInspectPanelPixels(
            ObjectInspectPanelState(entry = own, renameVisible = true),
            1024, 512,
        )
        val armed = renderObjectInspectPanelPixels(
            ObjectInspectPanelState(
                entry = own, renameVisible = true,
                renamePending = true,
            ),
            1024, 512,
        )
        !plain.contentEquals(shown) && !shown.contentEquals(armed)
    }
}
