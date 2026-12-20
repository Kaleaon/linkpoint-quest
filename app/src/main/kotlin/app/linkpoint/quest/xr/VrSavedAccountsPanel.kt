package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 165 — the saved-accounts picker view
 * (docs/M6-SAVED-ACCOUNTS.md).
 *
 * Pure Kotlin, no Android imports: the login form's ACCOUNTS
 * button opens this picker — the same quad panel, the same
 * list layout, the same laser + trigger-click pointer as the
 * teleport-history picker — and the wearer picks an account
 * they already logged in as: tapping a row fills the form
 * with that account's grid + avatar name and returns to the
 * form view, where LOG IN sends it; BACK returns to the form
 * view without filling anything in. The row never logs in
 * by itself — the wearer sees the filled form first and
 * sends it, so a mistap costs a BACK, not a login.
 *
 * The list is the shell's saved accounts ([LoginPrefill]),
 * newest first — the first row is always the last login,
 * the same pair the form opens on — over the list layout's
 * rows, so no PREV / NEXT walk them: five accounts fit the
 * nine rows with room, and the footer carries BACK alone.
 * An empty list reads "NO SAVED ACCOUNTS YET" — the wearer
 * has not logged in successfully yet — which is a different
 * state from a list that exists, and the wearer can tell
 * which one they are in.
 *
 * FORGET (M6 step 166, docs/M6-SAVED-ACCOUNTS-FORGET.md)
 * arms the forget arm: a row tap then marks the account
 * pending — " (FORGET?)" on the row, "TAP AGAIN TO FORGET
 * <name>" on the status line — and a second tap on the
 * same account forgets it. The status line, blank in step
 * 165, now carries the arm: the pending confirmation, the
 * armed hint, and the "FORGOT <name>" confirmation.
 *
 * FILTER (M6 step 258, docs/M6-SAVED-ACCOUNTS-FILTER.md)
 * narrows the rows by their displayed text — the last
 * list with no filter (the group powers views and the
 * script-question pick stay passed over): a row clips to
 * the list area, so a long name hides its own grid tail,
 * and the query finds the account by that tail anyway.
 * Five accounts still fit the nine rows, so there is no
 * page to walk; the matches drive the rows alone.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * One snapshot of the accounts picker, as the panel draws
 * it. [accounts] is the saved list, newest first; [hover]
 * is the loop thread's live hover; [forget] is the forget
 * arm (M6 step 166) — whether FORGET is latched and which
 * account waits for its confirming second tap; [status] is
 * the one-line confirmation / refusal shown at the bottom —
 * the arm's "TAP AGAIN TO FORGET <name>" / "FORGOT <name>"
 * / "FORGET ARMED — TAP AN ACCOUNT", blank while the picker
 * is idle — kept so the renderer shares its shape with the
 * other list panels.
 */
data class SavedAccountsPanelState(
    val accounts: List<LoginPrefill> = emptyList(),
    val hover: LoginFormHover? = null,
    val forget: SavedAccountsForget = SavedAccountsForget.EMPTY,
    val status: String = "",
    val statusError: Boolean = false,
    /**
     * The standing filter query (step 258) — blank is no
     * filter. Non-blank, [accounts] is the
     * [matchedCount] matches against the [totalCount]
     * saved accounts, FILTER draws lit, the title
     * carries "(m/t)", and an empty match reads "NO
     * MATCHES", never "NO SAVED ACCOUNTS YET".
     */
    val filterQuery: String = "",
    /** The matches' count (step 258) — [accounts] holds them all; the whole list unfiltered. */
    val matchedCount: Int = accounts.size,
    /** The saved list's whole count (step 258), for the title's "(m/t)". */
    val totalCount: Int = accounts.size,
) {
    // The saved accounts, status and typed
    // filter query never ride a toString
    // (M6 step 511).
    override fun toString(): String =
        "SavedAccountsPanelState(" +
            "accounts=<redacted:${accounts.size}>, " +
            "hover=$hover, forget=$forget, " +
            "status=<redacted>, statusError=$statusError, " +
            "filterQuery=<redacted>, " +
            "matchedCount=$matchedCount, " +
            "totalCount=$totalCount)"
}

