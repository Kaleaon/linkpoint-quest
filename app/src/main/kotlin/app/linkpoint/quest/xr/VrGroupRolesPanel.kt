package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 70 — the group-roles view (docs/M6-GROUP-ROLES.md).
 *
 * Pure Kotlin, no Android imports: the role store step 70
 * built ([VrGroupRoles]) becomes something the wearer can
 * read while in-world. The membership detail (step 55) gains
 * a ROLES button — the right half of the free band between
 * the notices toggle and the composer row, MEMBERS on the
 * left (the step-49 halved-row idiom, the step-69 composer
 * halving) — that opens the role list for that group; a row
 * opens that role — its name, its title, its description,
 * and how many members hold it — and the list rides the
 * region connect's [RegionConnect.requestGroupRoles] path
 * step 70 built (a reliable `GroupRoleDataRequest`, Low
 * 371, answered by `GroupRoleDataReply`, Low 372). The
 * panel is the same quad swapchain, the same panel
 * geometry, the same laser + trigger-click pointer as the
 * form, the keyboard, the capture view, the chat view, the
 * IM view, the group view, the offer view, the friend view,
 * the inventory view, the membership view, the members
 * view and the notices view — no native change rides this
 * step.
 *
 * Step 71 (docs/M6-GROUP-POWERS.md) names the powers the
 * detail used to carry as a raw mask: the detail gains a
 * POWERS button — full width, teal, badged with the named
 * count, the teleport HISTORY button's shape — opening a
 * third mode, POWERS, that lists the role's granted powers
 * under their section headers, nine lines a page, with
 * PREV / BACK / NEXT in the footer. The rows are a read,
 * not hits: a power opens nothing. No native change rides
 * this step either.
 *
 * Step 74 (docs/M6-GROUP-ROLE-CREATE.md) creates roles:
 * the list gains a CREATE ROLE button — full width in the
 * free band between the rows and the footer, teal while a
 * role can be created, dimmed while the list is still
 * loading or the group already holds ten roles — opening
 * a composer (a name box on the VR keyboard, a POWERS (n)
 * button opening the step-71 powers table as a toggleable
 * picker, CREATE lit exactly while a sendable draft
 * stands) over GroupRoleUpdate's RC_CREATE (4) with a
 * fresh random id. No native change rides this step
 * either.
 *
 * Step 75 (docs/M6-GROUP-ROLE-DESC-TITLE.md) edits a
 * role's description and title: the detail gains a
 * DESCRIPTION / TITLE halved row below RENAME / DELETE,
 * each opening the VR keyboard prefilled with the role's
 * current text (a blank draft clears the field) and
 * sending RC_UPDATE_ALL with the whole record on the
 * second tap — the rename's rule, the same wire, no new
 * trunk file, no SEAM entry owed.
 *
 * Step 76 (docs/M6-GROUP-ROLE-POWERS-EDIT.md) edits a
 * live role's powers: the powers view gains an EDIT
 * POWERS button — full width in the free band between
 * the rows and the footer, the CREATE ROLE button's
 * shape — opening a fourth mode, POWERS_EDIT, that
 * lists the step-74 picker's toggleable lines seeded
 * from the role's current mask, with APPLY in the same
 * free band, lit exactly while the draft differs from
 * the role's mask, sending RC_UPDATE_ALL with the whole
 * record. No native change rides this step either.
 *
 * The list view reuses the IM thread list's layout
 * ([ImPanelLayout]: the rows at y 48..300, BACK at y
 * 392..436) and its row shape — one list shape, drawn
 * nine times now, so the views can never drift — with
 * PREV / NEXT flanking BACK in the footer band, the
 * move-folder picker's paging shape, because a role list
 * can hold up to 255 roles and nine rows a page cannot
 * hold them all. The detail view is its own layout
 * ([GroupRolesDetailLayout]): the details in the log's
 * area — NAME, TITLE, DESCRIPTION (wrapped whole,
 * paged two lines at a time and filtered — step
 * 246), MEMBERS — with RENAME / DELETE halved in the free band
 * below them (M6, step 73: rename over GroupRoleUpdate's
 * RC_UPDATE_ALL, delete over RC_DELETE — both dimmed for
 * the Everyone role, the zero UUID) and DESCRIPTION /
 * TITLE halved below that (M6, step 75: each opens the VR
 * keyboard prefilled with the role's current text and
 * sends RC_UPDATE_ALL with the whole record on the second
 * tap — both dimmed for the Everyone role too), POWERS
 * full width below that, and BACK on the form's button
 * rect, the mute-list detail's shape. Assigning members to roles
 * (GroupRoleChanges, Low 342) rides the member detail's
 * ROLES picker instead (M6, step 72) — the role detail
 * edits the role itself, never its members.
 *
 * List state: a group whose reply has not landed reads
 * "LOADING..." while its request is out — the activity
 * asks for the list when the view opens — never an empty
 * list, and a group whose reply landed empty reads "NO
 * ROLES YET". The title carries the count the grid
 * reported, so a partial list (more than 255 roles, the
 * reply's cap) reads as "ROLES (12 OF 300)", never as the
 * whole group. The list is the grid's order by name —
 * the model owns the order, the panel only pages it.
 *
 * FILTER (M6, step 222 — docs/M6-GROUP-ROLES-
 * FILTER.md): the band CREATE ROLE held full width
 * (step 74) splits into halves — FILTER left,
 * CREATE ROLE right — narrowing the list by name,
 * title or shown member count, lit while a query
 * stands; the query stands across a role-detail,
 * powers, composer, picker and powers-editor
 * visit, so a filtered list is worked role by
 * role. The full-width band rect survives as
 * [GroupRolesPanelLayout.bandButton]: EDIT POWERS
 * and APPLY still hold it whole on their modes,
 * and the script-question APPLY still borrows it.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Which group-roles view the panel shows — the role list, one role, one role's powers, the role-creation composer, its powers picker, or the live role's powers editor. */
enum class GroupRolesPanelMode {
    LIST,
    ROLE,
    POWERS,
    CREATE,
    PICK,
    POWERS_EDIT,
}

/**
 * One snapshot of the group-roles view, as the panel draws
 * it. [mode] picks the view: LIST draws [roles] (the visible
 * slice of the group's list, by name — [rolesPageRows]
 * paged at [GROUP_ROLES_PANEL_VISIBLE_ROWS]); ROLE draws
 * [role] (the open role, or null when the store cleared
 * under it — the activity falls back to the list) with its
 * details. [groupName] is the membership's display name, so
 * the list names its group without a lookup. [listedCount]
 * is the full list's size and [totalCount] the grid's
 * reported total — the title carries both when they differ,
 * so a partial list never reads as whole. [hasList] says a
 * reply landed: false reads "LOADING...", never an empty
 * list. [page] / [pageCount] drive the PREV / NEXT dimming.
 * [hover] is the loop thread's live hover. [status] is the
 * one-line confirmation / refusal shown at the bottom.
 * POWERS draws [powerLines] (the visible slice of the open
 * role's [groupPowerLines], headers included, paged at
 * [GROUP_POWERS_PANEL_VISIBLE_ROWS]); [powerLineCount] is
 * the full line count and [powerPage] / [powerPageCount]
 * drive the PREV / NEXT dimming, so a role with more
 * powers than one page still reaches every one.
 */
data class GroupRolesPanelState(
    val mode: GroupRolesPanelMode,
    val roles: List<GroupRoleRow> = emptyList(),
    val role: GroupRoleRow? = null,
    val groupName: String = "",
    val listedCount: Int = 0,
    val totalCount: Int? = null,
    val hasList: Boolean = false,
    val page: Int = 0,
    val pageCount: Int = 1,
    val powerLines: List<GroupPowerLine> = emptyList(),
    val powerLineCount: Int = 0,
    val powerPage: Int = 0,
    val powerPageCount: Int = 1,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /**
     * The role detail's edit state (M6, step 73): [roleIsEveryone]
     * dims RENAME and DELETE for the Everyone role (the zero
     * UUID — the viewer source's own rule), [deleteLabel] reads
     * "DELETE?" while the delete arm is live for this role and
     * "DELETE" otherwise, [deleteLit] lights DELETE while the
     * arm is live, and [renameLit] lights RENAME exactly while
     * a sendable rename draft stands for this role — the
     * pending confirm and the sendable draft both read on the
     * buttons, never only on the status line.
     */
    val roleIsEveryone: Boolean = false,
    val deleteLabel: String = "DELETE",
    val deleteLit: Boolean = false,
    val renameLit: Boolean = false,
    /**
     * The role detail's description / title edit state
     * (M6, step 75): [descriptionLit] lights DESCRIPTION
     * exactly while a sendable description draft stands
     * for this role, and [titleLit] lights TITLE exactly
     * while a sendable title draft stands — the rename's
     * honest affordance, so a tap on an unlit button can
     * only open the keyboard, never send a refused edit.
     */
    val descriptionLit: Boolean = false,
    val titleLit: Boolean = false,
    /**
     * The role-creation composer's state (M6, step 74):
     * [createName] / [createCursor] are the typed name and
     * its caret, [createPowersMask] is the picked powers
     * mask (zero until the wearer picks — a role is born
     * with no powers), and [createLit] lights CREATE
     * exactly while a sendable draft stands — the button's
     * light is the honest affordance, so a tap on an unlit
     * CREATE can only say why, never send a refused
     * create. The picker's state: [pickLines] is the
     * visible slice of the step-74 pick lines
     * ([groupPowerPickLines], all 47 named powers under
     * their section headers), [pickLineCount] the full
     * line count, and [pickPage] / [pickPageCount] drive
     * the PREV / NEXT dimming, so a role with more powers
     * than one page still reaches every one.
     */
    val createName: String = "",
    val createCursor: Int = 0,
    val createPowersMask: Long = 0L,
    val createLit: Boolean = false,
    val pickLines: List<GroupPowerLine> = emptyList(),
    val pickLineCount: Int = 0,
    val pickPage: Int = 0,
    val pickPageCount: Int = 1,
    /**
     * The live role's powers editor's state (M6, step 76):
     * [editPowersMask] is the draft mask — seeded from the
     * open role's current mask, never from zero, so a
     * wearer who changes nothing sends nothing — and
     * [editPowersLit] lights APPLY exactly while the draft
     * differs from the role's mask, so a tap on an unlit
     * APPLY can only say why, never send a no-op edit.
     * [editPowersLines] is the visible slice of the step-74
     * pick lines ([groupPowerPickLines], all 47 named
     * powers under their section headers),
     * [editPowersLineCount] the full line count, and
     * [editPowersPage] / [editPowersPageCount] drive the
     * PREV / NEXT dimming, so a role with more powers than
     * one page still reaches every one.
     */
    val editPowersMask: Long = 0L,
    val editPowersLines: List<GroupPowerLine> = emptyList(),
    val editPowersLineCount: Int = 0,
    val editPowersPage: Int = 0,
    val editPowersPageCount: Int = 1,
    val editPowersLit: Boolean = false,
    /**
     * The group-roles filter query standing (step
     * 222 — docs/M6-GROUP-ROLES-FILTER.md): blank
     * is no filter. Non-blank, [roles] is one page
     * of the [matchedCount] matches against the
     * [listedCount]-row listed list, FILTER draws
     * lit, the title carries matches against the
     * listed count (and the grid's total when the
     * list is partial), and an empty match reads "NO
     * MATCHES", never "NO ROLES YET". List-only:
     * the detail, powers, composer, picker and
     * powers editor never pass it.
     */
    val filterQuery: String = "",
    /** The matches' count (step 222) — [roles] is one page of them; the whole listed list unfiltered. */
    val matchedCount: Int = listedCount,
    /**
     * The role-description filter query standing
     * (step 246 — docs/M6-ROLE-DESCRIPTION-
     * FILTER.md): blank is no filter. One query for
     * the open role's description — the activity
     * clears it when the detail closes or the role
     * changes, so it never narrows another role's
     * text. Detail-only: the list, powers, composer,
     * picker and powers editor never pass it, and it
     * is not the list's [filterQuery] (step 222).
     */
    val descriptionFilterQuery: String = "",
    /** The description page standing (step 246) — clamped in the renderer and written back by the activity. */
    val descriptionPage: Int = 0,
) {
    // The status can embed a typed query, the
    // create name is an unsent draft, and both
    // filter queries are text the wearer typed:
    // none ride a toString (M6 step 508). The
    // listed roles and power lines stand as counts;
    // the open role redacts through its own
    // override; names, counts, pages, masks and
    // flags stay.
    override fun toString(): String =
        "GroupRolesPanelState(mode=$mode, " +
            "roles=<redacted:${roles.size}>, " +
            "role=$role, groupName=<redacted>, " +
            "listedCount=$listedCount, " +
            "totalCount=$totalCount, " +
            "hasList=$hasList, page=$page, " +
            "pageCount=$pageCount, " +
            "powerLines=<redacted:${powerLines.size}>, " +
            "powerLineCount=$powerLineCount, " +
            "powerPage=$powerPage, " +
            "powerPageCount=$powerPageCount, " +
            "hover=$hover, status=<redacted>, " +
            "statusError=$statusError, " +
            "roleIsEveryone=$roleIsEveryone, " +
            "deleteLabel=$deleteLabel, " +
            "deleteLit=$deleteLit, " +
            "renameLit=$renameLit, " +
            "descriptionLit=$descriptionLit, " +
            "titleLit=$titleLit, " +
            "createName=<redacted>, " +
            "createCursor=$createCursor, " +
            "createPowersMask=$createPowersMask, " +
            "createLit=$createLit, " +
            "pickLines=<redacted:${pickLines.size}>, " +
            "pickLineCount=$pickLineCount, " +
            "pickPage=$pickPage, " +
            "pickPageCount=$pickPageCount, " +
            "editPowersMask=$editPowersMask, " +
            "editPowersLines=<redacted:${editPowersLines.size}>, " +
            "editPowersLineCount=$editPowersLineCount, " +
            "editPowersPage=$editPowersPage, " +
            "editPowersPageCount=$editPowersPageCount, " +
            "editPowersLit=$editPowersLit, " +
            "filterQuery=<redacted>, " +
            "matchedCount=$matchedCount, " +
            "descriptionFilterQuery=<redacted>, " +
            "descriptionPage=$descriptionPage)"
}

/** One hit of the roles list — a role row (by visible index), a footer button, or CREATE ROLE. */
sealed interface GroupRolesPanelHit {
    /** A tap on the [index]-th visible row — opens that role. */
    data class Row(val index: Int) : GroupRolesPanelHit
    /** PREV — one page back (a no-op on the first page). */
    object Prev : GroupRolesPanelHit
    /** NEXT — one page forward (a no-op on the last page). */
    object Next : GroupRolesPanelHit
    /** BACK — returns to the membership detail. */
    object Back : GroupRolesPanelHit
    /** CREATE ROLE — opens the role-creation composer (M6, step 74). */
    object Create : GroupRolesPanelHit
    /** FILTER — opens the keyboard for a query, or clears the standing one (M6, step 222). */
    object Filter : GroupRolesPanelHit
}

/**
 * The roles list's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests.
 * The panel is 1024×512 by default (VrPanelGeometry.DEFAULT);
 * the fractions are the 1024×512 pixel layout (the rows at y
 * 48..300 — the IM thread list's area, nine rows at 28 px
 * pitch — PREV / BACK / NEXT at y 392..436, the form's
 * button rect, the status line at y 478), so the layout
 * survives any panel size.
 */
object GroupRolesPanelLayout {
    /** PREV — left of BACK in the footer band, the form's button rect. */
    val prevButton = PanelRect(0.0469f, 0.7656f, 0.2344f, 0.0859f)
    /** BACK — the list layout's own BACK, centred under the rows. */
    val backButton = ImPanelLayout.backButton
    /** NEXT — right of BACK in the footer band, the form's button rect. */
    val nextButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)
    /**
     * The full-width band between the rows and the
     * footer at y 340..384 px (M6, step 74): the rows
     * end at y 300 px and the footer sits at y 392 px,
     * so the band sits in the gap with room either
     * side. Step 222 splits it on the LIST (FILTER /
     * CREATE ROLE halves below), but EDIT POWERS
     * (step 76) and APPLY still hold it whole on
     * their modes, and the script-question APPLY
     * (step 159) still borrows it — so the whole
     * rect survives under its own name.
     */
    val bandButton = PanelRect(0.0469f, 0.6641f, 0.9062f, 0.0859f)
    /**
     * FILTER — left half of the band between the rows
     * and the footer (M6, step 222): the band was not
     * free (CREATE ROLE held it full width since step
     * 74, and PREV / BACK / NEXT hold the footer), so
     * the band splits into halves at its own y
     * 340..384 — FILTER left, CREATE ROLE right,
     * neither broken. It draws only on the list; on
     * the powers view and powers editor, which share
     * this layout's hit test, its half is the band's
     * left half (EDIT POWERS / APPLY hold the whole
     * band there), and in the powers picker it is
     * inert like CREATE's half.
     */
    val filterButton = PanelRect(0.0469f, 0.6641f, 0.4297f, 0.0859f)
    /**
     * CREATE ROLE — right half of the band between the
     * rows and the footer (M6, step 74; halved step
     * 222 to seat FILTER beside it), the POWERS /
     * HISTORY button's shape at half width.
     */
    val createButton = PanelRect(0.5234f, 0.6641f, 0.4297f, 0.0859f)

    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). The footer
     * buttons win over a row — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): GroupRolesPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return GroupRolesPanelHit.Back
        if (prevButton.contains(u, v)) return GroupRolesPanelHit.Prev
        if (nextButton.contains(u, v)) return GroupRolesPanelHit.Next
        if (filterButton.contains(u, v)) return GroupRolesPanelHit.Filter
        if (createButton.contains(u, v)) return GroupRolesPanelHit.Create
        val row = ImPanelLayout.rowAt(u, v) ?: return null
        return GroupRolesPanelHit.Row(row)
    }
}

