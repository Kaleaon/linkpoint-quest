package app.linkpoint.quest.xr

import java.util.UUID
import kotlin.math.max

/**
 * M6 parity, step 66 — the group-members view (docs/M6-GROUP-MEMBERS.md).
 *
 * Pure Kotlin, no Android imports: the member store step 66
 * built ([VrGroupMembers]) becomes something the wearer can
 * read while in-world. The membership detail (step 55) gains
 * a MEMBERS button — full width in the free band between the
 * notices toggle and the composer row — that opens the
 * member list for that group; a row opens that member — its
 * name, its title, its donated square meters, whether they
 * own the group, and whether the grid says they are online
 * — and the list rides the region connect's
 * [RegionConnect.requestGroupMembers] path step 66 built (a
 * reliable `GroupMembersRequest`, Low 366, answered by
 * `GroupMembersReply`, Low 367). The panel is the same quad
 * swapchain, the same panel geometry, the same laser +
 * trigger-click pointer as the form, the keyboard, the
 * capture view, the chat view, the IM view, the group view,
 * the offer view, the friend view, the inventory view, the
 * membership view and the notices view — no native change
 * rides this step.
 *
 * The list view reuses the IM thread list's layout
 * ([ImPanelLayout]: the rows at y 48..300, BACK at y
 * 392..436) and its row shape — one list shape, drawn
 * eight times now, so the views can never drift — with
 * PREV / NEXT flanking BACK in the footer band, the
 * move-folder picker's paging shape, because a member list
 * can hold up to 255 members and nine rows a page cannot
 * hold them all. The detail view is its own layout
 * ([GroupMembersDetailLayout]): the details in the log's
 * area — NAME, TITLE, CONTRIBUTION, OWNER, STATUS — with
 * PROFILE and EJECT halved in the composer band between
 * the details and BACK, and BACK on the form's button
 * rect, the mute-list detail's shape. PROFILE opens the
 * member's profile (M6, step 67 — docs/M6-MEMBER-
 * PROFILE.md): the step-46 profile view, so the wearer
 * gets OFFER TELEPORT, MUTE and PAY for the member from
 * their detail, and BACK on the profile returns to the
 * member. EJECT ejects the member from the group (M6,
 * step 69 — docs/M6-GROUP-MEMBER-EJECT.md): two taps, the
 * step-54 leave arm's shape per member, the member
 * dropping only when the grid's EjectGroupMemberReply
 * answers success. ROLES assigns the member to roles (M6,
 * step 72 — docs/M6-GROUP-ROLE-ASSIGN.md): the composer
 * band is thirds now — PROFILE / ROLES / EJECT — and ROLES
 * opens the role picker for that member, nine roles a
 * page, a tap toggling the member in or out of the role
 * (GroupRoleChanges, Low 342); the picker reads
 * "(IN ROLE)" only for roles this login assigned, because
 * no wire reports the roles a member already holds.
 * INVITE_ROLES picks the starting role for a group invite
 * (M6, step 152 — docs/M6-GROUP-INVITE-ROLE.md): the same
 * picker shape, naming the invitee instead of the member,
 * a tap sending the invite with that role's id — the rows
 * read the roles' own lines, with no "(IN ROLE)" mark.
 *
 * List state: a group whose reply has not landed reads
 * "LOADING..." while its request is out — the activity
 * asks for the list when the view opens — never an empty
 * list, and a group whose reply landed empty reads "NO
 * MEMBERS YET". The title carries the count the grid
 * reported, so a partial list (more than 255 members, the
 * reply's cap) reads as "MEMBERS (12 OF 300)", never as
 * the whole group. The list is the grid's order by name —
 * the model owns the order, the panel only pages it.
 *
 * FILTER (M6, step 220 — docs/M6-GROUP-MEMBERS-
 * FILTER.md): the band INVITE held full width (step
 * 151) splits into halves — FILTER left, INVITE right
 * — narrowing the list by name, title or status mark,
 * lit while a query stands; the query stands across a
 * member-detail, role-picker and invite visit, so a
 * filtered list is worked member by member. The
 * member detail's lines wrap whole, page and filter
 * (step 254 — docs/M6-MEMBER-DETAIL-FILTER.md): they
 * used to clip to the detail area's width, so a long
 * name or title lost its tail.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** The longest group-members-filter query the keyboard takes (step 220 — docs/M6-GROUP-MEMBERS-FILTER.md): the longest entry name, the group-notices filter's cap. */
const val GROUP_MEMBERS_FILTER_MAX_LENGTH: Int = 63

/**
 * The group members narrowed to [query] (step 220):
 * the list already pages nine rows a page (step 66)
 * but had no filter, so finding one member in a
 * 255-row list (more over the caps path) meant paging
 * through all of it. A blank query is the identity —
 * the whole list, the grid's order untouched.
 * Otherwise the query is trimmed and matched
 * case-insensitively as a substring of the display
 * name ([GroupMemberRow.displayName]) OR the group
 * title ([GroupMemberRow.title]) OR the status mark
 * the row shows ([GroupMemberRow.statusMark] —
 * "Online", "Offline", or "last seen <date>", so a
 * date narrows to when they were last seen). Each
 * haystack is checked alone, never concatenated, so
 * a query cannot match across a boundary. The state
 * words are safe: no one of "Online" / "Offline" /
 * "last seen" is a substring of another, so "online"
 * never matches an offline member. The owner flag
 * and the contribution are detail-only, never row
 * text, so neither is a haystack; the member id
 * never is either. Order preserved. Purely local:
 * no wire, no re-fetch, and a member arriving under
 * a standing query is narrowed the same way.
 */
fun groupMembersFilter(
    members: List<GroupMemberRow>,
    query: String,
): List<GroupMemberRow> {
    val needle = query.trim()
    if (needle.isEmpty()) return members
    return members.filter { member ->
        member.displayName.contains(needle, ignoreCase = true) ||
            member.title.contains(needle, ignoreCase = true) ||
            member.statusMark().contains(needle, ignoreCase = true)
    }
}

