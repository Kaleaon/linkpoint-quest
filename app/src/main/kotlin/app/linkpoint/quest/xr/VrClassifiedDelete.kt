package app.linkpoint.quest.xr

import app.linkpoint.core.model.AvatarClassifiedDetail
import java.util.UUID

/**
 * M6 parity, step 364 — delete our own classified
 * from VR (docs/M6-CLASSIFIEDS-SEARCH.md).
 *
 * Pure Kotlin, no Android imports: the vendored
 * trunk `Messages.classifiedDelete`
 * (ClassifiedDelete, Low 46) sat with no caller —
 * the detail view (steps 359-361) could read,
 * teleport to and picture a classified, but the
 * wearer could not take their own listing down,
 * the flat viewer's classified delete. No new
 * wire, no trunk change, no SEAM entry.
 *
 * Only our own listing rides here: the record's
 * creator id must be the wearer's own agent id,
 * proven from the standing detail — another
 * resident's classified refuses by name and sends
 * nothing, never a delete the grid must bounce.
 * Two taps, the removal discipline: the first
 * arms (the arm carries the classified id it was
 * armed for), the second sends send-first; the
 * status reads DELETE SENT, never DELETED — the
 * grid arbitrates, and the record and its search
 * row stand until a fresh answer says otherwise.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a
 * real Quest runs it.
 */

/** One armed delete: the classified it was armed for. */
data class ClassifiedDeleteArm(
    val classifiedId: UUID,
)

/**
 * Why deleting must refuse, or null when it may
 * arm, in field order: no record answered yet,
 * the wearer's own id unknown (ownership cannot
 * be proven), or the record is another
 * resident's listing.
 */
fun classifiedDeleteRefusal(
    detail: AvatarClassifiedDetail?,
    ownAgentId: UUID?,
): String? = when {
    detail == null -> "NO DETAIL YET"
    ownAgentId == null -> "OWN ID UNKNOWN"
    detail.creatorId != ownAgentId -> "NOT YOUR CLASSIFIED"
    else -> null
}

/** The arm for the standing detail, or null when [classifiedDeleteRefusal] refuses. */
fun classifiedDeleteArm(
    detail: AvatarClassifiedDetail?,
    ownAgentId: UUID?,
): ClassifiedDeleteArm? =
    if (classifiedDeleteRefusal(detail, ownAgentId) != null) {
        null
    } else {
        ClassifiedDeleteArm(detail!!.classifiedId)
    }

/**
 * True when [arm] no longer names the standing
 * detail — the detail closed or was replaced
 * after arming, so confirming would delete a
 * listing the wearer never armed on.
 */
fun classifiedDeleteArmStale(
    arm: ClassifiedDeleteArm,
    detail: AvatarClassifiedDetail?,
): Boolean = detail == null || arm.classifiedId != detail.classifiedId

/** The first tap's status: what the second tap will do, named whole. */
const val CLASSIFIED_DELETE_ARM_LINE: String =
    "TAP AGAIN TO DELETE CLASSIFIED"

/** The sent status: sent, never deleted — the grid decides. */
const val CLASSIFIED_DELETE_SENT_LINE: String =
    "DELETE SENT - GRID DECIDES"
