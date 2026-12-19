package app.linkpoint.quest.xr

import app.linkpoint.core.model.AvatarClassifiedDetail
import java.util.UUID

/**
 * M6 parity, step 372 — edit our own classified
 * (name + description) from VR
 * (docs/M6-CLASSIFIED-EDIT.md).
 *
 * Pure Kotlin, no Android imports: the vendored
 * trunk `Messages.classifiedInfoUpdate`
 * (ClassifiedInfoUpdate) sat with no caller — the
 * detail view (steps 359-364) could read,
 * teleport to, picture and delete our own
 * classified, but not edit it, the flat viewer's
 * classified editor. No new wire, no trunk
 * change, no SEAM entry.
 *
 * Only our own listing rides here, the delete's
 * ownership proof shared whole: the record's
 * creator id must be the wearer's own agent id,
 * proven from the standing detail — another
 * resident's classified refuses by name and sends
 * nothing. The update echoes the whole standing
 * record back unchanged apart from name and
 * description — category, parcel, estate,
 * snapshot, position, flags and the price for
 * listing exactly as the grid sent them, the
 * price echoed as-is, never a new price — so an
 * edit can never quietly re-price or move the
 * listing. The keyboard walks name then
 * description, DONE on the description leaves
 * the draft standing lit on EDIT, and the EDIT
 * tap sends send-first; the status reads EDIT
 * SENT, never EDITED — the grid arbitrates, and
 * the record stands until a fresh answer says
 * otherwise. A blank name refuses (blank does
 * not clear a classified's name); a blank
 * description clears, and both unchanged refuse
 * rather than sending a no-op.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** The builder's cap: ClassifiedInfoUpdate carries the name as a Variable 1 string the builder trims to 254. */
const val CLASSIFIED_NAME_MAX_LENGTH: Int = 254

/**
 * The description draft's cap: the builder trims
 * the Variable 2 description to 4096, but 4096
 * characters is not a VR-keyboard draft — the
 * draft caps at 1024 as it is typed, stated
 * honestly: a standing description longer than
 * that echoes back truncated to 1024 on an edit
 * send, which the unchanged check reads as a
 * change, never a silent no-op.
 */
const val CLASSIFIED_DESCRIPTION_MAX_LENGTH: Int = 1024

/**
 * One standing edit draft: the classified it was
 * typed over, and the name + description drafts
 * as typed (the applied forms trim and cap).
 */
data class ClassifiedEditDraft(
    val classifiedId: UUID,
    val name: String,
    val description: String,
) {
    // Both fields are the wearer's unsent draft:
    // neither rides a toString (M6 step 508).
    override fun toString(): String =
        "ClassifiedEditDraft(" +
            "classifiedId=$classifiedId, " +
            "name=<redacted>, description=<redacted>)"
}

/**
 * Why editing must refuse, or null when it may
 * proceed, in field order: no record answered
 * yet, the wearer's own id unknown (ownership
 * cannot be proven), or the record is another
 * resident's listing. The delete's proof shared
 * whole — same record, same creator rule — under
 * the edit's own name. Checked when the keyboard
 * opens and again at the send tap, so an
 * ownership change under a standing draft
 * refuses instead of sending.
 */
fun classifiedEditRefusal(
    detail: AvatarClassifiedDetail?,
    ownAgentId: UUID?,
): String? = classifiedDeleteRefusal(detail, ownAgentId)

/**
 * The name a draft would send: trimmed, capped
 * at the builder's 254 — the name the wearer
 * sees standing is the name the grid gets.
 */
fun classifiedNameApplied(draft: String): String =
    draft.trim().take(CLASSIFIED_NAME_MAX_LENGTH)

/**
 * The description a draft would send: trimmed,
 * capped at the draft's 1024 — a blank draft
 * applies blank, which clears the description.
 */
fun classifiedDescriptionApplied(draft: String): String =
    draft.trim().take(CLASSIFIED_DESCRIPTION_MAX_LENGTH)

/**
 * Why the standing [draft] must not send over
 * [detail], or null when it may, in field order:
 * a name blank after trimming refuses (blank
 * does not clear a classified's name), then a
 * draft whose applied name and description both
 * match the standing record refuses as unchanged
 * rather than sending a no-op. The caps apply
 * before the comparison, so a draft differing
 * only past a cap reads unchanged — the wire
 * would carry no change. A blank description is
 * never refused as blank: it clears.
 */
fun validateClassifiedEdit(
    detail: AvatarClassifiedDetail,
    draft: ClassifiedEditDraft,
): String? {
    val name = classifiedNameApplied(draft.name)
    val description = classifiedDescriptionApplied(draft.description)
    return when {
        name.isEmpty() -> "NAME BLANK"
        name == detail.name.trim().take(CLASSIFIED_NAME_MAX_LENGTH) &&
            description ==
            detail.description.trim()
                .take(CLASSIFIED_DESCRIPTION_MAX_LENGTH) ->
            "CLASSIFIED UNCHANGED"
        else -> null
    }
}

/**
 * True when [draft] no longer names the standing
 * detail — the detail closed or was replaced
 * after typing, so sending would edit a listing
 * the wearer never typed over.
 */
fun classifiedEditDraftStale(
    draft: ClassifiedEditDraft,
    detail: AvatarClassifiedDetail?,
): Boolean = detail == null || draft.classifiedId != detail.classifiedId

/** The first EDIT tap's status: the keyboard is open on the standing name. */
const val CLASSIFIED_EDIT_TYPE_NAME_LINE: String =
    "TYPE THE NEW NAME"

/** DONE on the name chains to the description keyboard; the status names it. */
const val CLASSIFIED_EDIT_TYPE_DESCRIPTION_LINE: String =
    "TYPE THE DESCRIPTION"

/** DONE on the description: the draft stands lit on EDIT, this tap sends. */
const val CLASSIFIED_EDIT_SEND_LINE: String =
    "TAP EDIT TO SEND"

/** The sent status: sent, never edited — the grid decides. */
const val CLASSIFIED_EDIT_SENT_LINE: String =
    "EDIT SENT - GRID DECIDES"