/** One hit of the role detail — RENAME, DELETE, DESCRIPTION, TITLE, POWERS, BACK, FILTER, PREV or NEXT. */
sealed interface GroupRolesDetailHit {
    /** RENAME — opens the VR keyboard for the role's new name, or applies the standing draft. */
    object Rename : GroupRolesDetailHit
    /** DELETE — arms the delete, or confirms it on the second tap. */
    object Delete : GroupRolesDetailHit
    /** DESCRIPTION — opens the VR keyboard for the role's new description, or applies the standing draft. */
    object Description : GroupRolesDetailHit
    /** TITLE — opens the VR keyboard for the role's new title, or applies the standing draft. */
    object Title : GroupRolesDetailHit
    /** POWERS — opens the role's powers list. */
    object Powers : GroupRolesDetailHit
    /** BACK — returns to the role list. */
    object Back : GroupRolesDetailHit

    /**
     * FILTER — opens the keyboard for a description
     * query, or clears the standing one (step 246):
     * the profile view's FILTER (step 245) on the
     * DESCRIPTION label band, narrowing the open
     * role's wrapped description lines. It draws
     * only while a role stands, and the hit lands
     * only then too. Not the DESCRIPTION edit button
     * below it — filtering never edits.
     */
    object Filter : GroupRolesDetailHit