/** One hit of the accounts picker — an account row (by visible index), FILTER, FORGET, or BACK. */
sealed interface SavedAccountsHit {
    /** A tap on the [index]-th visible account row — fills the form with that account. */
    data class AccountRow(val index: Int) : SavedAccountsHit
    /** FILTER — opens the filter keyboard, or clears a standing query (M6 step 258). */
    object Filter : SavedAccountsHit
    /** FORGET — latches (or drops) the forget arm (M6 step 166). */
    object Forget : SavedAccountsHit
    /** BACK — closes the picker back to the login form. */
    object Back : SavedAccountsHit
}

/**
 * The picker's hit test — the teleport-history picker's
 * layout, shared by design: the same 1024×512 panel, the
 * same rows at 28 px pitch, the same BACK rect, so the
 * lists can never drift. The hit type is the picker's own
 * ([SavedAccountsHit]) so the activity's `when` reads as
 * accounts, not history.
 */
object SavedAccountsPanelLayout {
    /** BACK — the list layout's own BACK, centred under the rows. */
    val backButton = ImPanelLayout.backButton

    /**
     * FORGET — bottom row, right of BACK, the inventory
     * DELETE button's slot (M6 step 166,
     * docs/M6-SAVED-ACCOUNTS-FORGET.md): latches the
     * forget arm. The bottom row's right half was free —
     * BACK sits centred — so the button takes the free
     * slot without moving anything the wearer's hand
     * already knows, and the hand finds it where the
     * inventory view's DELETE already lives.
     */
    val forgetButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)

    /**
     * FILTER — the list layout's own FILTER rect, the
     * left third of the free band between the rows and
     * the footer (M6 step 258): the band was empty on
     * this picker (five accounts fit the nine rows, so
     * no PREV / NEXT ever drew there), so the button
     * sits where the other lists' FILTER already
     * lives, lit while a query stands. The band's
     * other thirds stay empty — no page to walk.
     */
    val filterButton = ImPanelLayout.filterButton

    /**
     * The picker hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). A
     * non-finite UV is no hit, never a crash. FORGET wins
     * over a row — the rects do not overlap, but the
     * button is checked first so a footer tap is never
     * read as a row.
     */
    fun hitAt(u: Float, v: Float): SavedAccountsHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (filterButton.contains(u, v)) return SavedAccountsHit.Filter
        if (forgetButton.contains(u, v)) return SavedAccountsHit.Forget
        if (backButton.contains(u, v)) return SavedAccountsHit.Back
        val row = ImPanelLayout.rowAt(u, v) ?: return null
        return SavedAccountsHit.AccountRow(row)
    }
}

/**
 * One account row's text: the saved label, plus
 * " (FORGET?)" while the forget arm (M6 step 166) holds
 * this account pending — the row's own confirm, so the
 * wearer sees which account the second tap would forget.
 * The pending match is by account identity — the grid
 * exactly, the name case-insensitively — never by row
 * index.
 */
fun savedAccountRowLabel(account: LoginPrefill, forget: SavedAccountsForget): String {
    val pending = forget.pending
    val isPending = pending != null && pending.grid == account.grid &&
        pending.username.equals(account.username, ignoreCase = true)
    return savedAccountLabel(account) + if (isPending) " (FORGET?)" else ""
}

/** The longest saved-accounts-filter query the keyboard takes (step 258 — docs/M6-SAVED-ACCOUNTS-FILTER.md): the readers' cap. */
const val SAVED_ACCOUNTS_FILTER_MAX_LENGTH: Int = 63

