package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 29 — the script dialog view
 * (docs/M6-SCRIPT-DIALOG.md).
 *
 * Pure Kotlin, no Android imports: the dialog queue step 29's
 * model built ([VrScriptDialogs]) becomes something the
 * wearer can read and answer while in-world. The panel is the
 * same quad swapchain, the same panel geometry, the same laser
 * + trigger-click pointer as the form, the keyboard, the
 * capture view, the chat view and the rest — no native change
 * rides this step.
 *
 * The view: the object the dialog comes from, its message,
 * and the answer — a three-column grid of the dialog's
 * buttons (twelve at most, llDialog's cap), or, for a textbox
 * dialog, the chat view's composer + SEND on the dialog's
 * channel. IGNORE (top-right) dismisses the dialog in both
 * shapes — dismissing sends nothing, the viewer's ignore
 * path — and the next queued dialog shows in its place, or
 * the panel falls back to whatever view was open before the
 * dialog arrived. The layout is the single source of truth
 * for both the pixels and the hit test, the same discipline
 * as the form, the keyboard and the capture view:
 * [ScriptDialogPanelLayout] owns the rects in panel
 * fractions, the rasterizer draws them, and
 * [ScriptDialogPanelLayout.hitAt] maps a click's UV to the
 * hit — so the drawn view and the clickable view can never
 * drift.
 *
 * The message wraps to the panel's width ([wrapDialogMessage])
 * instead of clipping to a prefix: a script's prompt is the
 * thing being answered, so its tail matters. A button dialog
 * shows the first five message lines (the grid below them
 * needs the room); a textbox dialog shows the first eight
 * (its composer is one row, not a grid). A button dialog's
 * longer tail scrolls (M6 step 137,
 * docs/M6-DIALOG-MESSAGE-SCROLL.md): UP / DOWN buttons in
 * the message area's right gutter page the visible lines
 * through the wrapped message, so the whole message reads
 * without the grid moving. A textbox dialog pages the same
 * way now (M6 step 249, docs/M6-TEXTBOX-DIALOG-FILTER.md):
 * 512 bytes at full width fits eight lines only while the
 * script sends no short lines — explicit breaks (a list, a
 * menu) ran past eight and the rest was unreachable.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many message lines a button dialog shows — the grid below needs the room. */
const val SCRIPT_DIALOG_BUTTON_MESSAGE_LINES: Int = 5

/** How many message lines a textbox dialog shows — its composer is one row, not a grid. */
const val SCRIPT_DIALOG_TEXT_MESSAGE_LINES: Int = 8

/** The longest dialog-message-filter query the keyboard takes (step 243 — docs/M6-DIALOG-FILTER.md): the readers' cap. */
const val DIALOG_FILTER_MAX_LENGTH: Int = 63

/**
 * The wrapped message lines narrowed to [query] (step
 * 243): a button dialog's message pages five wrapped
 * lines at a time (step 137), and finding a line in a
 * 512-byte prompt meant paging through all of it. This
 * is the notecard/script readers' filter (steps
 * 238/239) over the lines this panel draws. A blank
 * query is the identity — every wrapped line, order
 * untouched. Otherwise the query is trimmed and
 * matched case-insensitively as a substring of each
 * displayed wrapped line alone, never concatenated, so
 * a phrase split across a wrap boundary does not match
 * — the displayed-row rule the other filters keep. The
 * object/owner FROM line, the button labels, the
 * channel and the object id are not message lines,
 * never haystacks. A textbox dialog filters the same
 * way since step 249 (its composer draft is a different
 * field and never a haystack either). Purely local: no
 * wire, the answer buttons / SEND untouched.
 */
fun dialogMessageFilter(lines: List<String>, query: String): List<String> {
    val needle = query.trim()
    if (needle.isEmpty()) return lines
    return lines.filter { it.contains(needle, ignoreCase = true) }
}

/** What a tap on the FILTER button means (step 243). */
sealed interface DialogFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : DialogFilterTap
    /** A query stands — the tap clears it, the readers' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : DialogFilterTap
}

/**
 * One FILTER tap, gated (step 243): with no query
 * standing the keyboard opens (draft blank); with one
 * standing the tap clears it and the whole message
 * returns. DONE on the keyboard with a blank draft
 * clears the same way ([dialogFilterApply]).
 */
fun dialogFilterTap(query: String): DialogFilterTap =
    if (query.isBlank()) DialogFilterTap.OpenKeyboard
    else DialogFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 243): the
 * draft trimmed, capped at [DIALOG_FILTER_MAX_LENGTH]
 * — a blank draft applies blank, which is the clear.
 */
