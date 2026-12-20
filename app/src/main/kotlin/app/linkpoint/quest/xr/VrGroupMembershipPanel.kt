package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 55 — the group membership list view
 * (docs/M6-GROUP-MEMBERSHIP.md).
 *
 * Pure Kotlin, no Android imports: the membership list
 * step 55 built ([VrMembership]) becomes something the
 * wearer can read and leave from while in-world. The
 * group list view (M6 step 6) gains a MEMBERSHIP button
 * — bottom-right of BACK, mirroring INVITES
 * bottom-left — that opens the list; a row opens that
 * group's detail — its name, its id, whether it has a
 * session, and whether it is the tag — with ACTIVATE,
 * NOTICES, PAY and LEAVE in quarters on the composer row and BACK
 * under them, the notices toggle full width under the four
 * detail lines, and MEMBERS and ROLES halved between the
 * toggle and the composer row (M6 step 66 — the member list
 * opens from MEMBERS; M6 step 70 — the role list opens
 * from ROLES), the activate rides [RegionConnect
 * .activateGroup] (reliable `ActivateGroup`, Low 368),
 * the step-56 tag; the leave rides the region connect's
 * [RegionConnect.leaveGroup] path (reliable
 * `LeaveGroupRequest`, Low 347) through the same
 * [GroupLeave] arm the session view uses, so a group with
 * no session leaves exactly the way a group with one does;
 * the pay rides [RegionConnect
 * .payGroup] (reliable `MoneyTransferRequest`, Low 311,
 * TRANS_GIFT 5001 with the DEST_GROUP flag), the step-59
 * group gift. The panel is the same quad swapchain, the
 * same panel geometry, the same laser + trigger-click
 * pointer as the form, the keyboard, the capture view,
 * the chat view, the IM view, the group view, the offer
 * view, the friend view and the inventory view — no
 * native change rides this step.
 *
 * The list view reuses the IM thread list's layout
 * ([ImPanelLayout]: the rows at y 48..300, BACK at y
 * 392..436) and its row shape — one list shape, drawn
 * six times now, so the views can never drift — with
 * PREV / NEXT flanking BACK in the footer band, the
 * move-folder picker's paging shape, because the grid
 * allows up to 70 groups and nine rows a page cannot
 * hold them all. The detail view is its own layout
 * ([MembershipDetailLayout]): the details in the log's
 * area, MEMBERS and ROLES halved between the notices
 * toggle and the composer row, ACTIVATE, NOTICES, PAY and LEAVE in quarters on the composer
 * row (the offer detail's answer-row shape), BACK on the
 * form's button rect — the mute-list detail's shape.
 * ACTIVATE rides the region connect's
 * [RegionConnect.activateGroup] path (reliable
 * `ActivateGroup`, Low 368) — the step-56 tag, so a group
 * with no session activates exactly the way a group with
 * one does. PAY rides the region connect's
 * [RegionConnect.payGroup] path (reliable
 * `MoneyTransferRequest`, Low 311, TRANS_GIFT 5001 with
 * the DEST_GROUP flag) — the step-59 group gift, so a
 * group is paid exactly the way a resident is, with only
 * the flag bit different.
 *
 * The membership view is a sub-view of the group view,
 * not a chat-view button: the chat view is full (the
 * step-19 doc says so — the next view lives inside
 * another view), and the group view is already the
 * wearer's groups hub in VR — sessions, invitations,
 * and now memberships. BACK from the list returns to
 * the group list; BACK from a detail returns to the
 * list.
 *
 * Honesty rules: the list is the live membership, read
 * each frame — a leave landing while the view is open
 * drops its row at once, and a detail whose group left
 * the list falls back to the list, never a dead view. A
 * row's session mark comes from the session log, read
 * the same frame — a group whose first line arrives
 * while the view is open gains its "(CHAT)" at once.
 * A leave from the detail sends only when the grid's
 * LeaveGroupReply answers success does the group leave
 * the list — the step-54 confirm-by-reply rule, not the
 * step-38 delete rule: a refused leave (a sole owner,
 * per the wiki) never silently loses the membership.
 * The status names the refusal ("CANNOT LEAVE -
 * <name>"), never a pretend leave.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** One membership row, as the panel draws it: the group id, its display name, whether it has a session, and whether it is the active group. */
data class MembershipRow(
    val id: java.util.UUID,
    val displayName: String,
    /** True when the session log holds a session for this group — it has spoken, or been spoken to. */
    val hasSession: Boolean = false,
    /** True when this group is the wearer's active group — the group tag (M6 step 56). */
    val isActive: Boolean = false,
    /**
     * Whether this group's notices reach us (M6 step 64 —
     * docs/M6-GROUP-NOTICE-TOGGLE.md): the membership's
     * word, read the same frame — the detail's toggle
     * reads it, so a flip landing while the view is open
     * shows at once.
     */
    val acceptNotices: Boolean = true,
) {
    // The display name names a group the wearer
    // is in: it never rides a toString (M6 step
    // 509). Id and flags stay.
    override fun toString(): String =
        "MembershipRow(id=$id, " +
            "displayName=<redacted>, " +
            "hasSession=$hasSession, " +
            "isActive=$isActive, " +
            "acceptNotices=$acceptNotices)"
}

/**
 * The longest membership-filter query the keyboard
 * takes (step 209 — docs/M6-MEMBERSHIP-FILTER.md): the
 * longest entry name, the friends-list filter's cap — a
 * query longer than any name or mark word could never
 * match, so the draft is trimmed to it as it is typed.
 */
const val MEMBERSHIP_FILTER_MAX_LENGTH: Int = 63

/**
 * The memberships narrowed to [query] (step 209): the
 * grid allows up to 70 groups, so the list pages eight
 * deep and finding one group meant paging by name.
 * A blank query is the identity — the whole list, the
 * by-name order untouched. Otherwise the query is
 * trimmed and matched case-insensitively as a substring
 * of the row's display name OR its mark words — "CHAT"
 * only while the session log holds a session for the
 * group, "ACTIVE" only while it is the wearer's tag,
 * the words the row itself draws (" (CHAT)",
 * " (ACTIVE)"). Each mark is checked alone, the
 * friends-list state word's shape: "chat" never matches
 * a group with no session, "active" never matches a
 * group that is not the tag, and a group wearing both
 * marks matches either word. Order preserved. Purely
 * local: no wire, no re-fetch, and NOT the SEARCH flow
 * — that is a group-directory search; this narrows the
 * memberships already held, and a group gaining a
 * session (or the tag) under a standing query is
 * narrowed the same way.
 */
fun membershipFilter(rows: List<MembershipRow>, query: String): List<MembershipRow> {
    val needle = query.trim()
    if (needle.isEmpty()) return rows
    return rows.filter { row ->
        row.displayName.contains(needle, ignoreCase = true) ||
            (row.hasSession && "CHAT".contains(needle, ignoreCase = true)) ||
            (row.isActive && "ACTIVE".contains(needle, ignoreCase = true))
    }
}

/** What a tap on the FILTER button means (step 209). */
sealed interface MembershipFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : MembershipFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : MembershipFilterTap
}

/**
 * One FILTER tap, gated (step 209): with no query
 * standing the keyboard opens (draft blank); with one
 * standing the tap clears it and the whole list
 * returns — the arms' toggle, so clearing never means
 * backspacing a query away. DONE on the keyboard with
 * a blank draft clears the same way
 * ([membershipFilterApply]).
 */
fun membershipFilterTap(query: String): MembershipFilterTap =
    if (query.isBlank()) MembershipFilterTap.OpenKeyboard else MembershipFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 209): the
 * draft trimmed, capped at [MEMBERSHIP_FILTER_MAX_LENGTH]
 * — a blank draft applies blank, which is the clear.
 * The applied query is what the panel carries and the
 * status names, never the raw draft's padding.
 */