    /** PREV — one description page back (a no-op on the first page, step 246). */
    object Prev : GroupRolesDetailHit

    /** NEXT — one description page forward (a no-op on the last page, step 246). */
    object Next : GroupRolesDetailHit
}

/**
 * The role detail's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests. The
 * panel is 1024×512 by default (VrPanelGeometry.DEFAULT); the
 * fractions are the 1024×512 pixel layout (the details at y
 * 48..300 — the chat log's area, six lines at 28 px pitch:
 * NAME, TITLE, the DESCRIPTION label (with FILTER /
 * PREV / NEXT on its band, step 246), two wrapped
 * description lines, MEMBERS —
 * RENAME / DELETE halved at y 240..284, DESCRIPTION / TITLE
 * halved at y 292..336, POWERS at y 340..384, full width in
 * the free band between the details and BACK, the teleport
 * HISTORY button's shape — BACK at y 392..436, the form's
 * button rect, the status line at y 478), so the layout
 * survives any panel size.
 */
object GroupRolesDetailLayout {
    /** The role details' area — six lines at 28 px pitch, 14 px type. */
    val detailArea = PanelRect(0.0469f, 0.0938f, 0.9062f, 0.4922f)
    /**
     * RENAME — the left half of the halved row in the free
     * band between the details and POWERS (M6, step 73),
     * the friend view's ACCEPT / DECLINE halves — the
     * details end at six lines (y 216 px) and POWERS sits
     * at y 340 px, so the row at y 240..284 px sits in the
     * gap with room either side.
     */
    val renameButton = PanelRect(0.0469f, 0.4688f, 0.4297f, 0.0859f)
    /** DELETE — the right half of the same row. */
    val deleteButton = PanelRect(0.5234f, 0.4688f, 0.4297f, 0.0859f)
    /**
     * DESCRIPTION — the left half of the second halved row
     * in the free band between the details and POWERS (M6,
     * step 75), the RENAME / DELETE halves' shape — the
     * row at y 292..336 px sits between RENAME / DELETE
     * (ending y 284 px) and POWERS (y 340 px) with room
     * either side.
     */
    val descriptionButton = PanelRect(0.0469f, 0.5703f, 0.4297f, 0.0859f)
    /** TITLE — the right half of the same row. */
    val titleButton = PanelRect(0.5234f, 0.5703f, 0.4297f, 0.0859f)
    /** POWERS — full width, in the free band between the details and BACK. */
    val powersButton = PanelRect(0.0469f, 0.6641f, 0.9062f, 0.0859f)
    /**
     * FILTER / PREV / NEXT — the description paging
     * band (step 246 — docs/M6-ROLE-DESCRIPTION-
     * FILTER.md): every lower band is spoken for
     * (RENAME / DELETE, DESCRIPTION / TITLE, POWERS,
     * BACK, the status line), so the three ride the
     * DESCRIPTION label band itself — y 104..132 at
     * the default panel size, the label row between
     * TITLE (ending y 104) and the description lines
     * (starting y 132), 28 px tall, the row's own
     * pitch. FILTER x 404..524, PREV x 548..668,
     * NEXT x 692..812 — the profile label band's
     * x geometry (step 245), the composer's 24 px
     * gap between them, and the label with its
     * counts keeps x 48..380 left of FILTER. They
     * draw only while a role stands; FILTER lit
     * while a query stands, PREV / NEXT dimmed past
     * either end.
     */
    val descriptionFilterButton = PanelRect(0.3945f, 0.2031f, 0.1172f, 0.0547f)
    /** PREV — one description page back (step 246), the label band's middle button. */
    val descriptionPrevButton = PanelRect(0.5352f, 0.2031f, 0.1172f, 0.0547f)
    /** NEXT — one description page forward (step 246), the label band's right button. */
    val descriptionNextButton = PanelRect(0.6758f, 0.2031f, 0.1172f, 0.0547f)
    /** BACK — centred under the details, the form's button rect. */
    val backButton = PanelRect(0.3828f, 0.7656f, 0.2344f, 0.0859f)