/**
 * The saved accounts narrowed to [query] (step 258):
 * this picker was the last list with no filter — five
 * accounts fit the nine rows, but a row clips to the
 * list area, so a long avatar name hides the grid tail
 * of its own row and finding one account meant reading
 * clipped prefixes. A blank query is the identity —
 * the whole list, newest first, order untouched.
 * Otherwise the query is trimmed and matched
 * case-insensitively as a substring of each displayed
 * haystack alone, never concatenated: the avatar name,
 * the "@" the row shows, the grid, and — only while
 * the forget arm holds the account pending — "(FORGET?)",
 * so "forget" narrows to the account awaiting its
 * confirming tap. Nothing else is stored, so nothing
 * else can be a haystack; the password is never saved
 * and never matches. Order preserved. Purely local:
 * no wire, no re-read of the store, and an account
 * forgotten under a standing query leaves the matches
 * the same way.
 */
fun savedAccountsFilter(
    accounts: List<LoginPrefill>,
    query: String,
    forget: SavedAccountsForget = SavedAccountsForget.EMPTY,
): List<LoginPrefill> {
    val needle = query.trim()
    if (needle.isEmpty()) return accounts
    return accounts.filter { account ->
        val pending = forget.pending
        val isPending = pending != null && pending.grid == account.grid &&
            pending.username.equals(account.username, ignoreCase = true)
        account.username.contains(needle, ignoreCase = true) ||
            "@".contains(needle, ignoreCase = true) ||
            account.grid.contains(needle, ignoreCase = true) ||
            (isPending && "(FORGET?)".contains(needle, ignoreCase = true))
    }
}

/** What a tap on the picker's FILTER button means (step 258). */
sealed interface SavedAccountsFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : SavedAccountsFilterTap
    /** A query stands — the tap clears it, the readers' toggle shape. */
    object Clear : SavedAccountsFilterTap
}

/** One FILTER tap, gated (step 258) — blank DONE clears the same way ([savedAccountsFilterApply]). */
fun savedAccountsFilterTap(query: String): SavedAccountsFilterTap =
    if (query.isBlank()) SavedAccountsFilterTap.OpenKeyboard
    else SavedAccountsFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 258): the
 * draft trimmed, capped at
 * [SAVED_ACCOUNTS_FILTER_MAX_LENGTH] — a blank draft
 * applies blank, which is the clear.
 */
fun savedAccountsFilterApply(draft: String): String =
    draft.trim().take(SAVED_ACCOUNTS_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 258) —
 * the query and the match count against the whole
 * saved list; a blank query reads empty.
 */
fun savedAccountsFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * The picker's title (step 258): "SAVED ACCOUNTS"
 * plain, and while a query stands the matches against
 * the whole saved list — "(m/t)" — so a narrowed list
 * never reads as the whole record. No page follows:
 * five accounts fit the nine rows.
 */
fun savedAccountsTitle(matched: Int, total: Int, filterQuery: String = ""): String =
    if (filterQuery.isBlank()) "SAVED ACCOUNTS" else "SAVED ACCOUNTS ($matched/$total)"

/**
 * Renders the accounts picker into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard,
 * the capture view, the chat view, the IM view, the group
 * view, the offer view, the friend view, the inventory
 * view, the point picker, the landmark picker and the
 * history picker, so the upload swizzles R↔B for a BGRA
 * runtime exactly like the copy does. [width] / [height]
 * must be positive (a programming error throws); any size
 * works — the layout is fractional, the font scales with
 * the height.
 *
 * One row per account — the name + the grid, bright,
 * because every row fills the form when tapped — plus
 * " (FORGET?)" on the row the forget arm holds pending
 * (M6 step 166). The footer carries BACK + FORGET: five
 * accounts fit the nine rows, so there is no page to walk.
 * A row longer than the list area steps down a size so it
 * fits whole (step 304); a status longer than the panel
 * clips to its centred prefix.
 */