fun membershipFilterApply(draft: String): String =
    draft.trim().take(MEMBERSHIP_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 209) —
 * the query and the match count against the whole
 * list, so a narrowed list never reads as the whole
 * membership; a blank query (the clear) reads empty,
 * the arms' disarm shape. The title carries the
 * standing count pair while the query stands.
 */
fun membershipFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * How many pages a (filtered) membership row list runs
 * to (step 209) — nine rows a page, at least one page
 * even when the list holds no group, the friends
 * list's shape. The row-shaped twin of
 * [membershipPageCount], which pages the entries
 * before their session / tag marks are read — the
 * filter matches on those marks, so it pages rows.
 */
fun membershipRowPageCount(rows: List<MembershipRow>): Int {
    val count = (rows.size + MEMBERSHIP_PANEL_VISIBLE_ROWS - 1) / MEMBERSHIP_PANEL_VISIBLE_ROWS
    return maxOf(count, 1)
}

/**
 * The rows on one page (step 209) — the page clamped
 * into range, so a stale page (a leave that shrank the
 * list, a filter that narrowed it) never reads past
 * the end. The order is [VrMembership
 * .listedMemberships]' own: by name.
 */
fun membershipRowPageRows(rows: List<MembershipRow>, page: Int): List<MembershipRow> {
    val count = membershipRowPageCount(rows)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * MEMBERSHIP_PANEL_VISIBLE_ROWS
    val to = minOf(from + MEMBERSHIP_PANEL_VISIBLE_ROWS, rows.size)
    if (from >= rows.size) return emptyList()
    return rows.subList(from, to)
}

/**
 * The membership list's title (step 209): "MEMBERSHIP",
 * with the page when there is more than one — the
 * strings the list has always drawn, unfiltered.
 * Filtered, the count is matches against the whole
 * list — "MEMBERSHIP (3/40)", with the page after it
 * when the matches run past one — even at zero
 * matches, so the title never lets a narrowed list
 * read as the whole set.
 */
fun membershipTitle(
    listedCount: Int,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    totalCount: Int = listedCount,
): String {
    val count = if (filterQuery.isNotBlank()) " ($listedCount/$totalCount)" else ""
    val paging = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "MEMBERSHIP$count$paging"
}

/** Which membership view the panel shows — the membership list, or one group's detail. */
enum class MembershipPanelMode {
    LIST,
    DETAIL,
}

/**
 * One snapshot of the membership view, as the panel draws
 * it. [mode] picks the view: LIST draws [rows] (the visible
 * slice of the membership list, by name —
 * [VrMembership.listedMemberships] paged at
 * [MEMBERSHIP_PANEL_VISIBLE_ROWS]); DETAIL draws [row] (the
 * open group, or null when it left the list under the view
 * — the activity falls back to the list) with its LEAVE
 * button. [page] / [pageCount] drive the PREV / NEXT
 * dimming. [hover] is the loop thread's live hover.
 * [status] is the one-line confirmation / refusal shown at
 * the bottom. [leaveLabel] is the detail's LEAVE label —
 * "LEAVE", "LEAVE?" while the arm is live, "LEAVING" while
 * the grid's answer is in flight; null draws nothing.
 * [leaveArmed] says the arm is live, so the button draws
 * lit. [activateLabel] is the detail's ACTIVATE label —
 * "ACTIVATE", "ACTIVE" while this group is the tag; null
 * draws nothing. [activateLit] says this group is the tag,
 * so the button draws lit. [noticesLabel] is the detail's
 * NOTICES label — "NOTICES", opening the group's notices
 * (M6 step 57); null draws nothing. [membersLabel] is the
 * detail's MEMBERS label (M6 step 66) — "MEMBERS", opening
 * the group's member list; null draws nothing. [rolesLabel] is the
 * detail's ROLES label (M6 step 70) — "ROLES", opening
 * the group's role list; null draws nothing.
 * [noticesToggleLabel]
 * is the detail's notices-toggle label (M6 step 64) —
 * "NOTICES: ON" while the group's notices reach us,
 * "NOTICES: OFF" while they do not; null draws nothing,
 * and [noticesToggleOn] says which one it is, so the
 * button draws teal while on and dim while off. [payArmed] says the
 * group-pay arm is live, so the PAY button draws lit;
 * [payDraft] is the amount draft the button names while
 * armed ("PAY L$ 50" — "PAY" when the draft is blank,
 * the profile view's label idiom, M6 step 59).
 * [searchArmed] says the group-search arm is live, so the SEARCH
 * button draws lit (M6 step 117 — docs/M6-GROUP-SEARCH.md).
 * [titleLabel] is the detail's TITLE button label (M6 step
 * 134 — docs/M6-GROUP-TITLE.md) — "TITLE: <title>" naming
 * the title currently shown in this group, "TITLE: —"
 * while no titles list ever landed; null draws nothing.
 * [filterQuery] is the membership-filter query standing
 * (step 209 — docs/M6-MEMBERSHIP-FILTER.md): blank is no
 * filter — the whole list, FILTER unlit. Non-blank, [rows]
 * / [listedCount] are the matches, the FILTER button draws
 * lit, the title carries matches against [totalCount], and
 * an empty match reads "NO MATCHES", never "NO GROUPS
 * YET" — the list is not empty, the query just found
 * nothing.
 */
