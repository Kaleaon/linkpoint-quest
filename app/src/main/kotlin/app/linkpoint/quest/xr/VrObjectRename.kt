package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 367 — rename our own object
 * from VR (docs/M6-OBJECT-RENAME.md).
 *
 * Pure Kotlin, no Android imports: the vendored
 * trunk `Messages.objectName` (ObjectName, Low
 * 107) sat with no caller in this shell; the
 * inspector showed the NAME row read-only, so
 * the wearer could duplicate, take, delete and
 * return an own object but not rename it, the
 * flat viewer's build floater name field. No
 * new wire, no trunk change, no SEAM entry.
 *
 * Own objects only: RENAME shows exactly while
 * the wearer owns the object — the take's rule,
 * shared with DUPLICATE — in the title row
 * between CONTENTS and the centred title, the
 * one free title-row span, so no band rect
 * moves. The first tap arms it and opens the
 * VR keyboard prefilled with the standing
 * name; DONE returns with the draft standing
 * and the status naming the rename to apply;
 * the second tap re-checks ownership and the
 * draft against the standing record and sends
 * send-first. The status reads RENAME SENT,
 * never RENAMED — modify permission is the
 * grid's to arbitrate, no local echo rewrites
 * the NAME row, and REFRESH re-asks the truth.
 * A blank draft refuses by name (an object
 * name is not a notes field: blank does not
 * clear), and an unchanged draft refuses
 * rather than sending a no-op.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until
 * a real Quest runs it.
 */

/** The builder's cap: ObjectName carries the name as a Variable 1 string the builder trims to 63. */
const val OBJECT_NAME_MAX_LENGTH: Int = 63

/**
 * True exactly while [entry] carries an object
 * the wearer owns — the take's rule, shared. A
 * null entry never shows RENAME, and neither
 * does another's object: renaming what is not
 * ours is not a button that refuses — it is a
 * button that is not there.
 */
fun renameVisible(entry: ObjectInspectEntry?, selfId: UUID?): Boolean =
    entry != null && selfId != null && entry.ownerId == selfId

/**
 * Why renaming must refuse before the keyboard
 * opens or the send rides, or null when it may
 * proceed, in field order: no record stands
 * yet, our own id is unknown, or the object is
 * not ours. Checked at arm time and again at
 * confirm, so an ownership change under a
 * standing draft refuses instead of sending.
 */
fun renameRefusal(entry: ObjectInspectEntry?, selfId: UUID?): String? = when {
    entry == null -> "NO OBJECT YET"
    selfId == null -> "OWN ID UNKNOWN"
    entry.ownerId != selfId -> "NOT YOUR OBJECT"
    else -> null
}

/**
 * The name a draft would send: trimmed, capped
 * at the builder's 63 — the name the wearer
 * sees named on the apply line is the name the
 * grid gets.
 */
fun objectRenameApplied(draft: String): String =
    draft.trim().take(OBJECT_NAME_MAX_LENGTH)

/**
 * Why the standing [draft] must not send over
 * [current], or null when it may, in field
 * order: blank after trimming refuses (blank
 * does not clear an object name), then a draft
 * that trims to the standing name refuses as
 * unchanged rather than sending a no-op. The
 * cap is applied before the comparison, so a
 * draft differing only past character 63 reads
 * unchanged — the wire would carry no change.
 */
fun validateObjectRename(current: String, draft: String): String? {
    val applied = objectRenameApplied(draft)
    return when {
        applied.isEmpty() -> "NAME BLANK"
        applied == current.trim().take(OBJECT_NAME_MAX_LENGTH) ->
            "NAME UNCHANGED"
        else -> null
    }
}

/** The first tap's status: the keyboard is open on the standing name. */
const val RENAME_TYPE_LINE: String = "TYPE THE NEW NAME"

/**
 * DONE's status: the rename the second RENAME
 * tap will send, named whole — the applied
 * (trimmed, capped) name, never the raw draft.
 */
fun renameApplyLine(draft: String): String =
    "TAP RENAME - ${objectRenameApplied(draft)}"

/** The sent status: sent, never renamed — the grid decides. */
const val RENAME_SENT_LINE: String =
    "RENAME SENT - GRID DECIDES"