/** What a tap on the FILTER button means (step 220). */
sealed interface GroupMembersFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : GroupMembersFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : GroupMembersFilterTap
}

/**
 * One FILTER tap, gated (step 220): with no query
 * standing the keyboard opens (draft blank); with
 * one standing the tap clears it and the whole
 * list returns — the arms' toggle, so clearing
 * never means backspacing a query away. DONE on
 * the keyboard with a blank draft clears the same
 * way ([groupMembersFilterApply]).
 */
fun groupMembersFilterTap(query: String): GroupMembersFilterTap =
    if (query.isBlank()) GroupMembersFilterTap.OpenKeyboard
    else GroupMembersFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 220): the
 * draft trimmed, capped at
 * [GROUP_MEMBERS_FILTER_MAX_LENGTH] — a blank
 * draft applies blank, which is the clear.
 */
fun groupMembersFilterApply(draft: String): String =
    draft.trim().take(GROUP_MEMBERS_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 220)
 * — the query and the match count against the whole
 * listed list; a blank query (the clear) reads empty.
 */
fun groupMembersFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/** The longest role-picker-filter query the keyboard takes (step 257 — docs/M6-ROLE-PICKER-FILTER.md): the readers' cap. */
const val ROLE_PICKER_FILTER_MAX_LENGTH: Int = 63

/**
 * The role picker's roles narrowed to [query]
 * (step 257): both pickers (a member's assign
 * picker, step 72, and an invite's starting-role
 * picker, step 152) paged nine rows a page but
 * had no filter, so finding one role in a long
 * list meant paging through all of it — the
 * members list's gap (step 220) one view over.
 * A blank query is the identity — the whole
 * list, the grid's order untouched. Otherwise
 * the query is trimmed and matched
 * case-insensitively as a substring of each
 * displayed haystack alone, never concatenated:
 * the name, the title, the "(count)" the row
 * shows, and — only while [assignedRoleIds]
 * holds the role, the assign picker's mark —
 * "(IN ROLE)", so "in role" narrows to the
 * roles this login assigned. The description
 * and the powers are detail-only, never row
 * text, so neither is a haystack; the role id
 * never is either. Order preserved. Purely
 * local: no wire, no re-fetch, and a role
 * arriving under a standing query is narrowed
 * the same way.
 */
fun rolePickerFilter(
    roles: List<GroupRoleRow>,
    query: String,
    assignedRoleIds: Set<UUID> = emptySet(),
): List<GroupRoleRow> {
    val needle = query.trim()
    if (needle.isEmpty()) return roles
    return roles.filter { role ->
        role.name.contains(needle, ignoreCase = true) ||
            role.title.contains(needle, ignoreCase = true) ||
            "(${role.memberCount})".contains(needle, ignoreCase = true) ||
            (role.id in assignedRoleIds &&
                "(IN ROLE)".contains(needle, ignoreCase = true))
    }
}

/** What a tap on the picker's FILTER button means (step 257). */
sealed interface RolePickerFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : RolePickerFilterTap
    /** A query stands — the tap clears it, the readers' toggle shape. */
    object Clear : RolePickerFilterTap
}

/** One FILTER tap, gated (step 257) — blank DONE clears the same way ([rolePickerFilterApply]). */
fun rolePickerFilterTap(query: String): RolePickerFilterTap =
    if (query.isBlank()) RolePickerFilterTap.OpenKeyboard
    else RolePickerFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 257):
 * the draft trimmed, capped at
 * [ROLE_PICKER_FILTER_MAX_LENGTH] — a blank
 * draft applies blank, which is the clear.
 */
fun rolePickerFilterApply(draft: String): String =
    draft.trim().take(ROLE_PICKER_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step
 * 257) — the query and the match count against
 * the whole listed roles; a blank query reads
 * empty.
 */
fun rolePickerFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/** Which group-members view the panel shows — the member list, one member, one member's role picker, or one invitee's role picker. */
enum class GroupMembersPanelMode {
    LIST,
    MEMBER,
    ROLES,
    /**
     * INVITE_ROLES (M6, step 152 — docs/M6-GROUP-INVITE-ROLE.md):
     * the role picker for a group invite — the step-72 picker's
     * shape, naming the invitee instead of the member, a tap
     * sending the invite with that role's id instead of toggling
     * an assignment. The rows read the roles' own lines, with no
     * "(IN ROLE)" mark: nothing is assigned yet.
     */
    INVITE_ROLES,
}

/**
 * One snapshot of the group-members view, as the panel
 * draws it. [mode] picks the view: LIST draws [members]
 * (the visible slice of the group's list, by display name
 * — [membersPageRows] paged at
 * [GROUP_MEMBERS_PANEL_VISIBLE_ROWS]); MEMBER draws
 * [member] (the open member, or null when the store
 * cleared under it — the activity falls back to the list)
 * with its details. [groupName] is the membership's
 * display name, so the list names its group without a
 * lookup. [listedCount] is the full list's size and
 * [totalCount] the grid's reported total — the title
 * carries both when they differ, so a partial list never
 * reads as whole. [hasList] says a reply landed: false
 * reads "LOADING...", never an empty list. [page] /
 * [pageCount] drive the PREV / NEXT dimming. [hover] is
 * the loop thread's live hover. [status] is the one-line
 * confirmation / refusal shown at the bottom. [ejectLabel] is the
 * member detail's EJECT label (M6, step 69 —
 * docs/M6-GROUP-MEMBER-EJECT.md) — "EJECT", "EJECT?" while the
 * arm is live for this member, "EJECTING" while the grid's answer
 * is in flight — and [ejectLit] says the arm is live, so the
 * button draws lit. [roles] is the picker's visible slice of
 * the group's roles (M6, step 72) with [assignedRoleIds] the
 * roles this login assigned the open member — the "(IN
 * ROLE)" marks; [rolesForName] is the open member's display
 * name, so the picker names whose roles it lists;
 * [rolesPage] / [rolesPageCount] drive the picker's PREV /
 * NEXT dimming, and [rolesHasList] says a role reply
 * landed: false reads "LOADING...", never an empty list.
 */