data class MembershipPanelState(
    val mode: MembershipPanelMode,
    val rows: List<MembershipRow> = emptyList(),
    val row: MembershipRow? = null,
    val page: Int = 0,
    val pageCount: Int = 1,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    val leaveLabel: String? = null,
    val leaveArmed: Boolean = false,
    val activateLabel: String? = null,
    val activateLit: Boolean = false,
    val noticesLabel: String? = null,
    val membersLabel: String? = null,
    val rolesLabel: String? = null,
    val noticesToggleLabel: String? = null,
    val noticesToggleOn: Boolean = false,
    val payArmed: Boolean = false,
    val payDraft: String = "",
    val searchArmed: Boolean = false,
    val titleLabel: String? = null,
    val filterQuery: String = "",
    /** The matches' count (step 209) — [rows] is one page of them; the whole list's count unfiltered. */
    val listedCount: Int = rows.size,
    /** The whole membership list's count (step 209) — equal to [listedCount] unfiltered. */
    val totalCount: Int = listedCount,
) {
    // The status can name a group, the pay draft
    // and filter query are text the wearer typed,
    // and the title label carries the title they
    // show: none ride a toString (M6 step 509).
    // The rows stand as a count; the open row
    // redacts through its own override; constant
    // button labels, counts, pages and flags stay.
    override fun toString(): String =
        "MembershipPanelState(mode=$mode, " +
            "rows=<redacted:${rows.size}>, row=$row, " +
            "page=$page, pageCount=$pageCount, " +
            "hover=$hover, status=<redacted>, " +
            "statusError=$statusError, " +
            "leaveLabel=$leaveLabel, " +
            "leaveArmed=$leaveArmed, " +
            "activateLabel=$activateLabel, " +
            "activateLit=$activateLit, " +
            "noticesLabel=$noticesLabel, " +
            "membersLabel=$membersLabel, " +
            "rolesLabel=$rolesLabel, " +
            "noticesToggleLabel=$noticesToggleLabel, " +
            "noticesToggleOn=$noticesToggleOn, " +
            "payArmed=$payArmed, payDraft=<redacted>, " +
            "searchArmed=$searchArmed, " +
            "titleLabel=<redacted>, " +
            "filterQuery=<redacted>, " +
            "listedCount=$listedCount, " +
            "totalCount=$totalCount)"
}

/** One hit of the membership list — a membership row (by visible index), FILTER, SEARCH, or a footer button. */
sealed interface MembershipPanelHit {
    /** A tap on the [index]-th visible row — opens that group's detail. */
    data class Row(val index: Int) : MembershipPanelHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : MembershipPanelHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : MembershipPanelHit
    /** BACK — returns to the group list. */
    object Back : MembershipPanelHit
    /** SEARCH — arms the group search and opens the VR keyboard for the name (M6 step 117). */
    object Search : MembershipPanelHit
    /** FILTER — opens the keyboard for a name/mark query, or clears the standing one (step 209). */
    object Filter : MembershipPanelHit
}

/**
 * The membership list's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests.
 * The panel is 1024×512 by default (VrPanelGeometry.DEFAULT);
 * the fractions are the 1024×512 pixel layout (the rows at y
 * 48..300 — the IM thread list's area, nine rows at 28 px
 * pitch — PREV / BACK / NEXT at y 392..436, the form's
 * button rect, the status line at y 478), so the layout
 * survives any panel size.
 */
object MembershipPanelLayout {
    /**
     * MEMBERSHIP — bottom-right of BACK on the group list
     * view, the form's button rect (M6 step 55): the
     * membership list lives here, not on the chat view —
     * the chat view is full, and the group view is where a
     * group becomes a conversation. The hit test does NOT
     * cover it ([hitAt] is shared by the group, offer,
     * friend, inventory and mute-list panels, whose `when`
     * would need a new arm) — the activity checks this
     * rect first, before [hitAt], on the group list only.
     */
    val membershipButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)
    /** PREV — left of BACK in the footer band, the form's button rect. */
    val prevButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /** BACK — the list layout's own BACK, centred under the rows. */
    val backButton = ImPanelLayout.backButton
    /** NEXT — right of BACK in the footer band, the form's button rect. */
    val nextButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)
    /**
     * SEARCH — top-right in the title row, the friends
     * list ADD button's geometry mirrored (M6 step 117:
     * 192×32 px at x 784..976, y 16..48): the footer is
     * full (PREV / BACK / NEXT), so the search lives where
     * the profile's tab toggle lives — beside the centred
     * title, never over it (the longest title,
     * "MEMBERSHIP (2/3)", ends well left of it) — and the
     * hit test checks it before the rows, which start below
     * the title row.
     */
    val searchButton = PanelRect(0.7656f, 0.0312f, 0.1875f, 0.0625f)
    /**
     * FILTER — top-left in the title row, the SEARCH
     * button's geometry mirrored (step 209: 192×32 px at
     * x 48..240, y 16..48): the footer is full (PREV /
     * BACK / NEXT) and SEARCH holds the title row's
     * right, so the filter lives on its left — beside
     * the centred title, never over it (the longest
     * filtered title, "MEMBERSHIP (70/70) (8/8)", still
     * centres clear of both) — and the hit test checks
     * it before the rows, which start below the title
     * row, the SEARCH button's rule.
     */
    val filterButton = PanelRect(0.0469f, 0.0312f, 0.1875f, 0.0625f)

    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). The footer
     * buttons win over a row — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): MembershipPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (searchButton.contains(u, v)) return MembershipPanelHit.Search
        if (filterButton.contains(u, v)) return MembershipPanelHit.Filter
        if (backButton.contains(u, v)) return MembershipPanelHit.Back
        if (prevButton.contains(u, v)) return MembershipPanelHit.Prev
        if (nextButton.contains(u, v)) return MembershipPanelHit.Next
        val row = ImPanelLayout.rowAt(u, v) ?: return null
        return MembershipPanelHit.Row(row)
    }
}