fun dialogFilterApply(draft: String): String =
    draft.trim().take(DIALOG_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 243) —
 * the query and the match count against the whole
 * wrapped message; a blank query (the clear) reads
 * empty.
 */
fun dialogFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * How many message lines one page shows for [entry] —
 * five for a button dialog (the grid below needs the
 * room), eight for a textbox dialog (its composer is
 * one row, step 249). The one page-size definition the
 * renderer, the hit test's caller and the activity's
 * clamp share, so counted pages are drawn pages.
 */
fun dialogMessagePageSize(entry: ScriptDialogEntry): Int =
    if (entry.isTextBox) SCRIPT_DIALOG_TEXT_MESSAGE_LINES
    else SCRIPT_DIALOG_BUTTON_MESSAGE_LINES

/**
 * How many pages a dialog's wrapped message runs to, at
 * [pageSize] lines a page (five by default, the button
 * dialog's) — at least one, so a short message is one
 * page and never a scroll.
 */
fun dialogMessagePageCount(
    wrapped: List<String>,
    pageSize: Int = SCRIPT_DIALOG_BUTTON_MESSAGE_LINES,
): Int {
    val size = max(1, pageSize)
    return max(1, (wrapped.size + size - 1) / size)
}

/**
 * The wrapped lines the page shows — [pageSize] lines
 * (five by default), clamped to the first / last page,
 * so a stale page past the end still reads the tail
 * instead of an empty panel.
 */
fun dialogMessagePageLines(
    wrapped: List<String>,
    page: Int,
    pageSize: Int = SCRIPT_DIALOG_BUTTON_MESSAGE_LINES,
): List<String> {
    val size = max(1, pageSize)
    val pages = dialogMessagePageCount(wrapped, size)
    val p = page.coerceIn(0, pages - 1)
    return wrapped.drop(p * size).take(size)
}

/** One page up — a no-op on the first page (the titles picker's rule). */
fun dialogMessagePageUp(page: Int): Int = max(0, page - 1)

/** One page down — a no-op on the last page (the titles picker's rule). */
fun dialogMessagePageDown(page: Int, pageCount: Int): Int = minOf(max(1, pageCount) - 1, page + 1)

/**
 * The dialog's title, with the page when there is more
 * than one — so a long message never reads as one page
 * (the titles picker's idiom). The page clamps, so a stale
 * page past the end still reads the last page, never a
 * page that does not exist.
 */
fun dialogMessageTitle(page: Int, pageCount: Int): String {
    val pages = max(1, pageCount)
    return if (pages > 1) "SCRIPT DIALOG (${page.coerceIn(0, pages - 1) + 1}/$pages)" else "SCRIPT DIALOG"
}

/**
 * The dialog's title while a filter stands (step 243):
 * the match counts "(m/t)" first, then the page
 * "(p/n)" when the matches run past one page — the
 * readers' title shape. Unfiltered callers keep
 * [dialogMessageTitle] above, unchanged.
 */
fun dialogFilterTitle(matched: Int, total: Int, page: Int, pageCount: Int): String {
    val pages = max(1, pageCount)
    val base = "SCRIPT DIALOG ($matched/$total)"
    return if (pages > 1) "$base (${page.coerceIn(0, pages - 1) + 1}/$pages)" else base
}

/**
 * The message's wrapped lines for one dialog at this panel
 * size — the full-width wrap first; when it runs past the
 * lines one page leaves room for (five button, eight
 * textbox since step 249), the wrap narrows by the scroll
 * gutter and re-wraps, so no text ever runs under the
 * UP / DOWN buttons. Narrowing can only add lines, never
 * remove them, so a message that fits one page at full
 * width never pages. The wrap never changes under a
 * filter query: it is a function of the message alone.
 */