data class GroupMembersPanelState(
    val mode: GroupMembersPanelMode,
    val members: List<GroupMemberRow> = emptyList(),
    val member: GroupMemberRow? = null,
    val groupName: String = "",
    val listedCount: Int = 0,
    val totalCount: Int? = null,
    val hasList: Boolean = false,
    val page: Int = 0,
    val pageCount: Int = 1,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    val ejectLabel: String = "EJECT",
    val ejectLit: Boolean = false,
    /**
     * INVITE (M6, step 151) — lit while the invite flow is
     * live on the list: the name keyboard open, a search in
     * flight, or an invite in flight — so the wearer sees
     * the flow's state without reading the status line.
     */
    val inviteLit: Boolean = false,
    /**
     * The group-members filter query standing (step
     * 220 — docs/M6-GROUP-MEMBERS-FILTER.md): blank
     * is no filter. Non-blank, [members] is one page
     * of the [matchedCount] matches against the
     * [listedCount]-row listed list, FILTER draws
     * lit, the title carries matches against the
     * listed count (and the grid's total when the
     * list is partial), and an empty match reads "NO
     * MATCHES", never "NO MEMBERS YET". List-only:
     * the detail and the pickers never pass it.
     */
    val filterQuery: String = "",
    /** The matches' count (step 220) — [members] is one page of them; the whole listed list unfiltered. */
    val matchedCount: Int = listedCount,
    val roles: List<GroupRoleRow> = emptyList(),
    val assignedRoleIds: Set<UUID> = emptySet(),
    val rolesForName: String = "",
    val rolesPage: Int = 0,
    val rolesPageCount: Int = 1,
    val rolesHasList: Boolean = false,
    /**
     * The standing role-picker filter query (step
     * 257) — blank is no filter. Non-blank,
     * [roles] is one page of the
     * [rolesMatchedCount] matches against the
     * [listedCount]-row listed roles, the
     * picker's FILTER draws lit, the title
     * carries matches against the listed count
     * (and the grid's total when the list is
     * partial), and an empty match reads "NO
     * MATCHES", never "NO ROLES YET". Picker-only:
     * the list and the detail never pass it.
     */
    val rolesFilterQuery: String = "",
    /** The picker matches' count (step 257) — [roles] is one page of them; the whole listed roles unfiltered. */
    val rolesMatchedCount: Int = listedCount,
    /** The standing detail-filter query (step 254) — blank is no filter; lit FILTER while it stands. */
    val detailFilterQuery: String = "",
    /** The detail page showing (step 254) — clamped against the matched lines when drawn. */
    val detailPage: Int = 0,
) {
    // The status can embed a typed query and all
    // three filter queries are text the wearer
    // typed: none ride a toString (M6 step 508).
    // The listed members and roles stand as counts;
    // the open member redacts through its own
    // override; names, counts, pages and flags stay.
    override fun toString(): String =
        "GroupMembersPanelState(mode=$mode, " +
            "members=<redacted:${members.size}>, " +
            "member=$member, groupName=$groupName, " +
            "listedCount=$listedCount, " +
            "totalCount=$totalCount, " +
            "hasList=$hasList, page=$page, " +
            "pageCount=$pageCount, hover=$hover, " +
            "status=<redacted>, " +
            "statusError=$statusError, " +
            "ejectLabel=$ejectLabel, " +
            "ejectLit=$ejectLit, " +
            "inviteLit=$inviteLit, " +
            "filterQuery=<redacted>, " +
            "matchedCount=$matchedCount, " +
            "roles=<redacted:${roles.size}>, " +
            "assignedRoleIds=$assignedRoleIds, " +
            "rolesForName=$rolesForName, " +
            "rolesPage=$rolesPage, " +
            "rolesPageCount=$rolesPageCount, " +
            "rolesHasList=$rolesHasList, " +
            "rolesFilterQuery=<redacted>, " +
            "rolesMatchedCount=$rolesMatchedCount, " +
            "detailFilterQuery=<redacted>, " +
            "detailPage=$detailPage)"
}

/** One hit of the members list — a member row (by visible index), INVITE, or a footer button. */
sealed interface GroupMembersPanelHit {
    /** A tap on the [index]-th visible row — opens that member. */
    data class Row(val index: Int) : GroupMembersPanelHit
    /** INVITE — invites a resident to this group (M6, step 151). */
    object Invite : GroupMembersPanelHit
    /** FILTER — opens the keyboard for a query, or clears the standing one (M6, step 220). */
    object Filter : GroupMembersPanelHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : GroupMembersPanelHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : GroupMembersPanelHit
    /** BACK — returns to the membership detail. */
    object Back : GroupMembersPanelHit
}

/**
 * The members list's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests.
 * The panel is 1024×512 by default (VrPanelGeometry.DEFAULT);
 * the fractions are the 1024×512 pixel layout (the rows at y
 * 48..300 — the IM thread list's area, nine rows at 28 px
 * pitch — FILTER / INVITE at y 340..384, halves of the band
 * below the rows (M6, steps 151 + 220) — PREV / BACK / NEXT at y
 * 392..436, the form's button rect, the status line at y 478),
 * so the layout survives any panel size.
 */
