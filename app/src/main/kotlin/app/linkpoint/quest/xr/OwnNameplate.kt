package app.linkpoint.quest.xr

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import java.util.UUID

/**
 * M6 parity, step 142 — the wearer's own nameplate showing
 * the active group (docs/M6-OWN-NAMEPLATE.md).
 *
 * Pure Kotlin, no Android imports: the plate above the
 * wearer's own avatar mesh, the step-56 chunk's other half
 * (the flat status line half landed as step 136,
 * docs/M6-ACTIVE-GROUP-STATUS.md). The residents' plates
 * (M5 social, docs/M5-SOCIAL.md) are planned from the
 * snapshot by [presenceFromSnapshot], which excludes our
 * own avatar by agent id — the wearer never gets a plate
 * from that path — so the own plate is planned here, from
 * the driven pose's anchor instead of a snapshot object.
 *
 * The plate is two lines when a tag stands — the display
 * name over the group label — and one line (the name
 * alone) while no tag stands. The group label is the
 * selected title when the grid gave one, else the group
 * name: the SL name-tag rule (a title, when chosen, is
 * what the tag shows; a group with no title shows its
 * name) — unlike the flat status line, which names the
 * group and never the title (the step-136 doc's rule for
 * that surface). A tag whose group is not in the
 * membership labels nothing — a stale tag shows no second
 * line, never a name invented for it — and a tag with no
 * titles list yet falls back to the group name, never "—".
 *
 * Honesty rules, all harness-checked:
 * - The name is the grid's, or the "Resident" fallback:
 *   the plate never prints a UUID fragment or a name the
 *   grid did not give us (the M5 rule, shared).
 * - Both lines stand whole to [NAMEPLATE_WHOLE_TEXT_CHARS]
 *   (M6 step 332, docs/M6-NAMEPLATE-FIT.md): past
 *   [NAMEPLATE_MAX_TEXT_CHARS] the plate stops widening
 *   and shrinks in height instead, so a long name or
 *   title keeps its tail on a plate no wider than
 *   today's 15-character plate.
 * - The plate is by id, never by name: two groups sharing
 *   a display name stay distinct tags (the step-56 rule).
 * - A tag whose group is not in the membership labels
 *   nothing: a stale tag shows no second line, the flat
 *   status line's rule (step 136) — even when a titles
 *   list for that group still stands.
 * - The billboard rule is the residents' ([plateFor]):
 *   the plate's +Z faces the head, yaw only. With the head
 *   directly above the plate that degenerates to facing
 *   +Z (atan2(0, 0) is 0) — the plate reads from the front
 *   only while the wearer faces +Z — a known weak spot,
 *   tune on-device. The plate floats above the wearer's
 *   own head, out of view in first person: the value is
 *   weak, and the step doc says so.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * The own plate's second line: the selected title when
 * the grid gave one, else the group name — or null while
 * no tag stands, or while the tag's group is not in the
 * membership. Never invents a name: a blank selected
 * title falls back to the group name, and a group the
 * wearer never joined labels nothing.
 */
fun ownPlateGroupLabel(
    active: GroupActivate,
    membership: VrMembership,
    titles: VrGroupTitles,
): String? {
    val id = active.activeId ?: return null
    val member = membership.member(id) ?: return null
    val title = titles.selectedTitle(id)
    if (!title.isNullOrBlank()) return title
    return member.displayName()
}

/**
 * The own plate's lines: the name (resolved, or the
 * "Resident" fallback) over the group label, both whole
 * to [NAMEPLATE_WHOLE_TEXT_CHARS] — or the name alone
 * (null second line) while no tag stands. A blank group
 * label is no second line, never an empty row.
 */
fun ownNameplateLines(
    displayName: String?,
    groupLabel: String?,
): Pair<String, String?> {
    val name = (displayName?.ifBlank { null } ?: NAMEPLATE_FALLBACK_TEXT)
        .take(NAMEPLATE_WHOLE_TEXT_CHARS)
    val sub = groupLabel?.ifBlank { null }?.take(NAMEPLATE_WHOLE_TEXT_CHARS)
    return name to sub
}

/**
 * The wearer's own plate: the name (+ group label) above
 * the avatar's anchor — the feet position the driven
 * pose's body draws from — [NAMEPLATE_HEIGHT_ABOVE_M]
 * above it, billboarded to face the head by the
 * residents' rule. The size follows the raster's aspect
 * through [nameplateWorldSize] — full [NAMEPLATE_HEIGHT_M]
 * while the wider line fits 15 characters, shrinking
 * past that (step 332) — so a two-line plate is narrower
 * for its height than a one-line plate of the same text:
 * the raster's pixel size is the single source of truth,
 * the plateFor rule.
 */
fun ownPlateFor(
    ownAgentId: UUID,
    anchor: Vec3,
    headPosition: Vec3,
    displayName: String?,
    groupLabel: String?,
): Nameplate {
    val (text, subText) = ownNameplateLines(displayName, groupLabel)
    val center = Vec3(
        anchor.x,
        anchor.y + NAMEPLATE_HEIGHT_ABOVE_M,
        anchor.z,
    )
    // Yaw-only billboard, the plateFor rule: the plate's
    // +Z points from the plate at the head. With the head
    // directly above the plate that is atan2(0, 0) = 0 —
    // the plate faces +Z, the documented degenerate.
    val yaw = atan2(headPosition.x - center.x, headPosition.z - center.z)
    val rotation = Quat(0f, sin(yaw / 2), 0f, cos(yaw / 2))
    val (widthM, heightM) = nameplateWorldSize(text, subText)
    return Nameplate(
        ownAgentId, text, center, rotation, widthM, heightM,
        !displayName.isNullOrBlank(), subText,
    )
}
