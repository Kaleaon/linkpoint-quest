package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 71 — a role's named powers, read from VR
 * (docs/M6-GROUP-POWERS.md).
 *
 * Pure Kotlin, no Android imports: the powers bitmask a
 * `GroupRoleDataReply` (Low 372) carries per role (step 70
 * rode it on the model but never rendered it — a raw hex
 * is not a permission the wearer can read) becomes the
 * names the viewer itself lists for those powers, grouped
 * under the sections the viewer lists them in.
 *
 * The bit values are Lumiya's `SLGroupInfo` table, taken
 * verbatim from the decompiled tree
 * (`lumiya-repair/decompiled/lumiya-jadx/sources/com/
 * lumiyaviewer/lumiya/slproto/users/SLGroupInfo.java`) —
 * the same heritage the step-70 wire numbers were
 * calibrated against. 47 of the 48 constants are single
 * bits (bits 1..45, 47, 48); two are not powers at all
 * (`GP_NO_POWERS` = 0, `GP_ALL_POWERS` = -1) and one is a
 * composite (`GP_LAND_RETURN` = the three return bits
 * OR'd together), so neither rides the table: the three
 * return bits render on their own, and an all-powers mask
 * renders as all 47 named powers plus the unknown-bits
 * line below. Bits 0 and 46 carry no name in Lumiya's
 * table, and neither does any bit above 48 — a mask with
 * one of those bits set renders an "UNKNOWN POWERS" line
 * naming the bits, never inventing a name for them and
 * never silently dropping them.
 *
 * The labels are the Second Life wiki's ability names
 * (wiki.secondlife.com/wiki/Group — "Group Role
 * Abilities", in the order the viewer lists them) where
 * the wiki names the ability, and the constant's own
 * name rendered readable where it does not (the chat,
 * notice, proposal, hold-event, gardening and
 * visible-in-directory powers are newer than the wiki's
 * table). The sections are the wiki's — Membership,
 * Roles, Group Identity, Parcel Management, Parcel
 * Identity, Parcel Settings, Parcel Powers, Parcel
 * Access, Parcel Content, Object Management, Accounting
 * — with Chat and Notices as the model's own headings
 * for the powers the wiki's table never listed, and the
 * proposals under Accounting, where the wiki puts the
 * group's money. One section assignment is an inference,
 * not a wiki line: the wiki's Parcel Access section lists
 * four abilities and the table holds four bits in that
 * cluster (manage allowed / banned / passes + the admin
 * bit), so `GP_LAND_ADMIN` reads as "Eject and freeze
 * Residents on parcels", the fourth ability.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many power lines one page of the powers view shows — the list layout's nine rows. */
const val GROUP_POWERS_PANEL_VISIBLE_ROWS: Int = 9

/**
 * One named group power: its bit ([bit] is exactly one
 * bit of the u64 mask), the name the wearer reads, and
 * the section it sits under. The table is in bit order,
 * so the view lists powers the way the viewer does —
 * the membership powers first, the accounting ones last.
 */
data class GroupPower(
    val bit: Long,
    val label: String,
    val section: String,
)

/**
 * The named powers, in bit order — Lumiya's table
 * verbatim, minus the two non-powers and the composite
 * return (its three bits render on their own). 47
 * entries: bits 1..45, 47 and 48.
 */
val GROUP_POWERS: List<GroupPower> = listOf(
    GroupPower(2L, "Invite People to this Group", "MEMBERSHIP"),
    GroupPower(4L, "Eject Members from this Group", "MEMBERSHIP"),
    GroupPower(8L, "Toggle Open Enrollment and change Enrollment Fee", "MEMBERSHIP"),
    GroupPower(16L, "Create new Roles", "ROLES"),
    GroupPower(32L, "Delete Roles", "ROLES"),
    GroupPower(64L, "Change Role names, titles, descriptions", "ROLES"),
    GroupPower(128L, "Assign Members to Assigner's Roles", "ROLES"),
    GroupPower(256L, "Assign Members to Any Role", "ROLES"),
    GroupPower(512L, "Remove Members from Roles", "ROLES"),
    GroupPower(1024L, "Assign and Remove Abilities in Roles", "ROLES"),
    GroupPower(2048L, "Change Charter, Insignia, Show in Search", "GROUP IDENTITY"),
    GroupPower(4096L, "Deed land and buy land for group", "PARCEL MANAGEMENT"),
    GroupPower(8192L, "Abandon land to Governor Linden", "PARCEL MANAGEMENT"),
    GroupPower(16384L, "Set Land for Sale", "PARCEL MANAGEMENT"),
    GroupPower(32768L, "Subdivide and join parcels", "PARCEL MANAGEMENT"),
    GroupPower(65536L, "Join group chat", "CHAT"),
    GroupPower(131072L, "Toggle Show Place in Search and set category", "PARCEL IDENTITY"),
    GroupPower(262144L, "Change parcel name, description, Publish on the Web", "PARCEL IDENTITY"),
    GroupPower(524288L, "Set landing point and set teleport routing", "PARCEL IDENTITY"),
    GroupPower(1048576L, "Change music and media settings", "PARCEL SETTINGS"),
    GroupPower(2097152L, "Toggle Edit Terrain", "PARCEL SETTINGS"),
    GroupPower(4194304L, "Toggle various About Land Options settings", "PARCEL SETTINGS"),
    GroupPower(8388608L, "Always allow Edit Terrain", "PARCEL POWERS"),
    GroupPower(16777216L, "Always allow Fly", "PARCEL POWERS"),
    GroupPower(33554432L, "Always allow Create Objects", "PARCEL POWERS"),
    GroupPower(67108864L, "Always allow Create Landmark", "PARCEL POWERS"),
    GroupPower(134217728L, "Use group voice chat", "CHAT"),
    GroupPower(268435456L, "Allow Set Home to Here on group land", "PARCEL POWERS"),
    GroupPower(536870912L, "Manage parcel Access lists", "PARCEL ACCESS"),
    GroupPower(1073741824L, "Manage parcel Ban lists", "PARCEL ACCESS"),
    GroupPower(2147483648L, "Change parcel Sell passes settings", "PARCEL ACCESS"),
    GroupPower(4294967296L, "Eject and freeze Residents on parcels", "PARCEL ACCESS"),
    GroupPower(8589934592L, "Return objects set to group", "PARCEL CONTENT"),
    GroupPower(17179869184L, "Return objects owned by others", "PARCEL CONTENT"),
    GroupPower(34359738368L, "Rez Linden plants on group land", "PARCEL CONTENT"),
    GroupPower(68719476736L, "Deed objects to group", "OBJECT MANAGEMENT"),
    GroupPower(137438953472L, "Moderate group chat", "CHAT"),
    GroupPower(274877906944L, "Manipulate group-owned objects", "OBJECT MANAGEMENT"),
    GroupPower(549755813888L, "Set group-owned objects for sale", "OBJECT MANAGEMENT"),
    GroupPower(1099511627776L, "Pay group liabilities and receive group dividends", "ACCOUNTING"),
    GroupPower(2199023255552L, "Hold events on group land", "PARCEL POWERS"),
    GroupPower(4398046511104L, "Send group notices", "NOTICES"),
    GroupPower(8796093022208L, "Receive group notices", "NOTICES"),
    GroupPower(17592186044416L, "Start group proposals", "ACCOUNTING"),
    GroupPower(35184372088832L, "Vote on group proposals", "ACCOUNTING"),
    GroupPower(140737488355328L, "Show members in group search", "MEMBERSHIP"),
    GroupPower(281474976710656L, "Return group-owned objects", "PARCEL CONTENT"),
)

/** The three return bits OR'd — Lumiya's composite `GP_LAND_RETURN`, not a power of its own. */
const val GROUP_POWER_LAND_RETURN_COMPOSITE: Long =
    8589934592L or 17179869184L or 281474976710656L

/**
 * One line of the powers view: a section header, one
 * granted power, or the unknown-bits line. The view pages
 * over lines, headers included, so a page is nine lines,
 * whatever they are — a header can sit at a page's foot
 * with its powers over the turn, like any other list.
 */
sealed interface GroupPowerLine {
    /** A section header — the section's name, drawn dim. */
    data class Section(val name: String) : GroupPowerLine
    /** One granted power — drawn bright, the label the wearer reads. */
    data class Power(val power: GroupPower) : GroupPowerLine
    /** Set bits with no name — the bit indices, drawn dim, never invented. */
    data class Unknown(val bits: List<Int>) : GroupPowerLine
}

/** How many named powers [mask] grants. */
fun namedPowerCount(mask: Long): Int = GROUP_POWERS.count { (mask and it.bit) != 0L }

/**
 * The set bits of [mask] with no named power — bit 0,
 * bit 46, and any bit above 48 — in ascending order. A
 * mask of -1 (all powers, the Owner's mask) reports
 * seventeen: 0, 46 and 49..63.
 */
fun unknownPowerBits(mask: Long): List<Int> {
    val known = GROUP_POWERS.fold(0L) { acc, power -> acc or power.bit }
    val unknown = mask and known.inv()
    val bits = mutableListOf<Int>()
    for (i in 0..63) {
        if ((unknown ushr i) and 1L == 1L) bits += i
    }
    return bits
}

/**
 * The powers view's lines for [mask]: the granted powers
 * grouped under their section's header — the sections in
 * the order they first appear in bit order, the powers in
 * bit order within their section — so a section appears
 * once, at its first granted power, even though the
 * sections interleave in bit order (CHAT's bits sit at 16,
 * 27 and 37, PARCEL POWERS' at 23..26, 28 and 41 — a
 * bit-order walk would repeat each header). A role with
 * one parcel power shows one PARCEL POWERS header, not
 * five. The unknown-bits line closes the list when any
 * unknown bit stands. A mask granting nothing lines up
 * empty: the view reads "NO POWERS GRANTED", never an
 * empty list.
 */
fun groupPowerLines(mask: Long): List<GroupPowerLine> {
    val lines = mutableListOf<GroupPowerLine>()
    val sections = GROUP_POWERS.map { it.section }.distinct()
    for (section in sections) {
        val granted = GROUP_POWERS.filter { it.section == section && (mask and it.bit) != 0L }
        if (granted.isEmpty()) continue
        lines += GroupPowerLine.Section(section)
        granted.forEach { lines += GroupPowerLine.Power(it) }
    }
    val unknown = unknownPowerBits(mask)
    if (unknown.isNotEmpty()) lines += GroupPowerLine.Unknown(unknown)
    return lines
}

/**
 * The unknown-bits line's text: "UNKNOWN POWERS: BITS
 * 0, 46, 49-63" — consecutive bits collapse to a range,
 * so an all-powers mask reads as one short line instead
 * of seventeen numbers. A single bit reads as "BIT 3",
 * never "BITS 3".
 */
fun unknownPowerBitsLabel(bits: List<Int>): String {
    if (bits.isEmpty()) return ""
    val runs = mutableListOf<String>()
    var start = bits[0]
    var last = bits[0]
    for (bit in bits.drop(1)) {
        if (bit == last + 1) {
            last = bit
        } else {
            runs += if (start == last) "$start" else "$start-$last"
            start = bit
            last = bit
        }
    }
    runs += if (start == last) "$start" else "$start-$last"
    val noun = if (bits.size == 1) "BIT" else "BITS"
    return "UNKNOWN POWERS: $noun ${runs.joinToString(", ")}"
}

/**
 * The powers view's title: "POWERS", carrying the named
 * count — "POWERS (12)" — and the page when there is
 * more than one, so a long list never reads as one page.
 * The count is the named powers only; unknown bits ride
 * their own line, never the title.
 */
fun groupPowersTitle(namedCount: Int, page: Int, pageCount: Int): String {
    val paging = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "POWERS ($namedCount)$paging"
}

/**
 * How many pages the powers lines need — the lines paged
 * at [GROUP_POWERS_PANEL_VISIBLE_ROWS], headers included.
 * At least one page, even for an empty list — the empty
 * list is a page, not a broken panel.
 */
fun powerLinesPageCount(lines: List<GroupPowerLine>): Int {
    val count = (lines.size + GROUP_POWERS_PANEL_VISIBLE_ROWS - 1) / GROUP_POWERS_PANEL_VISIBLE_ROWS
    return maxOf(count, 1)
}

/**
 * The lines on one page — the page clamped into range,
 * so a stale page (a view left open across a list reply
 * that shrank the list, or a tap racing a page turn)
 * never reads past the list. A negative page reads as
 * the first, one past the end as the last.
 */
fun powerLinesPageRows(lines: List<GroupPowerLine>, page: Int): List<GroupPowerLine> {
    val count = powerLinesPageCount(lines)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * GROUP_POWERS_PANEL_VISIBLE_ROWS
    val to = minOf(from + GROUP_POWERS_PANEL_VISIBLE_ROWS, lines.size)
    if (from >= lines.size) return emptyList()
    return lines.subList(from, to)
}