    /**
     * The detail hit at a click's UV, or null when the click
     * lands on no hit (title, details, gaps, status line).
     * A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float, descriptionFilterVisible: Boolean = false): GroupRolesDetailHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return GroupRolesDetailHit.Back
        // FILTER / PREV / NEXT (step 246): the label
        // band's buttons, live exactly while a role
        // stands — the rects touch no other hit (the
        // TITLE row ends where they begin, the
        // description lines start where they end), so
        // the order is only a guard.
        if (descriptionFilterVisible && descriptionFilterButton.contains(u, v)) return GroupRolesDetailHit.Filter
        if (descriptionFilterVisible && descriptionPrevButton.contains(u, v)) return GroupRolesDetailHit.Prev
        if (descriptionFilterVisible && descriptionNextButton.contains(u, v)) return GroupRolesDetailHit.Next
        if (powersButton.contains(u, v)) return GroupRolesDetailHit.Powers
        if (renameButton.contains(u, v)) return GroupRolesDetailHit.Rename
        if (deleteButton.contains(u, v)) return GroupRolesDetailHit.Delete
        if (descriptionButton.contains(u, v)) return GroupRolesDetailHit.Description
        if (titleButton.contains(u, v)) return GroupRolesDetailHit.Title
        return null
    }
}

/** One hit of the role-creation composer — the name box, the powers picker, CREATE, or BACK (M6, step 74). */
sealed interface GroupRolesCreateHit {
    /** NAME — opens the VR keyboard for the new role's name. */
    object Name : GroupRolesCreateHit
    /** POWERS — opens the powers picker. */
    object Powers : GroupRolesCreateHit
    /** CREATE — sends the create (a refused draft answers with its refusal). */
    object Create : GroupRolesCreateHit
    /** BACK — returns to the role list, the draft standing. */
    object Back : GroupRolesCreateHit
}

/**
 * The role-creation composer's layout in panel fractions —
 * the one definition the rasterizer draws and [hitAt]
 * hit-tests. The panel is 1024×512 by default
 * (VrPanelGeometry.DEFAULT); the fractions are the
 * 1024×512 pixel layout (the name box at y 64..116, the
 * POWERS button at y 152..204, the preview at y 224..308,
 * CREATE / BACK at y 320..372 — the notice composer's
 * shape, so the views wrap alike — the status line at y
 * 478), so the layout survives any panel size.
 */
object GroupRolesCreateLayout {
    /** NAME — the full-width value box, the chat composer's shape. */
    val nameBox = PanelRect(0.0469f, 0.1250f, 0.9062f, 0.1016f)
    /** POWERS — full width under the name box, badged with the named count. */
    val powersButton = PanelRect(0.0469f, 0.2969f, 0.9062f, 0.1016f)
    /** The preview area — one dim line naming the role to create. */
    val previewArea = PanelRect(0.0469f, 0.4375f, 0.9062f, 0.1641f)
    /** CREATE — left half of the answer row, the offer detail's shape. */
    val createButton = PanelRect(0.0469f, 0.625f, 0.4297f, 0.1016f)
    /** BACK — right half of the answer row, the offer detail's shape. */
    val backButton = PanelRect(0.5234f, 0.625f, 0.4297f, 0.1016f)

