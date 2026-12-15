package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 368 — edit our own object's
 * description from VR
 * (docs/M6-OBJECT-DESCRIPTION-EDIT.md).
 *
 * Pure Kotlin, no Android imports: the vendored
 * trunk `Messages.objectDescription`
 * (ObjectDescription, Low 108) sat with no caller
 * in this shell; the inspector showed the
 * DESCRIPTION rows read-only (paged and filtered
 * since step 250), so the wearer could rename an
 * own object (step 367) but not describe it, the
 * flat viewer's build floater description field.
 * No new wire, no trunk change, no SEAM entry.
 *
 * Own objects only: EDIT shows exactly while the
 * wearer owns the object — the take's rule,
 * shared with RENAME — on the DESCRIPTION label
 * band right of NEXT, the band's one free span,
 * so no rect moves. The first tap arms it and
 * opens the VR keyboard prefilled with the
 * standing description; DONE returns with the
 * draft standing and the status naming the edit
 * to apply; the second tap re-checks ownership
 * and the draft against the standing record and
 * sends send-first. The status reads DESCRIPTION
 * SENT, never a claim the description stands —
 * modify permission is the grid's to arbitrate,
 * no local echo rewrites the DESCRIPTION rows,
 * and REFRESH re-asks the truth.
 *
 * Blank is a real description state here, unlike
 * the name: the panel already draws a blank
 * description as "DESCRIPTION: -" with no lines
 * under it, so a blank draft clears — it refuses
 * only as unchanged when the standing
 * description is already blank. An unchanged
 * draft refuses rather than sending a no-op.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until
 * a real Quest runs it.
 */

/** The builder's cap: ObjectDescription carries the text as a Variable 1 string the builder trims to 127. */
const val OBJECT_DESCRIPTION_MAX_LENGTH: Int = 127

/**
 * True exactly while [entry] carries an object
 * the wearer owns — the take's rule, shared. A
 * null entry never shows EDIT, and neither does
 * another's object: describing what is not ours
 * is not a button that refuses — it is a button
 * that is not there.
 */
fun descriptionEditVisible(entry: ObjectInspectEntry?, selfId: UUID?): Boolean =
    entry != null && selfId != null && entry.ownerId == selfId

/**
 * Why editing must refuse before the keyboard
 * opens or the send rides, or null when it may
 * proceed, in field order: no record stands
 * yet, our own id is unknown, or the object is
 * not ours. Checked at arm time and again at
 * confirm, so an ownership change under a
 * standing draft refuses instead of sending.
 */
fun descriptionEditRefusal(entry: ObjectInspectEntry?, selfId: UUID?): String? = when {
    entry == null -> "NO OBJECT YET"
    selfId == null -> "OWN ID UNKNOWN"
    entry.ownerId != selfId -> "NOT YOUR OBJECT"
    else -> null
}

/**
 * The description a draft would send: trimmed,
 * capped at the builder's 127 — the text the
 * wearer sees named on the apply line is the
 * text the grid gets. A blank draft applies as
 * the empty string: clearing.
 */
fun objectDescriptionApplied(draft: String): String =
    draft.trim().take(OBJECT_DESCRIPTION_MAX_LENGTH)

/**
 * Why the standing [draft] must not send over
 * [current], or null when it may. Blank clears
 * (a blank description is a state the panel
 * already draws), so the only refusal is a
 * draft that trims to the standing description
 * — unchanged rather than a no-op send, blank
 * over blank included. The cap is applied
 * before the comparison, so a draft differing
 * only past character 127 reads unchanged — the
 * wire would carry no change.
 */
fun validateObjectDescription(current: String, draft: String): String? =
    if (objectDescriptionApplied(draft) ==
        current.trim().take(OBJECT_DESCRIPTION_MAX_LENGTH)
    ) {
        "DESCRIPTION UNCHANGED"
    } else {
        null
    }

/** The first tap's status: the keyboard is open on the standing description. */
const val DESCRIPTION_TYPE_LINE: String = "TYPE THE NEW DESCRIPTION"

/**
 * DONE's status: the edit the second EDIT tap
 * will send, named whole — the applied
 * (trimmed, capped) text, never the raw draft;
 * a blank draft names the clear it is.
 */
fun descriptionApplyLine(draft: String): String {
    val applied = objectDescriptionApplied(draft)
    return if (applied.isEmpty()) {
        "TAP EDIT - (CLEAR)"
    } else {
        "TAP EDIT - $applied"
    }
}

/** The sent status: sent, never claimed standing — the grid decides. */
const val DESCRIPTION_SENT_LINE: String =
    "DESCRIPTION SENT - GRID DECIDES"