/** One hit of the membership detail — ACTIVATE, NOTICES, PAY, LEAVE, or BACK. */
sealed interface MembershipDetailHit {
    /** ACTIVATE — makes this group the tag, or clears the tag when it already is. */
    object Activate : MembershipDetailHit
    /** NOTICES — opens this group's notices (M6 step 57). */
    object Notices : MembershipDetailHit
    /** PAY — arms the group pay, or sends it on the confirming second tap (M6 step 59). */
    object Pay : MembershipDetailHit
    /**
     * TOGGLE_NOTICES — flips whether this group's
     * notices reach us (M6 step 64): one tap, the
     * record following the send — a mute's one-tap
     * shape, not the leave's two-tap arm, because the
     * flip is reversible from this same button.
     */
    object ToggleNotices : MembershipDetailHit
    /**
     * MEMBERS — opens this group's member list (M6 step 66):
     * a view, not an answer, so it draws plain teal, lit
     * only on hover — the NOTICES button's shape, on the
     * left half of the band between the notices toggle and
     * the composer row (halved by M6 step 70, which put
     * ROLES on the right half).
     */
    object Members : MembershipDetailHit
    /**
     * TITLE — opens this group's title picker (M6 step
     * 134): a view, not an answer, so it draws plain teal,
     * lit only on hover — the NOTICES toggle's shape, on
     * the full-width band between the four detail lines
     * and the notices toggle, its label naming the title
     * currently shown in this group.
     */
    object Title : MembershipDetailHit
    /**
     * ROLES — opens this group's role list (M6 step 70):
     * a view, not an answer, so it draws plain teal, lit
     * only on hover — the MEMBERS button's shape, on the
     * right half of the band between the notices toggle and
     * the composer row.
     */
    object Roles : MembershipDetailHit
    /** LEAVE — arms the leave, or sends it on the confirming second tap. */
    object Leave : MembershipDetailHit
    /**
     * OPEN CHAT — starts this group's chat session
     * (step 374, docs/M6-GROUP-CHAT-OPEN.md): one
     * tap sends SESSION_GROUP_START and the empty
     * session stands in the group list, so the
     * wearer can speak first instead of waiting
     * for another member. While a session already
     * stands the label reads CHAT OPEN, dim, and
     * the tap only names that on the status line.
     */
    object OpenChat : MembershipDetailHit
    /**
     * LEAVE CHAT — leaves this group's chat
     * session (step 375,
     * docs/M6-GROUP-CHAT-LEAVE.md): one tap sends
     * SESSION_LEAVE (dialog 18) and the local
     * session drops, lines with it, without
     * resigning the group. While no session
     * stands the label reads NO CHAT, dim, and
     * the tap only names that on the status line.
     */
    object LeaveChat : MembershipDetailHit
    /** BACK — returns to the membership list. */
    object Back : MembershipDetailHit
}

/**
 * The membership detail's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests. The
 * panel is 1024×512 by default (VrPanelGeometry.DEFAULT); the
 * fractions are the 1024×512 pixel layout (the details at y
 * 48..300 — the chat log's area, four lines at 28 px pitch —
 * TITLE at y 160..208, full width (M6 step 134), NOTICES
 * TOGGLE at y 208..260, full width, MEMBERS / ROLES at y
 * 260..312, halved (M6 step 70), ACTIVATE / NOTICES / PAY /
 * LEAVE at y 320..372, the composer's row, BACK at y
 * 392..436, the form's button rect, the status line at y
 * 478), so the layout survives any panel size.
 */
object MembershipDetailLayout {
    /** The membership details' area — four lines at 28 px pitch, 14 px type. */
    val detailArea = PanelRect(0.0469f, 0.0938f, 0.9062f, 0.4922f)
    /**
     * TITLE — full width in the free band below the four
     * detail lines (M6 step 134): the lines end at y 160
     * and the notices toggle starts at y 208, so the band
     * at y 160..208 holds the button that opens this
     * group's title picker — the notices toggle's shape,
     * teal, its label naming the title currently shown.
     */
    val titleButton = PanelRect(0.0469f, 0.3125f, 0.9062f, 0.0938f)
    /**
     * NOTICES TOGGLE — full width in the free band below
     * the four detail lines (M6 step 64): the lines end
     * at y 160 and the composer row starts at y 320, so
     * the band at y 208..260 holds the button that flips
     * whether this group's notices reach us — the
     * teleport view's HISTORY shape, full width, teal
     * while on, dim while off.
     */
    val noticesToggleButton = PanelRect(0.0469f, 0.4063f, 0.9062f, 0.1016f)
    /**
     * MEMBERS — the left half of the band between the
     * notices toggle and the composer row (M6 step 66,
     * halved by step 70): the toggle ends at y 260 and the
     * composer row starts at y 320, so the band at y
     * 260..312 holds the button that opens this group's
     * member list — the teleport view's HISTORY shape,
     * teal.
     */
    val membersButton = PanelRect(0.0469f, 0.5078f, 0.4375f, 0.1016f)
    /**
     * ROLES — the right half of the band between the
     * notices toggle and the composer row (M6 step 70):
     * the step-49 halved-row idiom, opening this group's
     * role list — the MEMBERS button's shape, teal.
     */
    val rolesButton = PanelRect(0.5156f, 0.5078f, 0.4375f, 0.1016f)
    /** ACTIVATE — first quarter of the composer row, the offer detail's answer-row shape. */
    val activateButton = PanelRect(0.0469f, 0.625f, 0.2031f, 0.1016f)
    /** NOTICES — second quarter of the composer row (M6 step 57), the offer detail's answer-row shape. */
    val noticesButton = PanelRect(0.2813f, 0.625f, 0.2031f, 0.1016f)
    /** PAY — third quarter of the composer row (M6 step 59), the offer detail's answer-row shape. */
    val payButton = PanelRect(0.5157f, 0.625f, 0.2031f, 0.1016f)
    /** LEAVE — fourth quarter of the composer row, the offer detail's answer-row shape. */
    val leaveButton = PanelRect(0.7501f, 0.625f, 0.2031f, 0.1016f)
    /** BACK — centred under the answer row, the form's button rect. */
    val backButton = PanelRect(0.3828f, 0.7656f, 0.2344f, 0.0859f)
    /**
     * OPEN CHAT — left of BACK in the footer band
     * (step 374): the list's PREV rect, free on
     * the detail (BACK stands centred, the right
     * footer slot stays empty), so no existing
     * rect moves for it.
     */
    val chatButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /**
     * LEAVE CHAT — right of BACK in the footer
     * band (step 375): the mirror of OPEN CHAT,
     * the right footer slot step 374 left empty,
     * so no existing rect moves for it.
     */
    val leaveChatButton = PanelRect(0.7187f, 0.7656f, 0.2344f, 0.0859f)

