package app.linkpoint.quest.xr

import java.util.UUID

/**
 * M6 parity, step 74 — create group roles from VR
 * (docs/M6-GROUP-ROLE-CREATE.md).
 *
 * Pure Kotlin, no Android imports: the create validation
 * and the powers picker for the role-creation composer,
 * over the vendored trunk's `Messages.groupRoleUpdate`
 * (GroupRoleUpdate, Low 378 — the `GroupRoleUpdate` model
 * + builder, ported in M6 step 73 from the message
 * template + the SL viewer source + Lumiya; neither the
 * android trunk nor linkpoint-base carries a 378 id or a
 * builder, so docs/SEAM.md records the divergence).
 *
 * The wire is the template's layout field-for-field
 * (AgentData + GroupData / GroupID + a u8 count + one
 * RoleData block per update: RoleID + Name + Description +
 * Title as Variable 1 strings + Powers as a u64 +
 * UpdateType as a u8), and the codes are the viewer
 * source's `LLRoleChangeType` (`roles_constants.h`): 0
 * none, 1 data, 2 powers, 3 all, 4 create, 5 delete —
 * proven against Lumiya's `SetRoleProperties` (3 for an
 * existing role, 4 for a new one with a fresh random id)
 * and `DeleteRole` (5, empty strings, zero powers), and
 * the viewer's `sendRoleChanges`. A create sends
 * RC_CREATE (4) carrying a fresh random id, the typed
 * name, empty description and title, and the picked
 * powers mask — the viewer creates with the whole record
 * too, never a name alone.
 *
 * The honesty rules, all harness-checked:
 * - A new role grants nothing until the wearer picks it:
 *   the draft mask starts at zero (the viewer's own
 *   default — a role is born with no powers), and the
 *   picker is the step-71 powers table with every power
 *   toggleable, so the wearer grants exactly what they
 *   mean to. The grid enforces the wearer's own powers
 *   silently (the step-72 rule): a create granting a
 *   power the wearer does not hold is refused by the
 *   grid, never by the shell — the shell does not check
 *   the wearer's powers before sending.
 * - The grid caps a group at ten roles, Everyone
 *   included (the viewer source's cap, the step-73 doc's
 *   named constraint), so the composer refuses a create
 *   past it — and the LIST's CREATE button reads dimmed
 *   there, so the wearer sees the limit before tapping.
 *   The count is the grid's reported total, not the
 *   listed size: a partial list (more than 255 roles, the
 *   reply's cap) still counts whole.
 * - A create draft is validated before it is sent: no
 *   list yet, the limit, a blank name, and a name longer
 *   than the wire's Variable 1 field can carry are all
 *   refused with the reason on the status line — the
 *   field holds 255 bytes including its NUL, so the text
 *   caps at 254 bytes (ROLE_NAME_MAX_LENGTH, the step-73
 *   cap); the VR keyboard types ASCII only, so
 *   characters and bytes are the same here. No shorter
 *   cap is enforced: the template and the viewer name no
 *   shorter limit, so the grid enforces its own.
 * - The grid sends no reply to GroupRoleUpdate, so the
 *   local record follows the send (the step-38 delete
 *   rule): the role joins the store — with the fresh id
 *   the send carried — only when the send returns true,
 *   and a failed send changes nothing. The grid's next
 *   role reply re-states the list wholesale (the step-70
 *   rule), so any drift corrects itself the next time the
 *   list is asked for — the shell invents no re-request
 *   here.
 * - The picker never invents a power: it lists the 47
 *   named powers under their section headers (the
 *   step-71 table, verbatim) and nothing else — no
 *   unknown-bits line, because a new role's mask starts
 *   at zero and only named bits can be picked. A section
 *   header is not a hit: tapping one toggles nothing.
 * - The model only validates and picks. The send lives
 *   on the region connect (`RegionConnect.createGroupRole`),
 *   and the record follows the send.
 * - No role description or title on the composer: the
 *   create carries empty strings for both, and the
 *   rename (step 73) edits the name only — editing a
 *   role's description or title from VR is a named later
 *   chunk, not this step's scope.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * How many roles a group may hold, Everyone included —
 * the viewer source's cap (the step-73 doc's named
 * constraint). A group at the cap cannot create another
 * role until one is deleted.
 */