fun dialogMessageWrapped(entry: ScriptDialogEntry, width: Int, height: Int): List<String> {
    val lineScale = pxScale(2, height)
    val fullChars = max(
        1,
        (ScriptDialogPanelLayout.messageArea.w * width).toInt() / (6 * lineScale),
    )
    val full = wrapDialogMessage(entry.message, fullChars)
    if (full.size <= dialogMessagePageSize(entry)) return full
    val narrowChars = max(
        1,
        ((ScriptDialogPanelLayout.scrollUpButton.x - ScriptDialogPanelLayout.messageArea.x) * width).toInt() / (6 * lineScale),
    )
    return wrapDialogMessage(entry.message, narrowChars)
}

/**
 * How many message pages a dialog has at this panel size —
 * one while the message fits its page (five lines button,
 * eight textbox), more when it runs past (step 249). The
 * single source of truth for the hit test and the
 * activity's page clamp, so the drawn page and the
 * clickable page can never disagree.
 */
fun dialogMessagePages(entry: ScriptDialogEntry, width: Int, height: Int): Int =
    dialogMessagePageCount(
        dialogMessageWrapped(entry, width, height),
        dialogMessagePageSize(entry),
    )

/**
 * One snapshot of the script dialog view, as the panel draws
 * it. [entry] is the queued dialog the panel shows (the
 * queue's current, or null when the queue cleared under it —
 * the activity falls back, never a dead view). [draft] is the
 * textbox dialog's unsent text and [cursor] its caret (0 is
 * before the first character, [draft].length is after the
 * last; out of range clamps in the rasterizer) — ignored for
 * a button dialog, which has no composer. [messagePage] is
 * the dialog's message page (M6 step 137, textbox step
 * 249) — which page of the wrapped message shows.
 * [hover] is the loop
 * thread's live hover. [status] is the one-line confirmation
 * / refusal shown at the bottom.
 */
data class ScriptDialogPanelState(
    val entry: ScriptDialogEntry? = null,
    val draft: String = "",
    val cursor: Int = 0,
    val messagePage: Int = 0,
    /**
     * The message filter query standing (step 243 —
     * docs/M6-DIALOG-FILTER.md; textbox dialogs step
     * 249): blank is no filter.
     */
    val filterQuery: String = "",
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
) {
    /**
     * The unsent textbox draft, the typed filter query
     * and the status (which can embed that query) never
     * ride a toString (M6 step 503); the entry stands
     * redacted through its own override.
     */
    override fun toString(): String =
        "ScriptDialogPanelState(entry=$entry, " +
            "draft=<redacted>, cursor=$cursor, " +
            "messagePage=$messagePage, " +
            "filterQuery=<redacted>, hover=$hover, " +
            "status=<redacted>, statusError=$statusError)"
}

/** One hit of the script dialog view — a button, the textbox composer, SEND, or IGNORE. */
sealed interface ScriptDialogPanelHit {
    /** A tap on the [index]-th button, in wire order — answers the dialog with it. */
    data class Button(val index: Int) : ScriptDialogPanelHit
    /** A tap on the textbox composer — opens the VR keyboard on the dialog draft. */
    object Composer : ScriptDialogPanelHit
    /** Sends the textbox draft on the dialog's channel (a blank draft sends "true"). */
    object Send : ScriptDialogPanelHit
    /** Dismisses the dialog — sends nothing, shows the next queued dialog or falls back. */
    object Ignore : ScriptDialogPanelHit
    /**
     * Pages the dialog's message one page up (M6 step
     * 137, docs/M6-DIALOG-MESSAGE-SCROLL.md) — a no-op on
     * the first page.
     */
    object ScrollUp : ScriptDialogPanelHit
    /**
     * Pages the dialog's message one page down (M6 step
     * 137) — a no-op on the last page.
     */
    object ScrollDown : ScriptDialogPanelHit
    /**
     * Mutes the dialog's object (M6 step 35, docs/M6-MUTE.md):
     * the object joins this login's mute set, its queued
     * dialogs drop, and the grid records the mute — future
     * dialogs from it never enqueue.
     */
    object Mute : ScriptDialogPanelHit
    /**
     * FILTER — narrows a dialog's message to
     * the wrapped lines matching a typed query (step
     * 243), or clears the standing query. Sends
     * nothing; the buttons answer exactly as before.
     */
    object Filter : ScriptDialogPanelHit
}