object GroupMembersPanelLayout {
    /**
     * FILTER — left half of the band between the rows
     * and the footer (M6, step 220): the band was not
     * free (INVITE held it full width since step 151,
     * and PREV / BACK / NEXT hold the footer), so the
     * band splits into halves at its own y 340..384 —
     * FILTER left, INVITE right, neither broken. The
     * role pickers draw the same rect as their own
     * FILTER (step 257 — the band's right half stays
     * empty there, INVITE never draws on a picker),
     * so the hand finds FILTER in one place on the
     * list and both pickers.
     */
    val filterButton = PanelRect(0.0469f, 0.6641f, 0.4297f, 0.0859f)
    /**
     * INVITE — right half of the band between the rows
     * and the footer (M6, step 151; halved step 220 to
     * seat FILTER beside it): the rows end at y 300
     * and the footer starts at y 392, so the band at y
     * 340..384 holds the button that invites a resident to
     * this group — teal. It draws only on the list, never
     * on a member's detail or the role picker: the invite
     * is about the list's group, and the detail's composer
     * row is full.
     */
    val inviteButton = PanelRect(0.5234f, 0.6641f, 0.4297f, 0.0859f)
    /** PREV — left of BACK in the footer band, the form's button rect. */
    val prevButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /** BACK — the list layout's own BACK, centred under the rows. */
    val backButton = ImPanelLayout.backButton
    /** NEXT — right of BACK in the footer band, the form's button rect. */
    val nextButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)

    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). The footer
     * buttons win over a row — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): GroupMembersPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return GroupMembersPanelHit.Back
        if (prevButton.contains(u, v)) return GroupMembersPanelHit.Prev
        if (nextButton.contains(u, v)) return GroupMembersPanelHit.Next
        if (filterButton.contains(u, v)) return GroupMembersPanelHit.Filter
        if (inviteButton.contains(u, v)) return GroupMembersPanelHit.Invite
        val row = ImPanelLayout.rowAt(u, v) ?: return null
        return GroupMembersPanelHit.Row(row)
    }
}

/** One hit of the member detail — PROFILE, ROLES, EJECT, BACK, or the detail FILTER / PREV / NEXT band (step 254). */
sealed interface GroupMembersDetailHit {
    /**
     * PROFILE — opens the member's profile (M6, step 67):
     * the step-46 profile view for this member's id, so the
     * wearer can offer them a teleport, mute them, or pay
     * them from the detail.
     */
    object Profile : GroupMembersDetailHit
    /**
     * ROLES — opens the role picker for this member (M6,
     * step 72): the group's roles, nine a page, a tap
     * toggling the member in or out of the role.
     */
    object Roles : GroupMembersDetailHit
    /**
     * EJECT — ejects this member from the group (M6, step
     * 69): the first tap arms the eject for this member,
     * the second sends it — the step-54 leave arm's shape,
     * per member instead of per group.
     */
    object Eject : GroupMembersDetailHit
    /** Detail FILTER — keyboard for a detail-line query, or clear the standing one (step 254). */
    object DetailFilter : GroupMembersDetailHit
    /** Detail PREV — one detail page back (a no-op on the first page, step 254). */
    object DetailPrev : GroupMembersDetailHit
    /** Detail NEXT — one detail page forward (a no-op on the last page, step 254). */
    object DetailNext : GroupMembersDetailHit
    /** BACK — returns to the member list. */
    object Back : GroupMembersDetailHit
}

/**
 * The member detail's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests. The
 * panel is 1024×512 by default (VrPanelGeometry.DEFAULT); the
 * fractions are the 1024×512 pixel layout (the details at y
 * 48..300 — the chat log's area, five lines at 28 px pitch:
 * NAME, TITLE, CONTRIBUTION, OWNER, STATUS — PROFILE / ROLES /
 * EJECT at y 320..372, the composer row's band, in thirds (M6,
 * step 72; PROFILE / EJECT were halved before it) — BACK at y
 * 392..436, the form's button rect, the status line at y 478),
 * so the layout survives any panel size.
 */
object GroupMembersDetailLayout {
    /** The member details' area — eight wrapped lines at 28 px pitch page in its free height (step 254). */
    val detailArea = PanelRect(0.0469f, 0.0938f, 0.9062f, 0.4922f)
    /**
     * FILTER / PREV / NEXT — the detail paging
     * band (step 254 — docs/M6-MEMBER-DETAIL-
     * FILTER.md): y 280..312 at the default panel
     * size, between the eight detail lines' end
     * (y 272) and the PROFILE / ROLES / EJECT
     * band's start (y 320), so no button covers a
     * line, the composer row or BACK. FILTER x
     * 404..524, PREV x 548..668, NEXT x 692..812
     * — the label bands' x geometry (step 245);
     * the DETAIL label with its counts keeps x
     * 48..380 left of FILTER. They draw only
     * while a member stands; FILTER lit while a
     * query stands, PREV / NEXT dimmed past
     * either end.
     */
    val detailFilterButton = PanelRect(0.3945f, 0.5469f, 0.1172f, 0.0625f)
    /** PREV — one detail page back (step 254), the band's middle button. */
    val detailPrevButton = PanelRect(0.5352f, 0.5469f, 0.1172f, 0.0625f)
    /** NEXT — one detail page forward (step 254), the band's right button. */
    val detailNextButton = PanelRect(0.6758f, 0.5469f, 0.1172f, 0.0625f)
    /**
     * PROFILE — the left third of the composer band between
     * the details and BACK (M6, step 67, thirded by step
     * 72): the MEMBERS button's shape on the membership
     * detail, opening the member's profile.
     */
    val profileButton = PanelRect(0.0469f, 0.625f, 0.2812f, 0.1016f)
    /**
     * ROLES — the middle third of the composer band (M6,
     * step 72): the step-49 halved-composer-row idiom at
     * thirds, opening the role picker for this member.
     */
    val rolesButton = PanelRect(0.3594f, 0.625f, 0.2812f, 0.1016f)
    /**
     * EJECT — the right third of the composer band (M6, step
     * 69, thirded by step 72): the step-49 halved-composer-row
     * idiom, ejecting this member from the group on its
     * confirming second tap.
     */
    val ejectButton = PanelRect(0.6719f, 0.625f, 0.2812f, 0.1016f)
    /** BACK — centred under the details, the form's button rect. */
    val backButton = PanelRect(0.3828f, 0.7656f, 0.2344f, 0.0859f)