    /**
     * The detail hit at a click's UV, or null when the click
     * lands on no hit (title, details, gaps, status line).
     * BACK wins over an answer — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit,
     * never a crash.
     */
    fun hitAt(u: Float, v: Float): MembershipDetailHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return MembershipDetailHit.Back
        if (chatButton.contains(u, v)) return MembershipDetailHit.OpenChat
        if (leaveChatButton.contains(u, v)) return MembershipDetailHit.LeaveChat
        if (titleButton.contains(u, v)) return MembershipDetailHit.Title
        if (noticesToggleButton.contains(u, v)) return MembershipDetailHit.ToggleNotices
        if (membersButton.contains(u, v)) return MembershipDetailHit.Members
        if (rolesButton.contains(u, v)) return MembershipDetailHit.Roles
        if (activateButton.contains(u, v)) return MembershipDetailHit.Activate
        if (noticesButton.contains(u, v)) return MembershipDetailHit.Notices
        if (payButton.contains(u, v)) return MembershipDetailHit.Pay
        if (leaveButton.contains(u, v)) return MembershipDetailHit.Leave
        return null
    }
}

/**
 * Renders the membership view into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard,
 * the capture view, the chat view, the IM view, the group
 * view, the offer view, the friend view, the inventory
 * view and the mute-list view, so the upload swizzles R↔B
 * for a BGRA runtime exactly like the copy does. [width]
 * / [height] must be positive (a programming error throws);
 * any size works — the layout is fractional, the font scales
 * with the height.
 *
 * LIST: one row per membership — its display name, with
 * " (CHAT)" while the session log holds a session for it
 * and " (ACTIVE)" while it is the wearer's tag — all
 * bright, because every row opens a detail; or the
 * empty hint when the wearer is in no group yet, so an
 * empty list reads as empty, never as a broken panel. The
 * title carries the page ("MEMBERSHIP (2/3)") when there
 * is more than one. DETAIL: the group's details — NAME,
 * ID (the full UUID, so the wearer can tell two
 * same-named groups apart), SESSION (OPEN while the
 * session log holds a session for it, NONE otherwise) and
 * ACTIVE (YES while it is the tag, NO otherwise) —
 * with ACTIVATE teal on the composer row's first quarter (lit
 * while the group is the tag, its label reading ACTIVE
 * then), NOTICES teal in the second quarter, PAY teal in
 * the third quarter (lit while the pay arm is live, its
 * label reading "PAY L$ 50" once a draft stands), and LEAVE teal
 * on the fourth quarter (lit while the arm is live, dimmed
 * while the grid's answer is in flight) and BACK under
 * them. A row longer than the list area clips to its
 * prefix; a long status steps down a size to fit whole
 * (step 272), clipping only at the scale-1 floor.
 */