fun renderSavedAccountsPanelPixels(
    state: SavedAccountsPanelState,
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

    // Title, centred — "SAVED ACCOUNTS", plus "(m/t)"
    // while a filter query stands (step 258), clipped
    // to the panel like the status line, so a long
    // title never draws off the panel's edge.
    val title = savedAccountsTitle(state.matchedCount, state.totalCount, state.filterQuery)
    val maxTitleChars = max(1, width / (6 * titleScale))
    drawTextCentred(
        pixels, width, height, title.take(maxTitleChars), titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // The account rows: one row each, all bright — every
    // row fills the form when tapped. An empty list reads
    // "NO SAVED ACCOUNTS YET" — the wearer has not logged
    // in successfully yet — which is a different state from
    // a list that exists, and the wearer can tell which one
    // they are in.
    val (lx, ly, lw, lh) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    if (state.accounts.isEmpty()) {
        // NO MATCHES only while a query stands over a
        // saved list (step 258); an empty list keeps
        // NO SAVED ACCOUNTS YET, filtered or not
        // (step 343 — this hint and the role
        // picker's were the last two reading NO
        // MATCHES over a list with nothing to
        // match, where every sibling list gates on
        // its count).
        drawText(
            pixels, width, height,
            if (state.filterQuery.isNotBlank() && state.totalCount > 0) "NO MATCHES"
            else "NO SAVED ACCOUNTS YET",
            lineScale,
            lx, ly + (linePitch - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        state.accounts.take(SAVED_ACCOUNTS_CAP).forEachIndexed { i, account ->
            val row = savedAccountRowLabel(account, state.forget)
            // A long row fits whole (step 304): the list
            // holds only 77 chars at line type at the
            // default panel, while a row — the avatar
            // name as typed at login, uncapped, plus
            // " @ <grid>" and, pending, " (FORGET?)" —
            // runs well past that, so the grid tail (and
            // the forget mark) clipped on the very list
            // the wearer picks from. The row steps down
            // via centredTextScale from base type 2,
            // capped at that scale's span, vertically
            // centred in its pitch; a row of 77 or fewer
            // draws exactly as before, and a longer row
            // clips only at the scale-1 floor (154 held).
            val rowScale = centredTextScale(row, lw, height, 2)
            val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
            drawText(
                pixels, width, height,
                row.take(centredTitleMaxChars(lw, rowScale)),
                rowScale, lx, y, VALUE_TEXT,
            )
        }
    }

    // The footer: BACK alone in step 165, BACK + FORGET now
    // (M6 step 166) — FORGET right of BACK, the inventory
    // DELETE's slot, lit while the forget arm is latched.
    // A hovered button wears the hover fill + outline; a
    // latched FORGET wears the hover fill even unhovered,
    // so the wearer sees the arm is live.
    fun drawFooterButton(rect: PanelRect, label: String, lit: Boolean = false) {
        val (bx, by, bw, bh) = intArrayOf(
            (rect.x * width).toInt(),
            (rect.y * height).toInt(),
            (rect.w * width).toInt(),
            (rect.h * height).toInt(),
        )
        val hovered = state.hover?.let { rect.contains(it.u, it.v) } ?: false
        val fill = if (lit || hovered) BUTTON_FILL_HOVER else BUTTON_FILL
        fillRect(pixels, width, height, bx, by, bw, bh, fill)
        if (hovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val labelY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, label, valueScale, bx + bw / 2, labelY, BUTTON_TEXT)
    }
    // FILTER — the list layout's own rect, left third
    // of the free band between the rows and the footer
    // (step 258), lit while a query stands; the band's
    // other thirds stay empty (no page to walk).
    drawFooterButton(
        SavedAccountsPanelLayout.filterButton, "FILTER",
        lit = state.filterQuery.isNotBlank(),
    )
    drawFooterButton(SavedAccountsPanelLayout.backButton, "BACK")
    drawFooterButton(
        SavedAccountsPanelLayout.forgetButton, "FORGET",
        lit = state.forget.armed,
    )

    // The status line, centred at the bottom — red
    // when it is an error. It fits whole (step 326):
    // the filter status quotes the typed query (up to 63 chars) with the matched / total counts,
    // and the forget statuses name the account, while
    // status type holds only 85 chars at the default
    // panel, so a long query's counts tail clipped.
    // The line steps down via centredTextScale from
    // base type 2 over the full panel width, capped
    // at that scale's span, vertically centred on the
    // status row; a line of 85 or fewer draws exactly
    // as before, and a longer line clips only at the
    // scale-1 floor (170 held), as the group-search
    // status already does (step 325).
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