/**
 * The script dialog view's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests. The
 * panel is 1024×512 by default (VrPanelGeometry.DEFAULT); the
 * fractions are the 1024×512 pixel layout (title at y 20, the
 * FROM line at y 48, the message at y 76..300, the button grid
 * at y 232..448, the textbox composer + SEND at y 320..372,
 * IGNORE top-right at y 12..44, the status line at y 478), so
 * the layout survives any panel size. The composer + SEND are
 * the chat view's rects ([ChatPanelLayout.composerBox] /
 * [ChatPanelLayout.sendButton]) — one composer shape, so the
 * two can never drift.
 */
object ScriptDialogPanelLayout {
    /** The FROM line — one line at 14 px type, the object + owner. */
    val fromArea = PanelRect(0.0469f, 0.0938f, 0.9062f, 0.0547f)
    /** The message lines' area — eight lines at 28 px pitch, 14 px type. */
    val messageArea = PanelRect(0.0469f, 0.1484f, 0.9062f, 0.4375f)
    /** IGNORE — top-right, clear of the centred title; dismisses the dialog, sends nothing. */
    val ignoreButton = PanelRect(0.8594f, 0.0234f, 0.1172f, 0.0625f)
    /**
     * FILTER — top-left, IGNORE's mirror rect (step
     * 243): the top row's left end is free (the title
     * centres, MUTE/IGNORE hold the right), so the
     * button sits clear of the title, the FROM line
     * below it and the message. Both dialog shapes
     * since step 249.
     */
    val filterButton = PanelRect(0.0469f, 0.0234f, 0.1172f, 0.0625f)
    /**
     * MUTE — top row, left of IGNORE, the same size; mutes
     * the dialog's object (M6 step 35, docs/M6-MUTE.md).
     * The question view wears the same rect, so the wearer's
     * hand finds the mute in the same place on both views.
     */
    val muteButton = PanelRect(0.7344f, 0.0234f, 0.1172f, 0.0625f)
    /**
     * UP — the message scroll's up button (M6 step 137,
     * docs/M6-DIALOG-MESSAGE-SCROLL.md): in the message
     * area's right gutter, beside the first two visible
     * lines, 72×48 px at the default size — the grid
     * cells' height, the tap-target floor. Drawn only
     * while a dialog's message runs past one page.
     */
    val scrollUpButton = PanelRect(0.8828f, 0.1484f, 0.0703f, 0.0938f)
    /**
     * DOWN — the message scroll's down button (M6 step 137):
     * in the same gutter, beside the last two visible lines,
     * the same size as UP. Drawn only while the message
     * scrolls.
     */
    val scrollDownButton = PanelRect(0.8828f, 0.3047f, 0.0703f, 0.0938f)

    /** One button cell of the three-column grid — twelve cells, row-major. */
    fun buttonRect(index: Int): PanelRect? {
        if (index < 0 || index >= SCRIPT_DIALOG_MAX_BUTTONS) return null
        val col = index % 3
        val row = index / 3
        val x = 0.0469f + col * 0.3056f
        val y = 0.4531f + row * 0.1094f
        return PanelRect(x, y, 0.2940f, 0.0938f)
    }