fun renderMembershipPanelPixels(
    state: MembershipPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val titleScale = pxScale(4, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    if (state.mode == MembershipPanelMode.DETAIL) {
        val row = state.row
        // Title, centred — the view, so a group's detail
        // never reads as another list.
        drawTextCentred(
            pixels, width, height, "GROUP", titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )
        if (row != null) {
            // The details: NAME, ID, SESSION — one line each
            // in the log's area. The name is the grid's own
            // text (or the "Group chat" fallback when the
            // grid sent none); the id is the full UUID, so two
            // same-named groups stay distinct; the session
            // line says whether the group has a conversation
            // to open, so the wearer knows before leaving
            // whether its chat goes with it.
            val (lx, ly, lw) = intArrayOf(
                (MembershipDetailLayout.detailArea.x * width).toInt(),
                (MembershipDetailLayout.detailArea.y * height).toInt(),
                (MembershipDetailLayout.detailArea.w * width).toInt(),
            )
            val linePitch = pxScale(14, height) * 2
            val maxChars = max(1, lw / (6 * lineScale))
            val lines = listOf(
                "NAME: ${row.displayName}",
                "ID: ${row.id}",
                "SESSION: ${if (row.hasSession) "OPEN" else "NONE"}",
                "ACTIVE: ${if (row.isActive) "YES" else "NO"}",
            )
            lines.forEachIndexed { i, line ->
                // NAME fits whole (step 327): the detail
                // area holds only 77 chars at line type
                // at the default panel, while the group
                // name is grid-supplied and uncapped, so
                // its tail clipped on the very detail
                // the wearer opened to read it. That line
                // steps down via centredTextScale from
                // base type 2, capped at that scale's
                // span, vertically centred in the pitch;
                // a line of 77 or fewer draws exactly as
                // before, and a longer line clips only
                // at the scale-1 floor (154 held), as
                // the friend detail's FROM line already
                // does (step 307). ID / SESSION / ACTIVE
                // keep line type — all short fixed lines.
                val scale = if (i == 0) {
                    centredTextScale(line, lw, height, 2)
                } else {
                    lineScale
                }
                val shown = if (i == 0) {
                    line.take(centredTitleMaxChars(lw, scale))
                } else {
                    line.take(maxChars)
                }
                val y = ly + i * linePitch + (linePitch - 7 * scale) / 2
                drawText(
                    pixels, width, height, shown,
                    scale, lx, y, VALUE_TEXT,
                )
            }
            // TITLE: teal, full width in the free band below
            // the four detail lines (M6 step 134) — opening
            // this group's title picker never arms or clears
            // anything: it is a view, not an answer, so it
            // draws plain teal, lit only on hover — the
            // notices toggle's shape. Its label names the
            // title currently shown in this group, so the
            // wearer reads it before tapping.
            val titleLabel = state.titleLabel
            if (titleLabel != null) {
                val (tx, ty, tw, th) = intArrayOf(
                    (MembershipDetailLayout.titleButton.x * width).toInt(),
                    (MembershipDetailLayout.titleButton.y * height).toInt(),
                    (MembershipDetailLayout.titleButton.w * width).toInt(),
                    (MembershipDetailLayout.titleButton.h * height).toInt(),
                )
                val titleHovered = state.hover?.let { MembershipDetailLayout.titleButton.contains(it.u, it.v) } ?: false
                fillRect(pixels, width, height, tx, ty, tw, th, if (titleHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
                if (titleHovered) {
                    drawRectOutline(pixels, width, height, tx, ty, tw, th, pxScale(2, height), HOVER_OUTLINE)
                }
                // The label fits the button whole (step
                // 267): a long shown title steps down
                // from value type instead of running off
                // both edges unclipped; a short label
                // draws exactly as before.
                val fittedTitleScale = centredTextScale(titleLabel, tw, height, 3)
                val titleY = ty + (th - 7 * fittedTitleScale) / 2
                drawTextCentred(
                    pixels, width, height,
                    titleLabel.take(centredTitleMaxChars(tw, fittedTitleScale)),
                    fittedTitleScale, tx + tw / 2, titleY, BUTTON_TEXT,
                )
            }
            // NOTICES TOGGLE: teal while the group's notices
            // reach us, dim while they do not (M6 step 64) —
            // the offer detail's answered-button idiom — its
            // label naming the state it stands in, so the
            // wearer reads the flip before tapping it. The
            // band below the four lines is free, so the
            // button sits there, full width, clear of the
            // composer row.
            val noticesToggleLabel = state.noticesToggleLabel
            if (noticesToggleLabel != null) {
                val (tx, ty, tw, th) = intArrayOf(
                    (MembershipDetailLayout.noticesToggleButton.x * width).toInt(),
                    (MembershipDetailLayout.noticesToggleButton.y * height).toInt(),
                    (MembershipDetailLayout.noticesToggleButton.w * width).toInt(),
                    (MembershipDetailLayout.noticesToggleButton.h * height).toInt(),
                )
                val toggleHovered = state.hover?.let { MembershipDetailLayout.noticesToggleButton.contains(it.u, it.v) } ?: false
                val toggleFill = when {
                    !state.noticesToggleOn -> BUTTON_FILL_BUSY
                    toggleHovered -> BUTTON_FILL_HOVER
                    else -> BUTTON_FILL
                }
                fillRect(pixels, width, height, tx, ty, tw, th, toggleFill)
                if (toggleHovered && state.noticesToggleOn) {
                    drawRectOutline(pixels, width, height, tx, ty, tw, th, pxScale(2, height), HOVER_OUTLINE)
                }
                val toggleY = ty + (th - 7 * valueScale) / 2
                drawTextCentred(pixels, width, height, noticesToggleLabel, valueScale, tx + tw / 2, toggleY, BUTTON_TEXT)
            }
            // MEMBERS: teal, left half of the free band
            // between the notices toggle and the composer row
            // (M6 step 66, halved by step 70) — opening the
            // group's member list never arms or clears
            // anything: it is a view, not an answer, so it
            // draws plain teal, lit only on hover.
            val membersLabel = state.membersLabel
            if (membersLabel != null) {
                val (mx, my, mw, mh) = intArrayOf(
                    (MembershipDetailLayout.membersButton.x * width).toInt(),
                    (MembershipDetailLayout.membersButton.y * height).toInt(),
                    (MembershipDetailLayout.membersButton.w * width).toInt(),
                    (MembershipDetailLayout.membersButton.h * height).toInt(),
                )
                val membersHovered = state.hover?.let { MembershipDetailLayout.membersButton.contains(it.u, it.v) } ?: false
                fillRect(pixels, width, height, mx, my, mw, mh, if (membersHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
                if (membersHovered) {
                    drawRectOutline(pixels, width, height, mx, my, mw, mh, pxScale(2, height), HOVER_OUTLINE)
                }
                val membersY = my + (mh - 7 * valueScale) / 2
                drawTextCentred(pixels, width, height, membersLabel, valueScale, mx + mw / 2, membersY, BUTTON_TEXT)
            }
            // ROLES: teal, right half of the free band (M6
            // step 70) — opening the group's role list never
            // arms or clears anything: it is a view, not an
            // answer, so it draws plain teal, lit only on
            // hover — the MEMBERS button's shape.
            val rolesLabel = state.rolesLabel
            if (rolesLabel != null) {
                val (rx, ry, rw, rh) = intArrayOf(
                    (MembershipDetailLayout.rolesButton.x * width).toInt(),
                    (MembershipDetailLayout.rolesButton.y * height).toInt(),
                    (MembershipDetailLayout.rolesButton.w * width).toInt(),
                    (MembershipDetailLayout.rolesButton.h * height).toInt(),
                )
                val rolesHovered = state.hover?.let { MembershipDetailLayout.rolesButton.contains(it.u, it.v) } ?: false
                fillRect(pixels, width, height, rx, ry, rw, rh, if (rolesHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
                if (rolesHovered) {
                    drawRectOutline(pixels, width, height, rx, ry, rw, rh, pxScale(2, height), HOVER_OUTLINE)
                }
                val rolesY = ry + (rh - 7 * valueScale) / 2
                drawTextCentred(pixels, width, height, rolesLabel, valueScale, rx + rw / 2, rolesY, BUTTON_TEXT)
            }
            // ACTIVATE: teal, first quarter of the composer row —
            // lit while this group is the tag, its label
            // reading ACTIVE then; a tap on the active group
            // clears the tag instead.
            val activateLabel = state.activateLabel
            if (activateLabel != null) {
                val (ux, uy, uw, uh) = intArrayOf(
                    (MembershipDetailLayout.activateButton.x * width).toInt(),
                    (MembershipDetailLayout.activateButton.y * height).toInt(),
                    (MembershipDetailLayout.activateButton.w * width).toInt(),
                    (MembershipDetailLayout.activateButton.h * height).toInt(),
                )
                val activateHovered = state.hover?.let { MembershipDetailLayout.activateButton.contains(it.u, it.v) } ?: false
                val fill = when {
                    state.activateLit || activateHovered -> BUTTON_FILL_HOVER
                    else -> BUTTON_FILL
                }
                fillRect(pixels, width, height, ux, uy, uw, uh, fill)
                if (activateHovered) {
                    drawRectOutline(pixels, width, height, ux, uy, uw, uh, pxScale(2, height), HOVER_OUTLINE)
                }
                val activateY = uy + (uh - 7 * valueScale) / 2
                drawTextCentred(pixels, width, height, activateLabel, valueScale, ux + uw / 2, activateY, BUTTON_TEXT)
            }
            // NOTICES: teal, second quarter of the composer row
            // (M6 step 57) — opening the group's notices never
            // arms or clears anything: it is a view, not an
            // answer, so it draws plain teal, lit only on
            // hover.
            val noticesLabel = state.noticesLabel
            if (noticesLabel != null) {
                val (ux, uy, uw, uh) = intArrayOf(
                    (MembershipDetailLayout.noticesButton.x * width).toInt(),
                    (MembershipDetailLayout.noticesButton.y * height).toInt(),
                    (MembershipDetailLayout.noticesButton.w * width).toInt(),
                    (MembershipDetailLayout.noticesButton.h * height).toInt(),
                )
                val noticesHovered = state.hover?.let { MembershipDetailLayout.noticesButton.contains(it.u, it.v) } ?: false
                val fill = when {
                    noticesHovered -> BUTTON_FILL_HOVER
                    else -> BUTTON_FILL
                }
                fillRect(pixels, width, height, ux, uy, uw, uh, fill)
                if (noticesHovered) {
                    drawRectOutline(pixels, width, height, ux, uy, uw, uh, pxScale(2, height), HOVER_OUTLINE)
                }
                val noticesY = uy + (uh - 7 * valueScale) / 2
                drawTextCentred(pixels, width, height, noticesLabel, valueScale, ux + uw / 2, noticesY, BUTTON_TEXT)
            }
            // PAY: teal, third quarter of the composer row
            // (M6 step 59) — lit while the pay arm is live, its
            // label reading "PAY L$ 50" once a draft stands (the
            // profile view's label idiom), "PAY" otherwise; a
            // tap arms the pay and opens the keyboard, a second
            // tap sends the gift. The label fits whole (step
            // 340): the quarter button holds only 11 chars at
            // value type at the default panel, while the draft
            // caps at PAY_AMOUNT_MAX_LENGTH = 9 digits, so a
            // five-digit draft's 12-char label already ran past
            // both button edges bare — the amount the wearer
            // is about to send, clipped by its own button. It
            // steps down via centredTextScale from base type 3
            // over the button width, capped at that scale's
            // span, vertically centred in the button; a label
            // of 11 or fewer draws exactly as before, and the
            // 16-char maximum stands whole at scale 2 (17 held).
            val (px, py, pw, ph) = intArrayOf(
                (MembershipDetailLayout.payButton.x * width).toInt(),
                (MembershipDetailLayout.payButton.y * height).toInt(),
                (MembershipDetailLayout.payButton.w * width).toInt(),
                (MembershipDetailLayout.payButton.h * height).toInt(),
            )
            val payHovered = state.hover?.let { MembershipDetailLayout.payButton.contains(it.u, it.v) } ?: false
            val payFill = when {
                state.payArmed || payHovered -> BUTTON_FILL_HOVER
                else -> BUTTON_FILL
            }
            fillRect(pixels, width, height, px, py, pw, ph, payFill)
            if (payHovered) {
                drawRectOutline(pixels, width, height, px, py, pw, ph, pxScale(2, height), HOVER_OUTLINE)
            }
            val payLabel = if (state.payArmed && state.payDraft.isNotBlank()) {
                "PAY L\$ ${state.payDraft}"
            } else {
                "PAY"
            }
            val payScale = centredTextScale(payLabel, pw, height, 3)
            val payY = py + (ph - 7 * payScale) / 2
            drawTextCentred(
                pixels, width, height,
                payLabel.take(centredTitleMaxChars(pw, payScale)),
                payScale, px + pw / 2, payY, BUTTON_TEXT,
            )
            // LEAVE: teal, fourth quarter of the composer row — lit
            // while the arm is live for this group, dimmed
            // while the grid's answer is in flight (the
            // label reads LEAVING then, and the tap is inert).
            val label = state.leaveLabel
            if (label != null) {
                val (ux, uy, uw, uh) = intArrayOf(
                    (MembershipDetailLayout.leaveButton.x * width).toInt(),
                    (MembershipDetailLayout.leaveButton.y * height).toInt(),
                    (MembershipDetailLayout.leaveButton.w * width).toInt(),
                    (MembershipDetailLayout.leaveButton.h * height).toInt(),
                )
                val leaving = label == "LEAVING"
                val leaveHovered = !leaving && state.hover?.let { MembershipDetailLayout.leaveButton.contains(it.u, it.v) } ?: false
                val fill = when {
                    leaving -> BUTTON_FILL_BUSY
                    state.leaveArmed || leaveHovered -> BUTTON_FILL_HOVER
                    else -> BUTTON_FILL
                }
                fillRect(pixels, width, height, ux, uy, uw, uh, fill)
                if (leaveHovered) {
                    drawRectOutline(pixels, width, height, ux, uy, uw, uh, pxScale(2, height), HOVER_OUTLINE)
                }
                val leaveY = uy + (uh - 7 * valueScale) / 2
                drawTextCentred(pixels, width, height, label, valueScale, ux + uw / 2, leaveY, BUTTON_TEXT)
            }
        }
        // OPEN CHAT (step 374): teal left of BACK
        // while no session stands; dim CHAT OPEN
        // once one does — the row's own session
        // word, read the same frame, so the button
        // flips the moment the open lands.
        if (row != null) {
            val (cx, cy, cw, ch) = intArrayOf(
                (MembershipDetailLayout.chatButton.x * width).toInt(),
                (MembershipDetailLayout.chatButton.y * height).toInt(),
                (MembershipDetailLayout.chatButton.w * width).toInt(),
                (MembershipDetailLayout.chatButton.h * height).toInt(),
            )
            val chatHovered = !row.hasSession &&
                state.hover?.let { MembershipDetailLayout.chatButton.contains(it.u, it.v) } ?: false
            val chatFill = when {
                row.hasSession -> BUTTON_FILL_BUSY
                chatHovered -> BUTTON_FILL_HOVER
                else -> BUTTON_FILL
            }
            fillRect(pixels, width, height, cx, cy, cw, ch, chatFill)
            if (chatHovered) {
                drawRectOutline(pixels, width, height, cx, cy, cw, ch, pxScale(2, height), HOVER_OUTLINE)
            }
            val chatLabel = groupChatOpenLabel(row.hasSession)
            val chatY = cy + (ch - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, chatLabel, valueScale, cx + cw / 2, chatY, BUTTON_TEXT)
            // LEAVE CHAT (step 375): teal right of
            // BACK while a session stands; dim NO
            // CHAT once none does — the same row
            // word, so the pair flips together the
            // moment an open or a leave lands.
            val (lx, ly, lw, lh) = intArrayOf(
                (MembershipDetailLayout.leaveChatButton.x * width).toInt(),
                (MembershipDetailLayout.leaveChatButton.y * height).toInt(),
                (MembershipDetailLayout.leaveChatButton.w * width).toInt(),
                (MembershipDetailLayout.leaveChatButton.h * height).toInt(),
            )
            val leaveChatHovered = row.hasSession &&
                state.hover?.let { MembershipDetailLayout.leaveChatButton.contains(it.u, it.v) } ?: false
            val leaveChatFill = when {
                !row.hasSession -> BUTTON_FILL_BUSY
                leaveChatHovered -> BUTTON_FILL_HOVER
                else -> BUTTON_FILL
            }
            fillRect(pixels, width, height, lx, ly, lw, lh, leaveChatFill)
            if (leaveChatHovered) {
                drawRectOutline(pixels, width, height, lx, ly, lw, lh, pxScale(2, height), HOVER_OUTLINE)
            }
            val leaveChatLabel = groupChatLeaveLabel(row.hasSession)
            val leaveChatY = ly + (lh - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, leaveChatLabel, valueScale, lx + lw / 2, leaveChatY, BUTTON_TEXT)
        }
        // BACK: teal, centred under LEAVE.
        val (bx, by, bw, bh) = intArrayOf(
            (MembershipDetailLayout.backButton.x * width).toInt(),
            (MembershipDetailLayout.backButton.y * height).toInt(),
            (MembershipDetailLayout.backButton.w * width).toInt(),
            (MembershipDetailLayout.backButton.h * height).toInt(),
        )
        val backHovered = state.hover?.let { MembershipDetailLayout.backButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, bx, by, bw, bh, if (backHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (backHovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val backY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "BACK", valueScale, bx + bw / 2, backY, BUTTON_TEXT)
    } else {
        // Title, centred — with the page when there is more
        // than one, because the status line belongs to the
        // leave result, not the paging; matches against
        // total while filtered (step 209).
        val title = membershipTitle(
            state.listedCount, state.page, state.pageCount,
            state.filterQuery, state.totalCount,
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

        // SEARCH: teal, top-right in the title row — the
        // friends list ADD button's geometry mirrored (M6
        // step 117), free on this view (the footer is full
        // with PREV / BACK / NEXT). Lit while the search
        // arm is live (the name keyboard open, or a search
        // in flight), so the wearer sees the flow's state
        // without reading the status line.
        val (sx, sy, sw, sh) = intArrayOf(
            (MembershipPanelLayout.searchButton.x * width).toInt(),
            (MembershipPanelLayout.searchButton.y * height).toInt(),
            (MembershipPanelLayout.searchButton.w * width).toInt(),
            (MembershipPanelLayout.searchButton.h * height).toInt(),
        )
        val searchHovered = state.hover?.let { MembershipPanelLayout.searchButton.contains(it.u, it.v) } ?: false
        val searchFill = if (state.searchArmed || searchHovered) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, sx, sy, sw, sh, searchFill)
        if (searchHovered) {
            drawRectOutline(pixels, width, height, sx, sy, sw, sh, pxScale(2, height), HOVER_OUTLINE)
        }
        val searchY = sy + (sh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "SEARCH", valueScale, sx + sw / 2, searchY, BUTTON_TEXT)

        // FILTER: teal, top-left in the title row — the
        // SEARCH button's geometry mirrored (step 209).
        // Lit while a query stands — the arms' lit shape,
        // so the wearer sees the list is narrowed before
        // paging it; a tap then clears the query. SEARCH
        // stays the group-directory search, distinct from
        // this local filter.
        val (fx, fy, fw, fh) = intArrayOf(
            (MembershipPanelLayout.filterButton.x * width).toInt(),
            (MembershipPanelLayout.filterButton.y * height).toInt(),
            (MembershipPanelLayout.filterButton.w * width).toInt(),
            (MembershipPanelLayout.filterButton.h * height).toInt(),
        )
        val filterHovered = state.hover?.let { MembershipPanelLayout.filterButton.contains(it.u, it.v) } ?: false
        val filterFill = if (state.filterQuery.isNotBlank() || filterHovered) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, fx, fy, fw, fh, filterFill)
        if (filterHovered) {
            drawRectOutline(pixels, width, height, fx, fy, fw, fh, pxScale(2, height), HOVER_OUTLINE)
        }
        val filterY = fy + (fh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "FILTER", valueScale, fx + fw / 2, filterY, BUTTON_TEXT)

        // The memberships: one row each, by name — or the
        // empty hint when the wearer is in no group yet.
        val (lx, ly, lw, lh) = intArrayOf(
            (ImPanelLayout.threadArea.x * width).toInt(),
            (ImPanelLayout.threadArea.y * height).toInt(),
            (ImPanelLayout.threadArea.w * width).toInt(),
            (ImPanelLayout.threadArea.h * height).toInt(),
        )
        val linePitch = pxScale(14, height) * 2
        if (state.rows.isEmpty()) {
            // An empty match is not an empty list (step
            // 209): "NO MATCHES" while a query stands over
            // a non-empty list, "NO GROUPS YET" only when
            // the wearer is in no group at all.
            drawTextCentred(
                pixels, width, height,
                if (state.filterQuery.isNotBlank() && state.totalCount > 0) "NO MATCHES"
                else "NO GROUPS YET",
                lineScale,
                lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
            )
        } else {
            val shown = state.rows.take(MEMBERSHIP_PANEL_VISIBLE_ROWS)
            shown.forEachIndexed { i, row ->
                val text = buildString {
                    append(row.displayName)
                    if (row.hasSession) append(" (CHAT)")
                    if (row.isActive) append(" (ACTIVE)")
                }
                // Membership rows fit whole (step 330):
                // the list area holds only 77 chars at
                // line type at the default panel, while
                // the group name is grid-supplied and
                // uncapped and the (CHAT) / (ACTIVE)
                // marks ride after it, so a long name
                // lost its tail -- and the marks with
                // it -- on the row the wearer taps to
                // open that group. The row steps down
                // via centredTextScale from base type 2
                // over the 928 px list span, capped at
                // that scale's span, vertically centred
                // in the pitch; a row of 77 or fewer
                // draws exactly as before, and a longer
                // row clips only at the scale-1 floor
                // (154 held), as the radar rows do
                // (step 329). The empty hint keeps line
                // type -- a short fixed line.
                val rowScale = centredTextScale(text, lw, height, 2)
                val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
                // Every row draws bright: every row opens a
                // detail, so none of them is inert.
                drawText(
                    pixels, width, height,
                    text.take(centredTitleMaxChars(lw, rowScale)),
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
        drawFooterButton(MembershipPanelLayout.prevButton, "PREV", state.page <= 0)
        drawFooterButton(MembershipPanelLayout.backButton, "BACK", false)
        drawFooterButton(MembershipPanelLayout.nextButton, "NEXT", state.page >= state.pageCount - 1)
    }

    // The status line, centred at the bottom — red when it is an error.
    // A long status steps down a size so it fits whole
    // (step 272): the group-pay apply line carries the
    // amount, the group name and the typed memo (up to
    // the 254-char PAY_MEMO cap), far past the 85 chars
    // status type holds at the default panel, and
    // clipping to the centred prefix lost the memo's
    // tail — exactly what a confirmation exists to
    // show. There is no free row under the status to
    // wrap onto, so the smaller glyphs centre
    // vertically in the old line height; a short status
    // draws exactly as before. A status longer than
    // even scale 1 holds (170 at the default panel)
    // still clips to its prefix at the draw.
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