    /**
     * The composer hit at a click's UV, or null when the
     * click lands on no hit (title, preview, gaps, status
     * line). CREATE wins over BACK — the rects do not
     * overlap, so the order is only a guard. A non-finite
     * UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): GroupRolesCreateHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (createButton.contains(u, v)) return GroupRolesCreateHit.Create
        if (backButton.contains(u, v)) return GroupRolesCreateHit.Back
        if (powersButton.contains(u, v)) return GroupRolesCreateHit.Powers
        if (nameBox.contains(u, v)) return GroupRolesCreateHit.Name
        return null
    }
}

/**
 * The roles list's title: "ROLES", carrying the grid's
 * total when one stands — "ROLES (12)" when the reply is
 * whole, "ROLES (12 OF 300)" when it is partial — and the
 * page when there is more than one, so a partial list never
 * reads as the whole group and a long list never reads as
 * one page. Filtered (step 222), the count is matches
 * against the listed list — "ROLES (3/12)", even at zero
 * matches — keeping the grid's total after it when the
 * list is partial ("ROLES (3/12 OF 300)"), so a filtered
 * partial list still never reads as the whole group. The
 * longest realistic form, "ROLES (255/255 OF 300)
 * (29/29)", is 30 chars, inside the 42-char title clip at
 * 1024 wide.
 */
fun rolesTitle(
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
    return "ROLES$count$paging"
}

/**
 * Renders the group-roles view into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard,
 * the capture view, the chat view, the IM view, the group
 * view, the offer view, the friend view, the inventory
 * view, the mute-list view, the membership view, the
 * members view and the notices view, so the upload swizzles
 * R↔B for a BGRA runtime exactly like the copy does.
 * [width] / [height] must be positive (a programming error
 * throws); any size works — the layout is fractional, the
 * font scales with the height.
 *
 * LIST: one row per role — its name, its title when the
 * grid gave one, and its member count ([GroupRoleRow
 * .rowLine]) — all bright, because every row opens a
 * detail; or "LOADING..." while the reply is still on its
 * way, "NO ROLES YET" when the reply landed empty, so a
 * slow answer never reads as an empty group — plus CREATE
 * ROLE, full width in the free band between the rows and
 * the footer (M6, step 74: teal while a role can be
 * created, dimmed while the list is still loading or the
 * group already holds ten roles). ROLE: the role's
 * details — NAME, TITLE, DESCRIPTION (wrapped whole,
 * paged two lines at a time and filtered, step
 * 246), MEMBERS — plus RENAME /
 * DELETE halved below them (M6, step 73: RENAME lit while
 * a draft stands, DELETE "DELETE?" lit while its arm is
 * live, both dimmed for the Everyone role), DESCRIPTION /
 * TITLE halved below that (M6, step 75: each lit while a
 * sendable draft stands for it, both dimmed for the
 * Everyone role), POWERS, teal, full width in the free
 * band between the details and BACK, badged with the
 * named-power count (the teleport HISTORY button's
 * shape), and BACK, teal, centred under them. POWERS: the role's granted powers under their section headers — a header dim, a power
 * bright, the unknown-bits line dim — or "NO POWERS
 * GRANTED" when the mask grants nothing, with PREV /
 * BACK / NEXT in the footer, plus EDIT POWERS, teal, full
 * width in the free band between the rows and the footer
 * (M6, step 76: live for the Everyone role too — the stock
 * viewer's role-properties panel leaves the abilities
 * editable for Everyone); the rows open nothing, the view
 * is a read. POWERS_EDIT (M6, step 76): the 47 named powers
 * under their section headers, nine lines a page — a granted
 * power bright with "[X] ", an ungranted one dim with "[ ] ",
 * a header dim — with APPLY, teal, full width in the free
 * band between the rows and the footer, lit exactly while
 * the draft differs from the role's mask, and PREV / BACK /
 * NEXT in the footer; a row tap toggles that power, a header
 * tap toggles nothing. CREATE (M6, step 74): the composer's
 * name box (the draft windowed to the cursor with the
 * caret, or "ROLE NAME - TAP TO TYPE" while empty),
 * POWERS (n) opening the picker, a dim preview naming the
 * role to create, and CREATE / BACK halved below — CREATE
 * teal and lit exactly while a sendable draft stands,
 * dimmed otherwise. PICK (M6, step 74): the 47 named
 * powers under their section headers, nine lines a page —
 * a granted power bright with "[X] ", an ungranted one
 * dim with "[ ] ", a header dim — with PREV / BACK /
 * NEXT in the footer; a row tap toggles that power, a
 * header tap toggles nothing. A list row longer than the
 * list area steps down a size so it fits whole (step 305),
 * as do the detail's NAME / TITLE lines (step 306);
 * a status longer than status type holds steps
 * down a size to fit whole (step 270), clipping to its centred
 * prefix only at the scale-1 floor.
 */
fun renderGroupRolesPanelPixels(
    state: GroupRolesPanelState,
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

    if (state.mode == GroupRolesPanelMode.ROLE) {
        val role = state.role
        // Title, centred — the view, so one role never
        // reads as the list.
        drawTextCentred(
            pixels, width, height, "ROLE", titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )
        if (role != null) {
            // The details: NAME, TITLE, the DESCRIPTION
            // label, two wrapped description lines,
            // MEMBERS — six lines in the log's area.
            // The name is the grid's own text; the title
            // is the grid's own text, "-" when it gave
            // none; the description is the grid's own
            // text, wrapped whole and paged two lines
            // at a time under its label, filtered by
            // the standing query (step 246 — docs/M6-
            // ROLE-DESCRIPTION-FILTER.md; the view used
            // to cut at two lines with "...", inline
            // after the label, and the rest was
            // unreachable). A blank description reads
            // "-" on the label row unfiltered and draws
            // no lines below it; under a query it reads
            // NO MATCHES like any description with no
            // matching line. The label carries the
            // match counts "(m/t)" while a query stands
            // and the page "(p/n)" while the text
            // pages, fitted to the label space (step 335) left of
            // FILTER so counts never run under the
            // button. The member count is the grid's
            // number, on its own stable row.
            val (lx, ly) = intArrayOf(
                (GroupRolesDetailLayout.detailArea.x * width).toInt(),
                (GroupRolesDetailLayout.detailArea.y * height).toInt(),
            )
            val linePitch = pxScale(14, height) * 2
            val maxChars = roleDescriptionMaxChars(width, height)
            val descriptionWrapped = roleDescriptionLines(role.description, maxChars)
            val descriptionMatched = roleDescriptionFilter(
                descriptionWrapped, state.descriptionFilterQuery,
            )
            val descriptionPages = roleDescriptionPageCount(descriptionMatched)
            val descriptionLabel = roleDescriptionLabel(
                state.descriptionFilterQuery,
                descriptionMatched.size, descriptionWrapped.size,
                state.descriptionPage, descriptionPages,
            )
            val descriptionLabelSpanPx =
                (GroupRolesDetailLayout.descriptionFilterButton.x * width).toInt() - lx
            val descriptionLines = when {
                role.description.isBlank() &&
                    state.descriptionFilterQuery.isBlank() -> emptyList()
                state.descriptionFilterQuery.isNotBlank() &&
                    descriptionMatched.isEmpty() -> listOf("NO MATCHES")
                else -> roleDescriptionPageLines(descriptionMatched, state.descriptionPage)
            }
            val lines = listOf(
                "NAME: ${role.name}",
                "TITLE: ${role.title.ifBlank { "-" }}",
                (if (role.description.isBlank() &&
                    state.descriptionFilterQuery.isBlank()
                ) {
                    "$descriptionLabel -"
                } else {
                    descriptionLabel
                }),
            ) + descriptionLines.map { it.take(maxChars) } +
                List(GROUP_ROLE_DESCRIPTION_MAX_LINES - descriptionLines.size) { "" } +
                listOf("MEMBERS: ${role.memberCount}".take(maxChars))
            val detailWidth = (GroupRolesDetailLayout.detailArea.w * width).toInt()
            lines.forEachIndexed { i, line ->
                if (line.isEmpty()) return@forEachIndexed
                // NAME / TITLE fit whole (step 306): the
                // detail area holds only 77 chars at line
                // type at the default panel, while the
                // name and title are grid-supplied and
                // uncapped, so their tails clipped on
                // the very detail the wearer opened to
                // read them. Those two lines step down
                // via centredTextScale from base type 2,
                // capped at that scale's span, vertically
                // centred in the pitch; a line of 77 or
                // fewer draws exactly as before, and a
                // longer line clips only at the scale-1
                // floor (154 held). The description lines
                // and MEMBERS keep line type — the
                // description wraps whole.
                // The count label fits whole too (step
                // 335): the space left of FILTER holds
                // only 29 chars at line type at the
                // default panel, while the counts and
                // page on its tail run past that on a
                // long filtered text, so the page tail
                // clipped. It steps down over that span
                // the same way, whole to the 59-char
                // scale-1 floor; 29 or fewer draws
                // exactly as before.
                val scale = when {
                    i < 2 ->
                        centredTextScale(line, detailWidth, height, 2)
                    i == 2 ->
                        centredTextScale(line, descriptionLabelSpanPx, height, 2)
                    else -> lineScale
                }
                val shown = when {
                    i < 2 ->
                        line.take(centredTitleMaxChars(detailWidth, scale))
                    i == 2 -> line.take(
                        centredTitleMaxChars(descriptionLabelSpanPx, scale),
                    )
                    else -> line
                }
                val y = ly + i * linePitch + (linePitch - 7 * scale) / 2
                drawText(
                    pixels, width, height, shown,
                    scale, lx, y, VALUE_TEXT,
                )
            }
            // FILTER / PREV / NEXT — the label band's
            // buttons (step 246), drawn while a role
            // stands: FILTER lit while a query stands,
            // PREV / NEXT dimmed past either end of the
            // matched pages, the list footer's idiom.
            fun drawDescriptionButton(rect: PanelRect, label: String, lit: Boolean, dimmed: Boolean) {
                val (gx, gy, gw, gh) = intArrayOf(
                    (rect.x * width).toInt(), (rect.y * height).toInt(),
                    (rect.w * width).toInt(), (rect.h * height).toInt(),
                )
                val hovered = !dimmed &&
                    (state.hover?.let { rect.contains(it.u, it.v) } ?: false)
                val fill = when {
                    dimmed -> BUTTON_FILL_BUSY
                    lit || hovered -> BUTTON_FILL_HOVER
                    else -> BUTTON_FILL
                }
                fillRect(pixels, width, height, gx, gy, gw, gh, fill)
                if (hovered) {
                    drawRectOutline(pixels, width, height, gx, gy, gw, gh, pxScale(2, height), HOVER_OUTLINE)
                }
                val labelY = gy + (gh - 7 * valueScale) / 2
                drawTextCentred(pixels, width, height, label, valueScale, gx + gw / 2, labelY, BUTTON_TEXT)
            }
            val clampedDescriptionPage = state.descriptionPage.coerceIn(0, descriptionPages - 1)
            drawDescriptionButton(
                GroupRolesDetailLayout.descriptionFilterButton, "FILTER",
                lit = state.descriptionFilterQuery.isNotBlank(), dimmed = false,
            )
            drawDescriptionButton(
                GroupRolesDetailLayout.descriptionPrevButton, "PREV",
                lit = false, dimmed = clampedDescriptionPage <= 0,
            )
            drawDescriptionButton(
                GroupRolesDetailLayout.descriptionNextButton, "NEXT",
                lit = false, dimmed = clampedDescriptionPage >= descriptionPages - 1,
            )
            // RENAME / DELETE (M6, step 73): the halved row
            // in the free band between the details and POWERS
            // — the friend view's ACCEPT / DECLINE halves.
            // Both draw dimmed for the Everyone role (the
            // zero UUID — the viewer source's own rule), so a
            // role that cannot be renamed or deleted reads as
            // inert before it is tapped; DELETE reads
            // "DELETE?" and lights while its arm is live for
            // this role, and RENAME lights while a rename
            // draft stands for it.
            fun drawEditButton(rect: PanelRect, label: String, lit: Boolean, dimmed: Boolean) {
                val (ex, ey, ew, eh) = intArrayOf(
                    (rect.x * width).toInt(),
                    (rect.y * height).toInt(),
                    (rect.w * width).toInt(),
                    (rect.h * height).toInt(),
                )
                val hovered = !dimmed && state.hover?.let { rect.contains(it.u, it.v) } ?: false
                val fill = when {
                    dimmed -> BUTTON_FILL_BUSY
                    lit -> BUTTON_FILL_HOVER
                    hovered -> BUTTON_FILL_HOVER
                    else -> BUTTON_FILL
                }
                fillRect(pixels, width, height, ex, ey, ew, eh, fill)
                if (hovered) {
                    drawRectOutline(pixels, width, height, ex, ey, ew, eh, pxScale(2, height), HOVER_OUTLINE)
                }
                val labelY = ey + (eh - 7 * valueScale) / 2
                drawTextCentred(pixels, width, height, label, valueScale, ex + ew / 2, labelY, BUTTON_TEXT)
            }
            drawEditButton(
                GroupRolesDetailLayout.renameButton, "RENAME",
                state.renameLit, state.roleIsEveryone,
            )
            drawEditButton(
                GroupRolesDetailLayout.deleteButton, state.deleteLabel,
                state.deleteLit, state.roleIsEveryone,
            )
            // DESCRIPTION / TITLE (M6, step 75): the second
            // halved row in the free band between the details
            // and POWERS — the RENAME / DELETE halves' shape.
            // Both draw dimmed for the Everyone role, so a
            // role that cannot be edited reads as inert before
            // it is tapped; each lights while a sendable draft
            // stands for it — the rename's honest affordance,
            // so a tap on an unlit button can only open the
            // keyboard, never send a refused edit.
            drawEditButton(
                GroupRolesDetailLayout.descriptionButton, "DESCRIPTION",
                state.descriptionLit, state.roleIsEveryone,
            )
            drawEditButton(
                GroupRolesDetailLayout.titleButton, "TITLE",
                state.titleLit, state.roleIsEveryone,
            )
            // POWERS: teal, full width in the free band
            // between the details and BACK — the teleport
            // HISTORY button's shape — badged with the
            // named-power count, so a role with no named
            // powers still reads as "POWERS (0)" and opens a
            // view that says so, never a missing button.
            val namedCount = namedPowerCount(role.powers)
            val (px, py, pw, ph) = intArrayOf(
                (GroupRolesDetailLayout.powersButton.x * width).toInt(),
                (GroupRolesDetailLayout.powersButton.y * height).toInt(),
                (GroupRolesDetailLayout.powersButton.w * width).toInt(),
                (GroupRolesDetailLayout.powersButton.h * height).toInt(),
            )
            val powersHovered = state.hover?.let { GroupRolesDetailLayout.powersButton.contains(it.u, it.v) } ?: false
            fillRect(pixels, width, height, px, py, pw, ph, if (powersHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
            if (powersHovered) {
                drawRectOutline(pixels, width, height, px, py, pw, ph, pxScale(2, height), HOVER_OUTLINE)
            }
            val powersLabel = "POWERS ($namedCount)"
            val powersY = py + (ph - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, powersLabel, valueScale, px + pw / 2, powersY, BUTTON_TEXT)
        }
        // BACK: teal, centred under the details.
        val (bx, by, bw, bh) = intArrayOf(
            (GroupRolesDetailLayout.backButton.x * width).toInt(),
            (GroupRolesDetailLayout.backButton.y * height).toInt(),
            (GroupRolesDetailLayout.backButton.w * width).toInt(),
            (GroupRolesDetailLayout.backButton.h * height).toInt(),
        )
        val backHovered = state.hover?.let { GroupRolesDetailLayout.backButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, bx, by, bw, bh, if (backHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (backHovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val backY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "BACK", valueScale, bx + bw / 2, backY, BUTTON_TEXT)
    } else if (state.mode == GroupRolesPanelMode.POWERS) {
        // Title, centred — with the named count and the
        // page, so a long list never reads as one page.
        val title = groupPowersTitle(namedPowerCount(state.role?.powers ?: 0L), state.powerPage, state.powerPageCount)
        val maxTitleChars = max(1, width / (6 * titleScale))
        drawTextCentred(
            pixels, width, height, title.take(maxTitleChars), titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )

        // The powers: one line each — a section header dim,
        // a granted power bright, the unknown-bits line dim
        // — or "NO POWERS GRANTED" when the mask grants
        // nothing at all. The rows open nothing: the view
        // is a read, so no row is a hit.
        val (lx, ly, lw, lh) = intArrayOf(
            (ImPanelLayout.threadArea.x * width).toInt(),
            (ImPanelLayout.threadArea.y * height).toInt(),
            (ImPanelLayout.threadArea.w * width).toInt(),
            (ImPanelLayout.threadArea.h * height).toInt(),
        )
        val linePitch = pxScale(14, height) * 2
        if (state.powerLines.isEmpty()) {
            drawTextCentred(
                pixels, width, height, "NO POWERS GRANTED", lineScale,
                lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
            )
        } else {
            val maxChars = max(1, lw / (6 * lineScale))
            val shown = state.powerLines.take(GROUP_POWERS_PANEL_VISIBLE_ROWS)
            shown.forEachIndexed { i, line ->
                val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
                when (line) {
                    is GroupPowerLine.Section -> drawText(
                        pixels, width, height, line.name.take(maxChars),
                        lineScale, lx, y, LABEL_TEXT,
                    )
                    is GroupPowerLine.Power -> drawText(
                        pixels, width, height, line.power.label.take(maxChars),
                        lineScale, lx, y, VALUE_TEXT,
                    )
                    is GroupPowerLine.Unknown -> drawText(
                        pixels, width, height, unknownPowerBitsLabel(line.bits).take(maxChars),
                        lineScale, lx, y, LABEL_TEXT,
                    )
                }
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
        // EDIT POWERS (M6, step 76): teal, full width in the
        // free band between the rows and the footer — the
        // CREATE ROLE button's shape, on the list layout's
        // whole band rect (step 222 split the band only on
        // the list) — so the wearer edits the role's
        // powers from the view that reads them. It is live
        // for the Everyone role too: the stock viewer's
        // role-properties panel leaves the abilities
        // editable for Everyone, so the button never dims
        // for it — a tap there opens the editor, never a
        // refusal.
        val (ex, ey, ew, eh) = intArrayOf(
            (GroupRolesPanelLayout.bandButton.x * width).toInt(),
            (GroupRolesPanelLayout.bandButton.y * height).toInt(),
            (GroupRolesPanelLayout.bandButton.w * width).toInt(),
            (GroupRolesPanelLayout.bandButton.h * height).toInt(),
        )
        val editHovered = state.hover?.let { GroupRolesPanelLayout.bandButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, ex, ey, ew, eh, if (editHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (editHovered) {
            drawRectOutline(pixels, width, height, ex, ey, ew, eh, pxScale(2, height), HOVER_OUTLINE)
        }
        val editY = ey + (eh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "EDIT POWERS", valueScale, ex + ew / 2, editY, BUTTON_TEXT)

        drawFooterButton(GroupRolesPanelLayout.prevButton, "PREV", state.powerPage <= 0)
        drawFooterButton(GroupRolesPanelLayout.backButton, "BACK", false)
        drawFooterButton(GroupRolesPanelLayout.nextButton, "NEXT", state.powerPage >= state.powerPageCount - 1)
    } else if (state.mode == GroupRolesPanelMode.POWERS_EDIT) {
        // Title, centred — with the named count and the
        // page, so a long list never reads as one page.
        val title = groupPowersTitle(namedPowerCount(state.editPowersMask), state.editPowersPage, state.editPowersPageCount)
        val maxTitleChars = max(1, width / (6 * titleScale))
        drawTextCentred(
            pixels, width, height, title.take(maxTitleChars), titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )

        // The powers: one line each — a section header dim,
        // a granted power bright with "[X] ", an ungranted
        // one dim with "[ ] ". A row tap toggles that power;
        // a header tap toggles nothing — the create picker's
        // shape, seeded from the role's current mask instead
        // of zero, so the wearer edits what the role already
        // holds rather than building a mask from nothing.
        val (lx, ly, lw, lh) = intArrayOf(
            (ImPanelLayout.threadArea.x * width).toInt(),
            (ImPanelLayout.threadArea.y * height).toInt(),
            (ImPanelLayout.threadArea.w * width).toInt(),
            (ImPanelLayout.threadArea.h * height).toInt(),
        )
        val linePitch = pxScale(14, height) * 2
        val maxChars = max(1, lw / (6 * lineScale))
        val shown = state.editPowersLines.take(GROUP_POWERS_PANEL_VISIBLE_ROWS)
        shown.forEachIndexed { i, line ->
            val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
            when (line) {
                is GroupPowerLine.Section -> drawText(
                    pixels, width, height, line.name.take(maxChars),
                    lineScale, lx, y, LABEL_TEXT,
                )
                is GroupPowerLine.Power -> {
                    val granted = (state.editPowersMask and line.power.bit) != 0L
                    val mark = if (granted) "[X] " else "[ ] "
                    drawText(
                        pixels, width, height, (mark + line.power.label).take(maxChars),
                        lineScale, lx, y, if (granted) VALUE_TEXT else LABEL_TEXT,
                    )
                }
                is GroupPowerLine.Unknown -> drawText(
                    pixels, width, height, unknownPowerBitsLabel(line.bits).take(maxChars),
                    lineScale, lx, y, LABEL_TEXT,
                )
            }
        }

        // APPLY: teal, full width in the free band between
        // the rows and the footer — the CREATE ROLE button's
        // shape, on the list layout's whole band rect
        // (step 222 split the band only on the list) — lit
        // exactly while the draft differs from the role's
        // mask, dimmed otherwise, so a tap on an unlit APPLY
        // can only say why, never send a no-op edit.
        val (ax, ay, aw, ah) = intArrayOf(
            (GroupRolesPanelLayout.bandButton.x * width).toInt(),
            (GroupRolesPanelLayout.bandButton.y * height).toInt(),
            (GroupRolesPanelLayout.bandButton.w * width).toInt(),
            (GroupRolesPanelLayout.bandButton.h * height).toInt(),
        )
        val applyHovered = state.editPowersLit && state.hover?.let { GroupRolesPanelLayout.bandButton.contains(it.u, it.v) } ?: false
        val applyFill = when {
            !state.editPowersLit -> BUTTON_FILL_BUSY
            state.editPowersLit -> BUTTON_FILL_HOVER
            applyHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, ax, ay, aw, ah, applyFill)
        if (applyHovered) {
            drawRectOutline(pixels, width, height, ax, ay, aw, ah, pxScale(2, height), HOVER_OUTLINE)
        }
        val applyY = ay + (ah - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "APPLY", valueScale, ax + aw / 2, applyY, BUTTON_TEXT)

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
        drawFooterButton(GroupRolesPanelLayout.prevButton, "PREV", state.editPowersPage <= 0)
        drawFooterButton(GroupRolesPanelLayout.backButton, "BACK", false)
        drawFooterButton(GroupRolesPanelLayout.nextButton, "NEXT", state.editPowersPage >= state.editPowersPageCount - 1)
    } else if (state.mode == GroupRolesPanelMode.CREATE) {
        // Title, centred.
        val maxTitleChars = max(1, width / (6 * titleScale))
        drawTextCentred(
            pixels, width, height, "CREATE ROLE".take(maxTitleChars), titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )

        // The name box: the draft, windowed to the cursor,
        // with the caret — or the hint while empty, so the
        // wearer can see the box is for typing. The chat
        // composer's shape.
        fun drawFieldBox(rect: PanelRect, draft: String, cursor: Int, hint: String) {
            val (bx, by, bw, bh) = intArrayOf(
                (rect.x * width).toInt(),
                (rect.y * height).toInt(),
                (rect.w * width).toInt(),
                (rect.h * height).toInt(),
            )
            val hovered = state.hover?.let { rect.contains(it.u, it.v) } ?: false
            fillRect(pixels, width, height, bx, by, bw, bh, if (hovered) BOX_FILL_HOVER else BOX_FILL)
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(1, height), BOX_BORDER)
            if (hovered) {
                drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
            }
            val padding = max(2, (8 * width + 512) / 1024)
            val valueY = by + (bh - 7 * valueScale) / 2
            val maxChars = max(0, (bw - 2 * padding) / (6 * valueScale))
            val clampedCursor = cursor.coerceIn(0, draft.length)
            val windowStart = if (maxChars > 0) max(0, clampedCursor - maxChars + 1) else 0
            val shownDraft = draft.substring(
                windowStart, minOf(draft.length, windowStart + maxChars),
            )
            if (shownDraft.isNotEmpty()) {
                drawText(pixels, width, height, shownDraft.uppercase(), valueScale, bx + padding, valueY, VALUE_TEXT)
            } else {
                drawText(pixels, width, height, hint, valueScale, bx + padding, valueY, LABEL_TEXT)
            }
            // The caret: a vertical bar at the cursor's slot.
            val caretX = bx + padding + (clampedCursor - windowStart) * 6 * valueScale
            fillRect(pixels, width, height, caretX, valueY, max(2, valueScale), 7 * valueScale, VALUE_TEXT)
        }
        drawFieldBox(
            GroupRolesCreateLayout.nameBox, state.createName, state.createCursor,
            "ROLE NAME - TAP TO TYPE",
        )

        // POWERS (n): teal, full width under the name box,
        // badged with the named count — the teleport HISTORY
        // button's shape — so a role with no picked powers
        // still reads as "POWERS (0)" and opens a picker
        // that says so, never a missing button.
        val namedCount = namedPowerCount(state.createPowersMask)
        val (px, py, pw, ph) = intArrayOf(
            (GroupRolesCreateLayout.powersButton.x * width).toInt(),
            (GroupRolesCreateLayout.powersButton.y * height).toInt(),
            (GroupRolesCreateLayout.powersButton.w * width).toInt(),
            (GroupRolesCreateLayout.powersButton.h * height).toInt(),
        )
        val powersHovered = state.hover?.let { GroupRolesCreateLayout.powersButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, px, py, pw, ph, if (powersHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (powersHovered) {
            drawRectOutline(pixels, width, height, px, py, pw, ph, pxScale(2, height), HOVER_OUTLINE)
        }
        val powersLabel = "POWERS ($namedCount)"
        val powersY = py + (ph - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, powersLabel, valueScale, px + pw / 2, powersY, BUTTON_TEXT)

        // The preview: one dim line naming the role to
        // create — or the hint while the name is blank, so
        // an empty composer reads as empty, never as a role
        // with no name.
        val preview = if (state.createName.isBlank()) {
            "NAME THE ROLE, PICK ITS POWERS"
        } else {
            val plural = if (namedCount == 1) "" else "S"
            "ROLE '${state.createName}' - $namedCount POWER$plural"
        }
        val (vx, vy, vw) = intArrayOf(
            (GroupRolesCreateLayout.previewArea.x * width).toInt(),
            (GroupRolesCreateLayout.previewArea.y * height).toInt(),
            (GroupRolesCreateLayout.previewArea.w * width).toInt(),
        )
        // The preview fits whole (step 331): the
        // preview area holds only 77 chars at line
        // type at the default panel, while the typed
        // role name may run to ROLE_NAME_MAX_LENGTH
        // (254 bytes) and the picked-power count
        // rides after it, so a long name lost its
        // tail -- and the count with it -- on the
        // line that says what CREATE will make. The
        // preview steps down via centredTextScale
        // from base type 2 over the 928 px preview
        // span, capped at that scale's span,
        // vertically centred in the pitch; a preview
        // of 77 or fewer (the blank-name hint
        // included) draws exactly as before, and a
        // longer one clips only at the scale-1 floor
        // (154 held), as the membership rows do
        // (step 330).
        val previewScale = centredTextScale(preview, vw, height, 2)
        val previewY = vy + (pxScale(14, height) * 2 - 7 * previewScale) / 2
        drawText(
            pixels, width, height,
            preview.take(centredTitleMaxChars(vw, previewScale)),
            previewScale, vx, previewY, LABEL_TEXT,
        )

        // CREATE / BACK — the offer detail's answer row.
        // CREATE is teal and lit exactly while a sendable
        // draft stands, dimmed otherwise; BACK is teal.
        fun drawAnswerButton(rect: PanelRect, label: String, lit: Boolean, dimmed: Boolean) {
            val (ax, ay, aw, ah) = intArrayOf(
                (rect.x * width).toInt(),
                (rect.y * height).toInt(),
                (rect.w * width).toInt(),
                (rect.h * height).toInt(),
            )
            val hovered = !dimmed && state.hover?.let { rect.contains(it.u, it.v) } ?: false
            val fill = when {
                dimmed -> BUTTON_FILL_BUSY
                lit -> BUTTON_FILL_HOVER
                hovered -> BUTTON_FILL_HOVER
                else -> BUTTON_FILL
            }
            fillRect(pixels, width, height, ax, ay, aw, ah, fill)
            if (hovered) {
                drawRectOutline(pixels, width, height, ax, ay, aw, ah, pxScale(2, height), HOVER_OUTLINE)
            }
            val labelY = ay + (ah - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, label, valueScale, ax + aw / 2, labelY, BUTTON_TEXT)
        }
        drawAnswerButton(
            GroupRolesCreateLayout.createButton, "CREATE",
            state.createLit, !state.createLit,
        )
        drawAnswerButton(
            GroupRolesCreateLayout.backButton, "BACK", false, false,
        )
    } else if (state.mode == GroupRolesPanelMode.PICK) {
        // Title, centred — with the named count and the
        // page, so a long list never reads as one page.
        val title = groupPowersTitle(namedPowerCount(state.createPowersMask), state.pickPage, state.pickPageCount)
        val maxTitleChars = max(1, width / (6 * titleScale))
        drawTextCentred(
            pixels, width, height, title.take(maxTitleChars), titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )

        // The powers: one line each — a section header dim,
        // a granted power bright with "[X] ", an ungranted
        // one dim with "[ ] ". A row tap toggles that power;
        // a header tap toggles nothing.
        val (lx, ly, lw, lh) = intArrayOf(
            (ImPanelLayout.threadArea.x * width).toInt(),
            (ImPanelLayout.threadArea.y * height).toInt(),
            (ImPanelLayout.threadArea.w * width).toInt(),
            (ImPanelLayout.threadArea.h * height).toInt(),
        )
        val linePitch = pxScale(14, height) * 2
        val maxChars = max(1, lw / (6 * lineScale))
        val shown = state.pickLines.take(GROUP_POWERS_PANEL_VISIBLE_ROWS)
        shown.forEachIndexed { i, line ->
            val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
            when (line) {
                is GroupPowerLine.Section -> drawText(
                    pixels, width, height, line.name.take(maxChars),
                    lineScale, lx, y, LABEL_TEXT,
                )
                is GroupPowerLine.Power -> {
                    val granted = (state.createPowersMask and line.power.bit) != 0L
                    val mark = if (granted) "[X] " else "[ ] "
                    drawText(
                        pixels, width, height, (mark + line.power.label).take(maxChars),
                        lineScale, lx, y, if (granted) VALUE_TEXT else LABEL_TEXT,
                    )
                }
                is GroupPowerLine.Unknown -> drawText(
                    pixels, width, height, unknownPowerBitsLabel(line.bits).take(maxChars),
                    lineScale, lx, y, LABEL_TEXT,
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
        drawFooterButton(GroupRolesPanelLayout.prevButton, "PREV", state.pickPage <= 0)
        drawFooterButton(GroupRolesPanelLayout.backButton, "BACK", false)
        drawFooterButton(GroupRolesPanelLayout.nextButton, "NEXT", state.pickPage >= state.pickPageCount - 1)
    } else {
        // Title, centred — with the count and the page, so a
        // partial list never reads as the whole group.
        val title = rolesTitle(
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

        // The roles: one row each, by name — or "LOADING..."
        // while the reply is still on its way, "NO ROLES
        // YET" when the reply landed empty.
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
        } else if (state.roles.isEmpty()) {
            drawTextCentred(
                pixels, width, height,
                if (state.filterQuery.isNotBlank() && state.listedCount > 0) "NO MATCHES"
                else "NO ROLES YET",
                lineScale,
                lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
            )
        } else {
            val shown = state.roles.take(GROUP_ROLES_PANEL_VISIBLE_ROWS)
            shown.forEachIndexed { i, role ->
                val row = role.rowLine()
                // A long row fits whole (step 305): the list
                // holds only 77 chars at line type at the
                // default panel, while a row — the role
                // name and title, both grid-supplied and
                // uncapped, plus " (<count>)" — runs well
                // past that, so the title tail and the
                // member count clipped on the very list
                // the wearer picks from. The row steps down
                // via centredTextScale from base type 2,
                // capped at that scale's span, vertically
                // centred in its pitch; a row of 77 or fewer
                // draws exactly as before, and a longer row
                // clips only at the scale-1 floor (154 held).
                val rowScale = centredTextScale(row, lw, height, 2)
                val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
                // Every row draws bright: every row opens a
                // detail, so none of them is inert.
                drawText(
                    pixels, width, height,
                    row.take(centredTitleMaxChars(lw, rowScale)),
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
        drawFooterButton(GroupRolesPanelLayout.prevButton, "PREV", state.page <= 0)
        drawFooterButton(GroupRolesPanelLayout.backButton, "BACK", false)
        drawFooterButton(GroupRolesPanelLayout.nextButton, "NEXT", state.page >= state.pageCount - 1)

        // FILTER (M6, step 222): the left half of the
        // band, lit while a query stands, so the wearer
        // sees it without reading the status line; a
        // hovered button wears the hover fill + outline.
        // It draws only on the list: the detail, powers,
        // composer, picker and powers editor have none.
        val (fx, fy, fw, fh) = intArrayOf(
            (GroupRolesPanelLayout.filterButton.x * width).toInt(),
            (GroupRolesPanelLayout.filterButton.y * height).toInt(),
            (GroupRolesPanelLayout.filterButton.w * width).toInt(),
            (GroupRolesPanelLayout.filterButton.h * height).toInt(),
        )
        val filterHovered = state.hover?.let { GroupRolesPanelLayout.filterButton.contains(it.u, it.v) } ?: false
        fillRect(
            pixels, width, height, fx, fy, fw, fh,
            if (state.filterQuery.isNotBlank() || filterHovered) BUTTON_FILL_HOVER else BUTTON_FILL,
        )
        if (filterHovered) {
            drawRectOutline(pixels, width, height, fx, fy, fw, fh, pxScale(2, height), HOVER_OUTLINE)
        }
        val filterY = fy + (fh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "FILTER", valueScale, fx + fw / 2, filterY, BUTTON_TEXT)

        // CREATE ROLE (M6, step 74): teal while a role can
        // be created, dimmed while the list is still loading
        // or the group already holds ten roles — the count
        // is the grid's reported total, never the listed
        // slice, so a partial list still counts whole.
        val canCreate = state.hasList &&
            (state.totalCount ?: state.listedCount) < GROUP_MAX_ROLES
        val (cx, cy, cw, ch) = intArrayOf(
            (GroupRolesPanelLayout.createButton.x * width).toInt(),
            (GroupRolesPanelLayout.createButton.y * height).toInt(),
            (GroupRolesPanelLayout.createButton.w * width).toInt(),
            (GroupRolesPanelLayout.createButton.h * height).toInt(),
        )
        val createHovered = canCreate && state.hover?.let { GroupRolesPanelLayout.createButton.contains(it.u, it.v) } ?: false
        val createFill = when {
            !canCreate -> BUTTON_FILL_BUSY
            createHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, cx, cy, cw, ch, createFill)
        if (createHovered) {
            drawRectOutline(pixels, width, height, cx, cy, cw, ch, pxScale(2, height), HOVER_OUTLINE)
        }
        val createY = cy + (ch - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "CREATE ROLE", valueScale, cx + cw / 2, createY, BUTTON_TEXT)
    }

    // The status line, centred at the bottom — red when it is an error.
    // A long status steps down a size so it fits whole
    // (step 270): the delete confirm and the rename /
    // create / delete confirmations carry the role's
    // name, up to 254 bytes, far past the 85 chars status
    // type holds at the default panel, and clipping to
    // the centred prefix lost the name's tail — exactly
    // what a confirm exists to show. There is no free
    // row under the status to wrap onto, so the smaller
    // glyphs centre vertically in the old line height; a
    // short status draws exactly as before. A status
    // longer than even scale 1 holds (170 at the default
    // panel) still clips to its prefix at the draw.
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