const val GROUP_MAX_ROLES: Int = 10

/**
 * The refusal for a create that cannot be sent, or null
 * when it can: no role list yet (the count is unknown),
 * the grid's ten-role cap reached, a blank name, and a
 * name longer than the wire's Variable 1 field can carry
 * are all refused with the reason on the status line
 * instead of sending a packet that cannot land. [totalCount]
 * is the grid's reported total — the limit counts the
 * whole group, never the listed slice.
 */
fun validateRoleCreate(hasList: Boolean, totalCount: Int?, name: String): String? =
    validateRoleCreateList(hasList, totalCount) ?: when {
        name.isBlank() -> "NAME CANNOT BE BLANK"
        name.toByteArray(Charsets.UTF_8).size > ROLE_NAME_MAX_LENGTH -> "NAME TOO LONG"
        else -> null
    }

/**
 * The list half of [validateRoleCreate]: the refusal when
 * no create can be opened at all — no role list yet, or
 * the grid's ten-role cap reached — or null when the list
 * allows one. Opening the composer checks this half only:
 * the name is validated when CREATE applies, never when
 * the composer opens, so a standing blank draft never
 * bars the composer itself.
 */
fun validateRoleCreateList(hasList: Boolean, totalCount: Int?): String? = when {
    !hasList -> "ROLE LIST NOT LOADED"
    (totalCount ?: 0) >= GROUP_MAX_ROLES -> "ROLE LIMIT REACHED"
    else -> null
}

/**
 * The create draft's powers: the bitmask the new role
 * will carry, starting at zero — a role is born with no
 * powers until the wearer picks them. An immutable value;
 * [EMPTY] is the fresh-composer state. Only the step-71
 * table's named bits toggle: an unnamed bit is never a
 * pick, so toggling one is a no-op, never a mask the
 * picker cannot show.
 */
data class RoleCreatePowers(val mask: Long = 0L) {
    companion object {
        val EMPTY: RoleCreatePowers = RoleCreatePowers()
    }

    /** True when [bit] stands in the draft mask. */
    fun granted(bit: Long): Boolean = (mask and bit) != 0L

    /** How many named powers the draft grants. */
    val namedCount: Int get() = namedPowerCount(mask)

    /**
     * Toggle one named power in the draft: a granted bit
     * clears, an ungranted one sets. An unnamed bit
     * returns the same value — the picker never offers
     * one, so there is nothing to toggle.
     */
    fun toggle(bit: Long): RoleCreatePowers {
        if (GROUP_POWERS.none { it.bit == bit }) return this
        return copy(mask = mask xor bit)
    }
}

/**
 * The powers picker's lines: all 47 named powers under
 * their section headers — the step-71 table, verbatim, in
 * the same section order and bit order as the read view —
 * so the picker and the read view can never drift. No
 * unknown-bits line: a new role's mask starts at zero and
 * only named bits can be picked, so there is no unknown
 * bit to name. 13 sections + 47 powers = 60 lines, 7
 * pages at nine lines a page ([powerLinesPageCount] pages
 * them, the read view's paging).
 */
fun groupPowerPickLines(): List<GroupPowerLine> {
    val lines = mutableListOf<GroupPowerLine>()
    val sections = GROUP_POWERS.map { it.section }.distinct()
    for (section in sections) {
        lines += GroupPowerLine.Section(section)
        GROUP_POWERS.filter { it.section == section }.forEach {
            lines += GroupPowerLine.Power(it)
        }
    }
    return lines
}

/**
 * The fresh id a create carries: a random UUID, the
 * viewer source's own rule (Lumiya's `SetRoleProperties`
 * sends 4 for a new role "with a fresh random UUID" —
 * the step-73 doc). The zero UUID is never a fresh id:
 * that is the Everyone role, and a create must never
 * claim it — the connect refuses a zero id without
 * sending, so a (practically impossible) collision
 * degrades to a refusal, never to a corrupted Everyone.
 */
fun freshRoleId(): UUID = UUID.randomUUID()