    /**
     * The dialog hit at a click's UV, or null when the click
     * lands on no hit (title, message, gaps, status line).
     * [messagePages] is the dialog's page count at
     * this panel size ([dialogMessagePages]) — the scroll
     * buttons exist only while the message runs past one
     * page, so a tap in the gutter on a short message is no
     * hit, never a scroll. IGNORE wins over everything — the
     * rects do not overlap, so the order is only a guard. A
     * cell past the dialog's buttons is no hit: an empty cell
     * is not a button. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float, entry: ScriptDialogEntry, messagePages: Int = 1): ScriptDialogPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (muteButton.contains(u, v)) return ScriptDialogPanelHit.Mute
        if (ignoreButton.contains(u, v)) return ScriptDialogPanelHit.Ignore
        if (filterButton.contains(u, v)) return ScriptDialogPanelHit.Filter
        if (messagePages > 1) {
            if (scrollUpButton.contains(u, v)) return ScriptDialogPanelHit.ScrollUp
            if (scrollDownButton.contains(u, v)) return ScriptDialogPanelHit.ScrollDown
        }
        if (entry.isTextBox) {
            if (ChatPanelLayout.composerBox.contains(u, v)) return ScriptDialogPanelHit.Composer
            if (ChatPanelLayout.sendButton.contains(u, v)) return ScriptDialogPanelHit.Send
            return null
        }
        for (index in entry.buttons.indices) {
            val rect = buttonRect(index) ?: continue
            if (rect.contains(u, v)) return ScriptDialogPanelHit.Button(index)
        }
        return null
    }
}

/**
 * Renders the script dialog view into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard, the
 * capture view, the chat view, the IM view, the group view
 * and the offer view, so the upload swizzles R↔B for a BGRA
 * runtime exactly like the copy does. [width] / [height] must
 * be positive (a programming error throws); any size works —
 * the layout is fractional, the font scales with the height.
 *
 * The title names the view ("SCRIPT DIALOG", with the page
 * while a dialog's message runs past one page); the
 * FROM line names the object (plus its owner when the grid
 * sent one); the message wraps to the panel's width — five
 * lines a page for a button dialog, eight for a textbox —
 * and a longer tail pages through UP / DOWN in the
 * message area's right gutter (M6 step 137, textbox step
 * 249), so the whole message reads without the grid or
 * composer moving; a long FROM line fits whole at a
 * stepped-down scale (step 309), clipping only at the
 * scale-1 floor; a blank
 * message reads "—", never an empty panel. A button dialog draws its
 * buttons in the three-column grid, teal with a hover outline,
 * the label as the script wrote it; an empty cell draws
 * nothing, so a one-button dialog shows one button. A textbox
 * dialog draws the chat view's composer (the draft windowed
 * to the cursor, with the caret, "TAP TO TYPE" while empty)
 * and SEND — teal even while the draft is blank, because a
 * blank draft sends "true" (a real answer, not nothing). A
 * long status fits whole at a stepped-down scale (step 318),
 * clipping only at the scale-1 floor.
 * With no dialog queued the view draws its empty hint, so an
 * empty queue reads as empty, never as a broken panel.
 */
fun renderScriptDialogPanelPixels(
    state: ScriptDialogPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    val pixels = panelPixelBuffer(width, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred — with the page while a dialog's
    // message runs past one page (M6 step 137, textbox
    // step 249), so a long message never reads as one page.
    val titleEntry = state.entry
    val titleWrapped = if (titleEntry == null) emptyList()
        else dialogMessageWrapped(titleEntry, width, height)
    val titleMatched = dialogMessageFilter(titleWrapped, state.filterQuery)
    val titlePages = if (titleEntry == null) 1
        else dialogMessagePageCount(titleMatched, dialogMessagePageSize(titleEntry))
    val title = when {
        titleEntry == null -> "SCRIPT DIALOG"
        state.filterQuery.isNotBlank() -> dialogFilterTitle(
            titleMatched.size, titleWrapped.size, state.messagePage, titlePages,
        )
        else -> dialogMessageTitle(state.messagePage, titlePages)
    }
    // The title fits whole (step 337): the match
    // counts and page on its tail are unbounded (a
    // long grid message wraps to as many lines as
    // it likes), so the bare title ran off both
    // panel edges at fixed title type. It steps
    // down via panelTitleScale, clipping only at
    // the scale-1 floor; a short title draws
    // exactly as before.
    val fittedTitleScale = panelTitleScale(title, width, height)
    drawTextCentred(
        pixels, width, height,
        title.take(panelTitleMaxChars(width, fittedTitleScale)),
        fittedTitleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // IGNORE: teal, top-right — dismisses the dialog, sends nothing.
    val (ix, iy, iw, ih) = intArrayOf(
        (ScriptDialogPanelLayout.ignoreButton.x * width).toInt(),
        (ScriptDialogPanelLayout.ignoreButton.y * height).toInt(),
        (ScriptDialogPanelLayout.ignoreButton.w * width).toInt(),
        (ScriptDialogPanelLayout.ignoreButton.h * height).toInt(),
    )
    val ignoreHovered = state.hover?.let { ScriptDialogPanelLayout.ignoreButton.contains(it.u, it.v) } ?: false
    fillRect(pixels, width, height, ix, iy, iw, ih, if (ignoreHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
    if (ignoreHovered) {
        drawRectOutline(pixels, width, height, ix, iy, iw, ih, pxScale(2, height), HOVER_OUTLINE)
    }
    val ignoreY = iy + (ih - 7 * lineScale) / 2
    drawTextCentred(pixels, width, height, "IGNORE", lineScale, ix + iw / 2, ignoreY, BUTTON_TEXT)

    // MUTE: teal, top row left of IGNORE — mutes the
    // dialog's object (M6 step 35, docs/M6-MUTE.md).
    val (mx0, my0, mw0, mh0) = intArrayOf(
        (ScriptDialogPanelLayout.muteButton.x * width).toInt(),
        (ScriptDialogPanelLayout.muteButton.y * height).toInt(),
        (ScriptDialogPanelLayout.muteButton.w * width).toInt(),
        (ScriptDialogPanelLayout.muteButton.h * height).toInt(),
    )
    val muteHovered = state.hover?.let { ScriptDialogPanelLayout.muteButton.contains(it.u, it.v) } ?: false
    fillRect(pixels, width, height, mx0, my0, mw0, mh0, if (muteHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
    if (muteHovered) {
        drawRectOutline(pixels, width, height, mx0, my0, mw0, mh0, pxScale(2, height), HOVER_OUTLINE)
    }
    val muteY = my0 + (mh0 - 7 * lineScale) / 2
    drawTextCentred(pixels, width, height, "MUTE", lineScale, mx0 + mw0 / 2, muteY, BUTTON_TEXT)

    // FILTER: teal, top-left — narrows a dialog's
    // message (step 243, textbox step 249), lit while
    // a query stands.
    if (state.entry != null) {
        val (gx, gy, gw, gh) = intArrayOf(
            (ScriptDialogPanelLayout.filterButton.x * width).toInt(),
            (ScriptDialogPanelLayout.filterButton.y * height).toInt(),
            (ScriptDialogPanelLayout.filterButton.w * width).toInt(),
            (ScriptDialogPanelLayout.filterButton.h * height).toInt(),
        )
        val filterHovered = state.hover?.let { ScriptDialogPanelLayout.filterButton.contains(it.u, it.v) } ?: false
        val filterLit = state.filterQuery.isNotBlank()
        fillRect(
            pixels, width, height, gx, gy, gw, gh,
            if (filterLit || filterHovered) BUTTON_FILL_HOVER else BUTTON_FILL,
        )
        if (filterHovered) {
            drawRectOutline(pixels, width, height, gx, gy, gw, gh, pxScale(2, height), HOVER_OUTLINE)
        }
        val filterY = gy + (gh - 7 * lineScale) / 2
        drawTextCentred(pixels, width, height, "FILTER", lineScale, gx + gw / 2, filterY, BUTTON_TEXT)
    }

    val entry = state.entry
    if (entry == null) {
        drawTextCentred(
            pixels, width, height, "NO DIALOGS WAITING", lineScale,
            width / 2, (0.30f * height).toInt(), LABEL_TEXT,
        )
    } else {
        // FROM: the object, plus its owner when the grid sent
        // one — the grid's own words, never an invented name.
        val (fx, fy, fw) = intArrayOf(
            (ScriptDialogPanelLayout.fromArea.x * width).toInt(),
            (ScriptDialogPanelLayout.fromArea.y * height).toInt(),
            (ScriptDialogPanelLayout.fromArea.w * width).toInt(),
        )
        val from = buildString {
            append("FROM: ${entry.objectName.ifBlank { "Object" }}")
            if (entry.ownerName.isNotBlank()) append(" — ${entry.ownerName}")
        }
        // FROM fits whole (step 309): the FROM area
        // holds only 77 chars at line type at the
        // default panel, while the object / owner
        // names are grid-supplied and uncapped, so
        // their tail clipped on the very view the
        // wearer answers from. The line steps down
        // via centredTextScale from base type 2,
        // capped at that scale's span, vertically
        // centred in the line's glyph box (fy is the
        // glyph top, not a pitch top, so a line of
        // 77 or fewer draws exactly as before); a
        // longer line clips only at the scale-1
        // floor (154 held). The message wraps whole
        // and is untouched.
        val fromScale = centredTextScale(from, fw, height, 2)
        val fromY = fy + (7 * lineScale - 7 * fromScale) / 2
        drawText(
            pixels, width, height,
            from.take(centredTitleMaxChars(fw, fromScale)),
            fromScale, fx, fromY, VALUE_TEXT,
        )

        // The message, wrapped to the panel's width — five
        // lines a page under the grid, eight under the
        // composer. A longer tail pages (M6 step 137,
        // textbox step 249): the wrap narrows by the scroll
        // gutter when it runs past one page, and the page
        // shows its lines — so the whole message reads
        // without the grid or composer moving.
        val (mx, my) = intArrayOf(
            (ScriptDialogPanelLayout.messageArea.x * width).toInt(),
            (ScriptDialogPanelLayout.messageArea.y * height).toInt(),
        )
        val wrapped = dialogMessageWrapped(entry, width, height)
        // The filter narrows the wrapped lines (step
        // 243); the wrap itself never changes under a
        // query, so a line reads exactly as drawn
        // unfiltered. Pages count the matches.
        val matched = dialogMessageFilter(wrapped, state.filterQuery)
        val pageSize = dialogMessagePageSize(entry)
        val pages = dialogMessagePageCount(matched, pageSize)
        val shown = dialogMessagePageLines(matched, state.messagePage, pageSize)
        val linePitch = pxScale(14, height) * 2
        val shownOrDash = when {
            // NO MATCHES only while a query stands over
            // a message with lines to match; a blank
            // message keeps its dash.
            state.filterQuery.isNotBlank() &&
                matched.isEmpty() && wrapped.any { it.isNotEmpty() } -> listOf("NO MATCHES")
            shown.isEmpty() || shown.all { it.isEmpty() } -> listOf("—")
            else -> shown
        }
        shownOrDash.forEachIndexed { i, line ->
            val y = my + i * linePitch + (linePitch - 7 * lineScale) / 2
            drawText(pixels, width, height, line, lineScale, mx, y, VALUE_TEXT)
        }

        // UP / DOWN — the message scroll (M6 step 137): only
        // while a dialog's message runs past one page.
        // A button past its end draws dimmed (BUTTON_FILL_BUSY,
        // the offer view's dimmed-button idiom); a hovered live
        // button wears the hover fill + outline.
        fun drawScrollButton(rect: PanelRect, label: String, dimmed: Boolean) {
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
            val labelY = by + (bh - 7 * lineScale) / 2
            drawTextCentred(pixels, width, height, label, lineScale, bx + bw / 2, labelY, BUTTON_TEXT)
        }
        if (pages > 1) {
            drawScrollButton(ScriptDialogPanelLayout.scrollUpButton, "UP", state.messagePage <= 0)
            drawScrollButton(ScriptDialogPanelLayout.scrollDownButton, "DOWN", state.messagePage >= pages - 1)
        }

        if (entry.isTextBox) {
            // The composer box: the draft, windowed to the
            // cursor, with the caret — the chat view's shape,
            // so the two can never drift. SEND is teal even
            // while the draft is blank: a blank draft sends
            // "true", a real answer, not nothing.
            val (cx, cy, cw, ch) = intArrayOf(
                (ChatPanelLayout.composerBox.x * width).toInt(),
                (ChatPanelLayout.composerBox.y * height).toInt(),
                (ChatPanelLayout.composerBox.w * width).toInt(),
                (ChatPanelLayout.composerBox.h * height).toInt(),
            )
            val composerHovered = state.hover?.let { ChatPanelLayout.composerBox.contains(it.u, it.v) } ?: false
            fillRect(pixels, width, height, cx, cy, cw, ch, if (composerHovered) BOX_FILL_HOVER else BOX_FILL)
            drawRectOutline(pixels, width, height, cx, cy, cw, ch, pxScale(1, height), BOX_BORDER)
            if (composerHovered) {
                drawRectOutline(pixels, width, height, cx, cy, cw, ch, pxScale(2, height), HOVER_OUTLINE)
            }
            val padding = max(2, (8 * width + 512) / 1024)
            val valueY = cy + (ch - 7 * valueScale) / 2
            val maxChars = max(0, (cw - 2 * padding) / (6 * valueScale))
            val cursor = state.cursor.coerceIn(0, state.draft.length)
            val windowStart = if (maxChars > 0) max(0, cursor - maxChars + 1) else 0
            val shownDraft = state.draft.substring(
                windowStart, minOf(state.draft.length, windowStart + maxChars),
            )
            if (shownDraft.isNotEmpty()) {
                drawText(pixels, width, height, shownDraft.uppercase(), valueScale, cx + padding, valueY, VALUE_TEXT)
            } else {
                drawText(pixels, width, height, "TAP TO TYPE", valueScale, cx + padding, valueY, LABEL_TEXT)
            }
            val caretX = cx + padding + (cursor - windowStart) * 6 * valueScale
            fillRect(pixels, width, height, caretX, valueY, max(2, valueScale), 7 * valueScale, VALUE_TEXT)

            val (sx, sy, sw, sh) = intArrayOf(
                (ChatPanelLayout.sendButton.x * width).toInt(),
                (ChatPanelLayout.sendButton.y * height).toInt(),
                (ChatPanelLayout.sendButton.w * width).toInt(),
                (ChatPanelLayout.sendButton.h * height).toInt(),
            )
            val sendHovered = state.hover?.let { ChatPanelLayout.sendButton.contains(it.u, it.v) } ?: false
            fillRect(pixels, width, height, sx, sy, sw, sh, if (sendHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
            if (sendHovered) {
                drawRectOutline(pixels, width, height, sx, sy, sw, sh, pxScale(2, height), HOVER_OUTLINE)
            }
            val sendY = sy + (sh - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, "SEND", valueScale, sx + sw / 2, sendY, BUTTON_TEXT)
        } else {
            // The button grid: one teal button per label, in
            // wire order, row-major — an empty cell draws
            // nothing, so a one-button dialog shows one
            // button. A label fits whole (step 339): the
            // cell holds only 25 chars at line type at the
            // default panel, and while llDialog caps its
            // own labels at 24 bytes, the wire label is a
            // Variable 1 string the queue never truncates,
            // so a longer grid label clipped to the cell's
            // prefix and two buttons sharing that prefix
            // read identical on the view the wearer answers
            // from. The label steps down via
            // centredTextScale from base type 2 over the
            // cell width, capped at that scale's span,
            // vertically centred in the cell; a label of
            // 25 or fewer draws exactly as before, and a
            // longer one clips only at the scale-1 floor
            // (50 held).
            entry.buttons.forEachIndexed { index, label ->
                val rect = ScriptDialogPanelLayout.buttonRect(index) ?: return@forEachIndexed
                val (bx, by, bw, bh) = intArrayOf(
                    (rect.x * width).toInt(),
                    (rect.y * height).toInt(),
                    (rect.w * width).toInt(),
                    (rect.h * height).toInt(),
                )
                val hovered = state.hover?.let { rect.contains(it.u, it.v) } ?: false
                fillRect(pixels, width, height, bx, by, bw, bh, if (hovered) BUTTON_FILL_HOVER else BUTTON_FILL)
                if (hovered) {
                    drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
                }
                val labelScale = centredTextScale(label, bw, height, 2)
                val labelY = by + (bh - 7 * labelScale) / 2
                drawTextCentred(
                    pixels, width, height,
                    label.take(centredTitleMaxChars(bw, labelScale)),
                    labelScale, bx + bw / 2, labelY, BUTTON_TEXT,
                )
            }
        }
    }

    // The status line, centred at the bottom — red when it is an error.
    // It fits whole (step 318): the status embeds
    // uncapped text (FILTER quotes the query,
    // ANSWERED names the button label, MUTED names
    // the object), while status type holds only 85
    // chars at the default panel, so the tail
    // clipped. The line steps down via
    // centredTextScale from base type 2 over the
    // full panel width, capped at that scale's span,
    // vertically centred on the status row; a line
    // of 85 or fewer draws exactly as before, and a
    // longer line clips only at the scale-1 floor
    // (170 held), as the keyboard status already
    // does (step 317).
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