    /**
     * The detail hit at a click's UV, or null when the click
     * lands on no hit (title, details, gaps, status line).
     * PROFILE wins over ROLES over EJECT over BACK — the
     * rects do not overlap, so the order is only a guard.
     * A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): GroupMembersDetailHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (detailFilterButton.contains(u, v)) return GroupMembersDetailHit.DetailFilter
        if (detailPrevButton.contains(u, v)) return GroupMembersDetailHit.DetailPrev
        if (detailNextButton.contains(u, v)) return GroupMembersDetailHit.DetailNext
        if (profileButton.contains(u, v)) return GroupMembersDetailHit.Profile
        if (rolesButton.contains(u, v)) return GroupMembersDetailHit.Roles
        if (ejectButton.contains(u, v)) return GroupMembersDetailHit.Eject
        if (backButton.contains(u, v)) return GroupMembersDetailHit.Back
        return null
    }
}

/**
 * The members list's title: "MEMBERS", carrying the grid's
 * total when one stands — "MEMBERS (12)" when the reply is
 * whole, "MEMBERS (12 OF 300)" when it is partial — and the
 * page when there is more than one, so a partial list never
 * reads as the whole group and a long list never reads as
 * one page. Filtered (step 220), the count is matches
 * against the listed list — "MEMBERS (3/12)", even at zero
 * matches — keeping the grid's total after it when the
 * list is partial ("MEMBERS (3/12 OF 300)"), so a filtered
 * partial list still never reads as the whole group. The
 * longest realistic form, "MEMBERS (255/255 OF 300)
 * (29/29)", is 32 chars, inside the 42-char title clip at
 * 1024 wide.
 */
fun membersTitle(
    listedCount: Int,
    totalCount: Int?,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = listedCount,
): String {
    val count = when {
        filterQuery.isNotBlank() ->
            if (totalCount != null && listedCount < totalCount) {
                " ($matchedCount/$listedCount OF $totalCount)"
            } else {
                " ($matchedCount/$listedCount)"
            }
        totalCount == null -> ""
        listedCount < totalCount -> " ($listedCount OF $totalCount)"
        else -> " ($totalCount)"
    }
    val paging = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "MEMBERS$count$paging"
}

/**
 * The role picker's title: "ROLES FOR <name>", carrying
 * the grid's total when one stands — "ROLES FOR PYN (3)"
 * when the reply is whole, "ROLES FOR PYN (3 OF 300)"
 * when it is partial — and the page when there is more
 * than one, so a partial list never reads as the whole
 * group and a long list never reads as one page. The name
 * is the open member's display name, so the picker names
 * whose roles it lists without a lookup.
 */
fun rolesForTitle(
    memberName: String,
    listedCount: Int,
    totalCount: Int?,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    matchedCount: Int = listedCount,
): String {
    val count = when {
        filterQuery.isNotBlank() ->
            if (totalCount != null && listedCount < totalCount) {
                " ($matchedCount/$listedCount OF $totalCount)"
            } else {
                " ($matchedCount/$listedCount)"
            }
        totalCount == null -> ""
        listedCount < totalCount -> " ($listedCount OF $totalCount)"
        else -> " ($totalCount)"
    }
    val paging = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "ROLES FOR ${memberName.uppercase()}$count$paging"
}

/**
 * Renders the group-members view into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard,
 * the capture view, the chat view, the IM view, the group
 * view, the offer view, the friend view, the inventory
 * view, the mute-list view, the membership view and the
 * notices view, so the upload swizzles R↔B for a BGRA
 * runtime exactly like the copy does. [width] / [height]
 * must be positive (a programming error throws); any size
 * works — the layout is fractional, the font scales with
 * the height.
 *
 * LIST: one row per member — its name, its title when the
 * grid gave one, and its online mark
 * ([GroupMemberRow.rowLine]) — all bright, because every
 * row opens a detail; or "LOADING..." while the reply is
 * still on its way, "NO MEMBERS YET" when the reply landed
 * empty, "NO MATCHES" when a standing filter (step 220)
 * matches none of a landed list, so a slow answer never
 * reads as an empty group and a filter never reads as
 * one either — plus FILTER / INVITE (M6, steps 151 +
 * 220) halving the band between the rows and the footer,
 * FILTER lit while a query stands, INVITE lit while the
 * invite flow is live. MEMBER: the member's details — NAME, TITLE,
 * CONTRIBUTION, OWNER, STATUS — wrapped whole, paged
 * eight lines at a time and filtered by the standing
 * detail query (step 254), with FILTER / PREV / NEXT
 * on the band under the lines, plus the PROFILE, ROLES and
 * EJECT buttons, teal and in thirds in the composer band,
 * when a member stands (never without one — a button for
 * nobody opens nothing) — or nothing when the store cleared
 * under it. ROLES: the role picker for that member — one
 * row per role with " (IN ROLE)" on the roles this login
 * assigned, "LOADING..." while the reply is still on its
 * way, "NO ROLES YET" when the reply landed empty. INVITE_ROLES
 * (M6, step 152): the same picker for an invitee — the rows
 * read the roles' own lines, with no "(IN ROLE)" mark, and a
 * tap sends the invite with that role's id. A long
 * member or role row fits whole at a stepped-down
 * scale (step 283), clipping only at the scale-1
 * floor; a long status fits whole at a stepped-down
 * scale (step 316), clipping only at the scale-1
 * floor.
 */
fun renderGroupMembersPanelPixels(
    state: GroupMembersPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = ByteArray(width * height * 4)
    val titleScale = pxScale(4, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    if (state.mode == GroupMembersPanelMode.ROLES || state.mode == GroupMembersPanelMode.INVITE_ROLES) {
        // Title, centred — with the member's name, the
        // count and the page, so the picker names whose
        // roles it lists and a partial list never reads as
        // the whole group. INVITE_ROLES (M6, step 152)
        // names the invitee instead of the member — the
        // title's shape is the same, only the name changes.
        val title = rolesForTitle(
            state.rolesForName, state.listedCount, state.totalCount,
            state.rolesPage, state.rolesPageCount,
            state.rolesFilterQuery, state.rolesMatchedCount,
        )
        // Fitted whole (step 265): a long display name
        // plus counts steps the title down instead of
        // clipping the counts off its tail.
        val fittedTitleScale = panelTitleScale(title, width, height)
        drawTextCentred(
            pixels, width, height,
            title.take(panelTitleMaxChars(width, fittedTitleScale)), fittedTitleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )

        // The roles: one row each, by name, with " (IN
        // ROLE)" on the roles this login assigned the
        // member — or "LOADING..." while the reply is still
        // on its way, "NO ROLES YET" when the reply landed
        // empty. Every row draws bright: every row toggles
        // the member in or out of the role. INVITE_ROLES
        // (M6, step 152) reads the roles' own lines
        // instead, with no mark: nothing is assigned yet,
        // and a tap sends the invite with that role's id.
        val (lx, ly, lw, lh) = intArrayOf(
            (ImPanelLayout.threadArea.x * width).toInt(),
            (ImPanelLayout.threadArea.y * height).toInt(),
            (ImPanelLayout.threadArea.w * width).toInt(),
            (ImPanelLayout.threadArea.h * height).toInt(),
        )
        val linePitch = pxScale(14, height) * 2
        if (!state.rolesHasList) {
            drawTextCentred(
                pixels, width, height, "LOADING...", lineScale,
                lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
            )
        } else if (state.roles.isEmpty()) {
            // NO MATCHES only while a query stands
            // over a landed list with roles in it
            // (step 257, gated step 343 — this hint
            // and the saved-accounts hint were the
            // last two reading NO MATCHES over a
            // list with nothing to match, where
            // every sibling list gates on its
            // count); a landed-empty list keeps
            // NO ROLES YET, filtered or not, and
            // LOADING... above outranks both while
            // the reply is out.
            drawTextCentred(
                pixels, width, height,
                if (state.rolesFilterQuery.isNotBlank() && state.listedCount > 0) "NO MATCHES"
                else "NO ROLES YET",
                lineScale,
                lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
            )
        } else {
            val shown = state.roles.take(GROUP_MEMBERS_PANEL_VISIBLE_ROWS)
            shown.forEachIndexed { i, role ->
                val line = if (state.mode == GroupMembersPanelMode.INVITE_ROLES) {
                    inviteRoleLine(role)
                } else {
                    roleAssignLine(role, role.id in state.assignedRoleIds)
                }
                // A long role row fits whole (step 283):
                // the list holds only 77 chars at line
                // type at the default panel, while a
                // 30-char role name + " - " + a 40-char
                // title + " (12) (IN ROLE)" runs to 88,
                // so the member count and the IN ROLE
                // mark — whether this login already put
                // the member in the role — clipped off
                // the end. Name and title are the grid's
                // own uncapped text. The row steps down
                // via centredTextScale from base type 2,
                // capped at that scale's span, vertically
                // centred in its pitch; a row of 77 or
                // fewer draws exactly as before, and a
                // longer row clips only at the scale-1
                // floor (154 held).
                val rowScale = centredTextScale(line, lw, height, 2)
                val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
                drawText(
                    pixels, width, height,
                    line.take(centredTitleMaxChars(lw, rowScale)),
                    rowScale, lx, y, VALUE_TEXT,
                )
            }
        }

        // The footer: PREV / BACK / NEXT. A button past its
        // end draws dimmed ([BUTTON_FILL_BUSY], the offer
        // view's dimmed-button idiom); a hovered live button
        // wears the hover fill + outline.
        fun drawRolesFooterButton(rect: PanelRect, label: String, dimmed: Boolean) {
            val (bx, by, bw, bh) = intArrayOf(
                (rect.x * width).toInt(),
                (rect.y * height).toInt(),
                (rect.w * width).toInt(),
                (rect.h * height).toInt(),
            )
            val hovered = !dimmed && state.hover?.let { rect.contains(it.u, it.v) } ?: false
            val fill = when {
                dimmed -> BUTTON_FILL_BUSY
                hovered -> BUTTON_FILL_HOVER
                else -> BUTTON_FILL
            }
            fillRect(pixels, width, height, bx, by, bw, bh, fill)
            if (hovered) {
                drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
            }
            val labelY = by + (bh - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, label, valueScale, bx + bw / 2, labelY, BUTTON_TEXT)
        }
        drawRolesFooterButton(GroupMembersPanelLayout.prevButton, "PREV", state.rolesPage <= 0)
        drawRolesFooterButton(GroupMembersPanelLayout.backButton, "BACK", false)
        drawRolesFooterButton(GroupMembersPanelLayout.nextButton, "NEXT", state.rolesPage >= state.rolesPageCount - 1)
        // FILTER — the list's own rect, left half
        // of the band between the rows and the
        // footer (step 257): the band was free on
        // the pickers (INVITE never drew there),
        // so the button sits where the list's
        // FILTER already lives, lit while a query
        // stands. The right half stays empty —
        // no invite on a picker.
        run {
            val rect = GroupMembersPanelLayout.filterButton
            val (fx, fy, fw, fh) = intArrayOf(
                (rect.x * width).toInt(), (rect.y * height).toInt(),
                (rect.w * width).toInt(), (rect.h * height).toInt(),
            )
            val hovered = state.hover?.let { rect.contains(it.u, it.v) } ?: false
            val fill = if (state.rolesFilterQuery.isNotBlank() || hovered) {
                BUTTON_FILL_HOVER
            } else {
                BUTTON_FILL
            }
            fillRect(pixels, width, height, fx, fy, fw, fh, fill)
            if (hovered) {
                drawRectOutline(pixels, width, height, fx, fy, fw, fh, pxScale(2, height), HOVER_OUTLINE)
            }
            val labelY = fy + (fh - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, "FILTER", valueScale, fx + fw / 2, labelY, BUTTON_TEXT)
        }
    } else if (state.mode == GroupMembersPanelMode.MEMBER) {
        val member = state.member
        // Title, centred — the view, so one member never
        // reads as the list.
        drawTextCentred(
            pixels, width, height, "MEMBER", titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )
        // One button drawer for the detail band and
        // the composer row alike: lit or hovered
        // wears the hover fill + outline, dimmed
        // the busy fill.
        fun drawComposerButton(rect: PanelRect, label: String, lit: Boolean, dimmed: Boolean) {
            val (bx, by, bw, bh) = intArrayOf(
                (rect.x * width).toInt(),
                (rect.y * height).toInt(),
                (rect.w * width).toInt(),
                (rect.h * height).toInt(),
            )
            val hovered = !dimmed && state.hover?.let { rect.contains(it.u, it.v) } ?: false
            val fill = when {
                dimmed -> BUTTON_FILL_BUSY
                lit || hovered -> BUTTON_FILL_HOVER
                else -> BUTTON_FILL
            }
            fillRect(pixels, width, height, bx, by, bw, bh, fill)
            if (hovered) {
                drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
            }
            val labelY = by + (bh - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, label, valueScale, bx + bw / 2, labelY, BUTTON_TEXT)
        }
        if (member != null) {
            // The details: NAME, TITLE, CONTRIBUTION,
            // OWNER, STATUS — wrapped whole, paged and
            // filtered (step 254 — docs/M6-MEMBER-
            // DETAIL-FILTER.md; the five lines used to
            // clip to the area's width and a long name
            // or title lost its tail). The name is the
            // lookup's word (or "Resident" while
            // unresolved); the title is the grid's own
            // text, "-" when it gave none; the status
            // is the grid's online word — or, for a
            // caps-path member, when it last logged
            // in — never ours. NO MATCHES only while a
            // query stands with no matching line.
            val (lx, ly) = intArrayOf(
                (GroupMembersDetailLayout.detailArea.x * width).toInt(),
                (GroupMembersDetailLayout.detailArea.y * height).toInt(),
            )
            val linePitch = pxScale(14, height) * 2
            val maxChars = memberDetailMaxChars(width, height)
            val wrapped = memberDetailLines(member, maxChars)
            val matched = memberDetailFilter(wrapped, state.detailFilterQuery)
            val detailPages = memberDetailPageCount(matched)
            val clampedDetailPage = state.detailPage.coerceIn(0, detailPages - 1)
            val lines = if (
                state.detailFilterQuery.isNotBlank() && matched.isEmpty()
            ) {
                listOf("NO MATCHES")
            } else {
                memberDetailPageLines(matched, state.detailPage)
            }
            lines.forEachIndexed { i, line ->
                val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
                drawText(
                    pixels, width, height, line.take(maxChars),
                    lineScale, lx, y, VALUE_TEXT,
                )
            }
            // The DETAIL label with its counts, left
            // of FILTER on the button band, capped so
            // the counts never run under the button.
            val detailLabel = memberDetailLabel(
                state.detailFilterQuery, matched.size, wrapped.size,
                state.detailPage, detailPages,
            )
            // The label fits whole (step 335): the space
            // left of FILTER holds only 29 chars at line
            // type at the default panel, while the counts
            // and page on the label's tail run past that
            // on a long filtered text, so the page tail
            // clipped. It steps down via centredTextScale
            // from base type 2 over that span, capped at
            // that scale's span, vertically centred in
            // the band; 29 or fewer draws exactly as
            // before, longer fits whole to the 59-char
            // scale-1 floor.
            val detailLabelSpanPx =
                (GroupMembersDetailLayout.detailFilterButton.x * width).toInt() - lx
            val detailLabelScale =
                centredTextScale(detailLabel, detailLabelSpanPx, height, 2)
            val detailBandY = (GroupMembersDetailLayout.detailFilterButton.y * height).toInt()
            val detailBandH = (GroupMembersDetailLayout.detailFilterButton.h * height).toInt()
            drawText(
                pixels, width, height,
                detailLabel.take(
                    centredTitleMaxChars(detailLabelSpanPx, detailLabelScale),
                ),
                detailLabelScale, lx,
                detailBandY + (detailBandH - 7 * detailLabelScale) / 2, VALUE_TEXT,
            )
            // FILTER / PREV / NEXT — the detail
            // band's buttons (step 254), drawn while
            // a member stands: FILTER lit while a
            // query stands, PREV / NEXT dimmed past
            // either end of the matched pages.
            drawComposerButton(
                GroupMembersDetailLayout.detailFilterButton, "FILTER",
                lit = state.detailFilterQuery.isNotBlank(), dimmed = false,
            )
            drawComposerButton(
                GroupMembersDetailLayout.detailPrevButton, "PREV",
                lit = false, dimmed = clampedDetailPage <= 0,
            )
            drawComposerButton(
                GroupMembersDetailLayout.detailNextButton, "NEXT",
                lit = false, dimmed = clampedDetailPage >= detailPages - 1,
            )
        }
        // PROFILE + ROLES + EJECT: teal, in thirds in the
        // composer band between the details and BACK (M6,
        // step 67's PROFILE, step 69's EJECT, step 72's
        // ROLES — the step-49 halved composer-row idiom at
        // thirds) — only while a member stands: a button
        // for nobody opens nothing, and the provider falls
        // back to the list when the member leaves the store
        // under the view anyway. EJECT draws lit while its
        // arm is live for this member, dimmed while the
        // grid's answer is in flight.
        if (member != null) {
            drawComposerButton(GroupMembersDetailLayout.profileButton, "PROFILE", false, false)
            drawComposerButton(GroupMembersDetailLayout.rolesButton, "ROLES", false, false)
            drawComposerButton(
                GroupMembersDetailLayout.ejectButton, state.ejectLabel,
                state.ejectLit, state.ejectLabel == "EJECTING",
            )
        }
        // BACK: teal, centred under the details.
        val (bx, by, bw, bh) = intArrayOf(
            (GroupMembersDetailLayout.backButton.x * width).toInt(),
            (GroupMembersDetailLayout.backButton.y * height).toInt(),
            (GroupMembersDetailLayout.backButton.w * width).toInt(),
            (GroupMembersDetailLayout.backButton.h * height).toInt(),
        )
        val backHovered = state.hover?.let { GroupMembersDetailLayout.backButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, bx, by, bw, bh, if (backHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (backHovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val backY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "BACK", valueScale, bx + bw / 2, backY, BUTTON_TEXT)
    } else {
        // Title, centred — with the count and the page, so a
        // partial list never reads as the whole group.
        val title = membersTitle(
            state.listedCount, state.totalCount, state.page, state.pageCount,
            state.filterQuery, state.matchedCount,
        )
        // Step 336: a long title steps down a size so
        // its counts / page tail fits whole; a short
        // title draws exactly as before.
        val fittedTitleScale = panelTitleScale(title, width, height)
        drawTextCentred(
            pixels, width, height,
            title.take(panelTitleMaxChars(width, fittedTitleScale)),
            fittedTitleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )

        // The members: one row each, by display name — or
        // "LOADING..." while the reply is still on its way,
        // "NO MEMBERS YET" when the reply landed empty.
        val (lx, ly, lw, lh) = intArrayOf(
            (ImPanelLayout.threadArea.x * width).toInt(),
            (ImPanelLayout.threadArea.y * height).toInt(),
            (ImPanelLayout.threadArea.w * width).toInt(),
            (ImPanelLayout.threadArea.h * height).toInt(),
        )
        val linePitch = pxScale(14, height) * 2
        if (!state.hasList) {
            drawTextCentred(
                pixels, width, height, "LOADING...", lineScale,
                lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
            )
        } else if (state.members.isEmpty()) {
            drawTextCentred(
                pixels, width, height,
                if (state.filterQuery.isNotBlank() && state.listedCount > 0) "NO MATCHES"
                else "NO MEMBERS YET",
                lineScale,
                lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
            )
        } else {
            val shown = state.members.take(GROUP_MEMBERS_PANEL_VISIBLE_ROWS)
            shown.forEachIndexed { i, member ->
                // A long member row fits whole (step
                // 283): the list holds only 77 chars at
                // line type at the default panel, while
                // a 20-char display name + " - " + a
                // 40-char group title + " (last seen
                // 2026-01-01)" runs to 86, so the
                // online / last-seen mark clipped off
                // the end. Name and title are the
                // grid's own uncapped text. The row
                // steps down via centredTextScale from
                // base type 2, capped at that scale's
                // span, vertically centred in its
                // pitch; a row of 77 or fewer draws
                // exactly as before, and a longer row
                // clips only at the scale-1 floor (154
                // held).
                val line = member.rowLine()
                val rowScale = centredTextScale(line, lw, height, 2)
                val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
                // Every row draws bright: every row opens a
                // detail, so none of them is inert.
                drawText(
                    pixels, width, height,
                    line.take(centredTitleMaxChars(lw, rowScale)),
                    rowScale, lx, y, VALUE_TEXT,
                )
            }
        }

        // The footer: PREV / BACK / NEXT. A button past its
        // end draws dimmed ([BUTTON_FILL_BUSY], the offer
        // view's dimmed-button idiom); a hovered live button
        // wears the hover fill + outline.
        fun drawFooterButton(rect: PanelRect, label: String, dimmed: Boolean) {
            val (bx, by, bw, bh) = intArrayOf(
                (rect.x * width).toInt(),
                (rect.y * height).toInt(),
                (rect.w * width).toInt(),
                (rect.h * height).toInt(),
            )
            val hovered = !dimmed && state.hover?.let { rect.contains(it.u, it.v) } ?: false
            val fill = when {
                dimmed -> BUTTON_FILL_BUSY
                hovered -> BUTTON_FILL_HOVER
                else -> BUTTON_FILL
            }
            fillRect(pixels, width, height, bx, by, bw, bh, fill)
            if (hovered) {
                drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
            }
            val labelY = by + (bh - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, label, valueScale, bx + bw / 2, labelY, BUTTON_TEXT)
        }
        // FILTER / INVITE (M6, steps 151 + 220): the band
        // between the rows and the footer in halves —
        // FILTER lit while a query stands, INVITE lit
        // while the invite flow is live, so the wearer
        // sees either without reading the status line; a
        // hovered button wears the hover fill + outline.
        // They draw only on the list: the member detail
        // and the role picker have neither.
        fun drawBandButton(rect: PanelRect, label: String, lit: Boolean) {
            val (tx, ty, tw, th) = intArrayOf(
                (rect.x * width).toInt(),
                (rect.y * height).toInt(),
                (rect.w * width).toInt(),
                (rect.h * height).toInt(),
            )
            val hovered = state.hover?.let { rect.contains(it.u, it.v) } ?: false
            fillRect(
                pixels, width, height, tx, ty, tw, th,
                if (lit || hovered) BUTTON_FILL_HOVER else BUTTON_FILL,
            )
            if (hovered) {
                drawRectOutline(pixels, width, height, tx, ty, tw, th, pxScale(2, height), HOVER_OUTLINE)
            }
            val labelY = ty + (th - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, label, valueScale, tx + tw / 2, labelY, BUTTON_TEXT)
        }
        drawBandButton(
            GroupMembersPanelLayout.filterButton, "FILTER",
            lit = state.filterQuery.isNotBlank(),
        )
        drawBandButton(GroupMembersPanelLayout.inviteButton, "INVITE", lit = state.inviteLit)
        drawFooterButton(GroupMembersPanelLayout.prevButton, "PREV", state.page <= 0)
        drawFooterButton(GroupMembersPanelLayout.backButton, "BACK", false)
        drawFooterButton(GroupMembersPanelLayout.nextButton, "NEXT", state.page >= state.pageCount - 1)
    }

    // The status line, centred at the bottom — red when it is an error.
    // It fits whole (step 316): the status embeds
    // grid-supplied names (TAP EJECT AGAIN TO EJECT
    // and EJECTING name the member), uncapped,
    // while status type holds only 85 chars at the
    // default panel, so the tail clipped. The line steps
    // down via centredTextScale from base type 2 over
    // the full panel width, capped at that scale's span,
    // vertically centred on the status row; a line of 85
    // or fewer draws exactly as before, and a longer
    // line clips only at the scale-1 floor (170 held),
    // as the mute-list status already does (step 315).
    if (state.status.isNotEmpty()) {
        val status = state.status.uppercase()
        val fittedScale = centredTextScale(status, width, height, 2)
        val shown = status.take(centredTitleMaxChars(width, fittedScale))
        drawTextCentred(
            pixels, width, height, shown, fittedScale,
            width / 2,
            (0.935f * height).toInt() + (7 * statusScale - 7 * fittedScale) / 2,
            if (state.statusError) STATUS_ERROR else STATUS_TEXT,
        )
    }
    return pixels
}
