package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 47 — the teleport-lure view + ACCEPT /
 * DECLINE buttons (docs/M6-TELEPORT-LURE.md).
 *
 * Pure Kotlin, no Android imports: the lure log step 47
 * built ([VrLureLog]) becomes something the wearer can read
 * and answer while in-world. The teleport view (step 19)
 * gains a LURES button — in the free band between its
 * action row and the cross-region hint — that opens the
 * lure list; a row opens that lure — its sender, message
 * and answer state, with ACCEPT and DECLINE side by side
 * and BACK under them — and the answer rides the region
 * connect's [RegionConnect.answerTeleportLure] path step 47
 * built. The panel is the same quad swapchain, the same
 * panel geometry, the same laser + trigger-click pointer as
 * the form, the keyboard, the capture view, the chat view,
 * the IM view, the group view and the offer view — no native
 * change rides this step.
 *
 * The list view reuses the IM thread list's layout
 * ([ImPanelLayout]: the lure rows at y 48..300, BACK at y
 * 392..436) and its row shape — one list shape, drawn four
 * times now, so the views can never drift. The lure view is
 * its own layout ([LureDetailLayout]): the details in the
 * log's area, ACCEPT and DECLINE on the composer row, BACK
 * on the form's button rect — the offer detail's shape, so
 * the detail views can never drift either.
 *
 * Answer state: opening a lure marks nothing — the lure is
 * only answered by tapping ACCEPT or DECLINE, and the
 * unanswered count ([VrLureLog.totalUnanswered]) clears
 * lure by lure as the answers land. An answered lure still
 * opens — the wearer can see what they answered — but its
 * buttons draw dimmed and are inert: the model refuses a
 * second answer ([VrLureLog.markAnswered] is a no-op on an
 * answered session) and the activity never sends one, so
 * answering twice can never teleport twice. A decline sends
 * no wire message (the flat viewer's rule — docs/M6
 * -TELEPORT-LURE.md), so a declined lure's buttons dim the
 * same frame the tap lands, with nothing to wait for. The
 * flat status line keeps naming the latest lure + the
 * unanswered count; the count clears as the wearer answers,
 * and the teleport view's LURES badge is the same count, so
 * the wearer sees it before opening the panel.
 *
 * MESSAGE FILTER (M6, step 247 — docs/M6-TELEPORT-
 * MESSAGE-FILTER.md): the detail used to cap the
 * lure's message at four wrapped lines with no
 * marker — a message with more wrapped lines
 * (explicit breaks, short lines) lost its tail
 * unreachable. Now it wraps whole under its label,
 * pages four lines at a time and filters by its
 * displayed wrapped lines, the role description's
 * shape (step 246); the request detail shares the
 * model ([teleportMessageLines] and friends,
 * defined here). The list filter above is a
 * separate query, and neither narrows the other's
 * view.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many lures the list shows — the newest ones, latest first. */
const val LURE_PANEL_VISIBLE_LURES: Int = 9

/**
 * The longest teleport-lure-filter query the keyboard
 * takes (step 217 — docs/M6-TELEPORT-LURE-FILTER.md):
 * the longest entry name, the group-invite filter's
 * cap.
 */
const val LURE_FILTER_MAX_LENGTH: Int = 63

/**
 * The teleport lures narrowed to [query] (step 217):
 * the log caps at twenty ([LURE_MAX_ENTRIES]) but
 * until this step only the first nine showed at all,
 * so lure ten onward could not be opened from VR. A
 * blank query is the identity — the whole list,
 * [listedLures]' order untouched. Otherwise the query
 * is trimmed and matched case-insensitively as a
 * substring of the sender's display name
 * ([TeleportLureEntry.fromName]) OR the lure message
 * ([TeleportLureEntry.text], blank when the grid sent
 * none — a blank message matches no non-blank query)
 * OR the answer-state word (PENDING / ACCEPTED /
 * DECLINED, the detail's STATUS word). Each haystack
 * is checked alone, never concatenated, so a query
 * cannot match across a boundary. The state words are
 * safe as substrings — none of PENDING / ACCEPTED /
 * DECLINED sits inside another, unlike the IM/group
 * lists' read/unread pair (steps 210/211). Order
 * preserved. Purely local: no wire, no re-fetch, and
 * a lure arriving under a standing query is narrowed
 * the same way.
 */
fun lureFilter(
    lures: List<TeleportLureEntry>,
    query: String,
): List<TeleportLureEntry> {
    val needle = query.trim()
    if (needle.isEmpty()) return lures
    return lures.filter { lure ->
        lure.fromName.contains(needle, ignoreCase = true) ||
            lure.text.contains(needle, ignoreCase = true) ||
            lure.answer.name.contains(needle, ignoreCase = true)
    }
}

/** What a tap on the FILTER button means (step 217). */
sealed interface LureFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : LureFilterTap
    /** A query stands — the tap clears it, the arms' toggle shape: a lit FILTER tapped again stands down. */
    object Clear : LureFilterTap
}

/**
 * One FILTER tap, gated (step 217): with no query
 * standing the keyboard opens (draft blank); with one
 * standing the tap clears it and the whole list
 * returns — the arms' toggle, so clearing never means
 * backspacing a query away. DONE on the keyboard with
 * a blank draft clears the same way
 * ([lureFilterApply]).
 */
fun lureFilterTap(query: String): LureFilterTap =
    if (query.isBlank()) LureFilterTap.OpenKeyboard else LureFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 217): the
 * draft trimmed, capped at [LURE_FILTER_MAX_LENGTH]
 * — a blank draft applies blank, which is the clear.
 */
fun lureFilterApply(draft: String): String =
    draft.trim().take(LURE_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step 217) —
 * the query and the match count against the whole
 * list; a blank query (the clear) reads empty.
 */
fun lureFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * How many pages a (filtered) lure list runs to
 * (step 217) — nine rows a page, at least one page
 * even when the list holds nobody, the group-invite
 * list's shape.
 */
fun lurePageCount(lures: List<TeleportLureEntry>): Int {
    val count = (lures.size + LURE_PANEL_VISIBLE_LURES - 1) / LURE_PANEL_VISIBLE_LURES
    return maxOf(count, 1)
}

/**
 * The lures on one page (step 217) — the page
 * clamped into range, so a stale page (a filter that
 * narrowed the list, an answer that dropped a row
 * out of a "pending" match) never reads past the
 * end.
 */
fun lurePageRows(lures: List<TeleportLureEntry>, page: Int): List<TeleportLureEntry> {
    val count = lurePageCount(lures)
    val clamped = page.coerceIn(0, count - 1)
    val from = clamped * LURE_PANEL_VISIBLE_LURES
    val to = minOf(from + LURE_PANEL_VISIBLE_LURES, lures.size)
    if (from >= lures.size) return emptyList()
    return lures.subList(from, to)
}

/** One page back (step 217) — a no-op on the first page. */
fun lurePageUp(page: Int): Int = (page - 1).coerceAtLeast(0)

/** One page forward (step 217) — a no-op on the last page. */
fun lurePageDown(page: Int, lureCount: Int): Int {
    val count = maxOf(
        1,
        (lureCount + LURE_PANEL_VISIBLE_LURES - 1) / LURE_PANEL_VISIBLE_LURES,
    )
    return (page + 1).coerceAtMost(count - 1)
}

/**
 * The lure list's title (step 217): "TELEPORT
 * LURES", with the count and the page when there is
 * more than one. Filtered, the count is matches
 * against the whole list — "TELEPORT LURES (3/20)"
 * — even at zero matches. The longest form,
 * "TELEPORT LURES (20/20) (3/3)", is 28 chars,
 * inside the 42-char title clip at 1024 wide.
 */
fun lureTitle(
    listedCount: Int,
    page: Int,
    pageCount: Int,
    filterQuery: String = "",
    totalCount: Int = listedCount,
): String {
    val count = when {
        filterQuery.isNotBlank() -> " ($listedCount/$totalCount)"
        listedCount > 0 -> " ($listedCount)"
        else -> ""
    }
    val paging = if (pageCount > 1) " (${page + 1}/$pageCount)" else ""
    return "TELEPORT LURES$count$paging"
}


/** How many wrapped message lines one detail page shows (step 247): the detail used to cap the message here with no marker and the rest was unreachable; now it pages whole, four lines a page, and filters. */
const val TELEPORT_MESSAGE_MAX_LINES: Int = 4

/**
 * The message wrapped for a teleport detail, whole
 * (step 247 — docs/M6-TELEPORT-MESSAGE-FILTER.md):
 * word-wrapped ([wrapDialogMessage]), no cap — the
 * panel pages it [TELEPORT_MESSAGE_MAX_LINES] lines
 * at a time under its label, so a message with more
 * than four wrapped lines (explicit breaks, short
 * lines) is readable to its end. A blank message
 * wraps to nothing — the panel draws "MESSAGE: -"
 * for it, unfiltered. Shared by the lure detail
 * and the request detail, whose messages are the
 * same shape.
 */
fun teleportMessageLines(text: String, maxChars: Int): List<String> =
    if (text.isBlank()) emptyList()
    else wrapDialogMessage(text, maxChars)

/**
 * How many characters one message line holds at
 * this panel size (step 247) — the one definition
 * the renderers draw with and the activity clamps /
 * counts with. The lure and request detail areas
 * are the same rect, so one width serves both.
 */
fun teleportMessageMaxChars(width: Int, height: Int): Int {
    val lineScale = pxScale(2, height)
    val lw = (LureDetailLayout.detailArea.w * width).toInt()
    return maxOf(1, lw / (6 * lineScale))
}

/** The longest teleport-message-filter query the keyboard takes (step 247): the readers' cap. */
const val TELEPORT_MESSAGE_FILTER_MAX_LENGTH: Int = 63

/**
 * The wrapped message lines narrowed to [query]
 * (step 247): the role-description filter (step
 * 246) over a teleport message. A blank query is
 * the identity — every wrapped line, order
 * untouched. Otherwise the query is trimmed and
 * matched case-insensitively as a substring of
 * each displayed wrapped line alone, never
 * concatenated, so a phrase split across a wrap
 * boundary does not match. The FROM / STATUS rows
 * are not message lines, never haystacks; the
 * sender and session ids never are either; the
 * wrap never changes under a query. Purely local:
 * no wire, no re-fetch.
 */
fun teleportMessageFilter(lines: List<String>, query: String): List<String> {
    val needle = query.trim()
    if (needle.isEmpty()) return lines
    return lines.filter { it.contains(needle, ignoreCase = true) }
}

/** What a tap on a detail's message FILTER button means (step 247). */
sealed interface TeleportMessageFilterTap {
    /** No query stands — open the keyboard for one. */
    object OpenKeyboard : TeleportMessageFilterTap
    /** A query stands — the tap clears it, the readers' toggle shape. */
    object Clear : TeleportMessageFilterTap
}

/** One FILTER tap, gated (step 247) — blank DONE clears the same way ([teleportMessageFilterApply]). */
fun teleportMessageFilterTap(query: String): TeleportMessageFilterTap =
    if (query.isBlank()) TeleportMessageFilterTap.OpenKeyboard
    else TeleportMessageFilterTap.Clear

/**
 * The query a keyboard DONE applies (step 247):
 * the draft trimmed, capped at
 * [TELEPORT_MESSAGE_FILTER_MAX_LENGTH] — a blank
 * draft applies blank, which is the clear.
 */
fun teleportMessageFilterApply(draft: String): String =
    draft.trim().take(TELEPORT_MESSAGE_FILTER_MAX_LENGTH)

/**
 * The status line when a filter applies (step
 * 247) — the query and the match count against
 * the whole wrapped message; a blank query reads
 * empty.
 */
fun teleportMessageFilterStatus(query: String, matched: Int, total: Int): String =
    if (query.isBlank()) "" else "FILTER \"$query\": $matched OF $total"

/**
 * How many pages a wrapped message runs to, at
 * [TELEPORT_MESSAGE_MAX_LINES] lines a page — at
 * least one, so a short message is one page.
 */
fun teleportMessagePageCount(lines: List<String>): Int =
    maxOf(1, (lines.size + TELEPORT_MESSAGE_MAX_LINES - 1) / TELEPORT_MESSAGE_MAX_LINES)

/** The message lines one page shows — clamped to the first / last page. */
fun teleportMessagePageLines(lines: List<String>, page: Int): List<String> {
    val pages = teleportMessagePageCount(lines)
    val p = page.coerceIn(0, pages - 1)
    return lines.drop(p * TELEPORT_MESSAGE_MAX_LINES).take(TELEPORT_MESSAGE_MAX_LINES)
}

/**
 * The MESSAGE label (step 247): "MESSAGE:" with
 * the match counts "(m/t)" first while a query
 * stands, then the message page "(p/n)" when the
 * text pages — the readers' title shape, on the
 * label row left of the FILTER button. A blank
 * message unfiltered is the renderer's dash,
 * never this label's.
 */
fun teleportMessageLabel(
    query: String,
    matched: Int,
    total: Int,
    page: Int,
    pageCount: Int,
): String {
    val pages = maxOf(1, pageCount)
    val counts = if (query.isNotBlank()) " ($matched/$total)" else ""
    val paging = if (pages > 1) " (${page.coerceIn(0, pages - 1) + 1}/$pages)" else ""
    return "MESSAGE:$counts$paging"
}

/** Which lure view the panel shows — the lure list, or one lure. */
enum class LurePanelMode {
    LIST,
    LURE,
}

/**
 * One snapshot of the lure view, as the panel draws it.
 * [mode] picks the view: LIST draws [lures] (the visible
 * slice of the log, latest first — [VrLureLog
 * .listedLures]); LURE draws [lure] (the open lure, or
 * null when the log cleared under it — the activity falls
 * back to the list) with its ACCEPT / DECLINE buttons.
 * [hover] is the loop thread's live hover. [status] is the
 * one-line confirmation / refusal shown at the bottom.
 */
data class LurePanelState(
    val mode: LurePanelMode,
    val lures: List<TeleportLureEntry> = emptyList(),
    val lure: TeleportLureEntry? = null,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /**
     * The teleport-lure filter query standing (step
     * 217 — docs/M6-TELEPORT-LURE-FILTER.md): blank is
     * no filter. Non-blank, [lures] / [listedCount]
     * are the matches, FILTER draws lit, the title
     * carries matches against [totalCount], and an
     * empty match reads "NO MATCHES", never "NO
     * LURES YET". List-only: the detail never passes
     * it.
     */
    val filterQuery: String = "",
    /** The matches' count (step 217) — [lures] is one page of them. */
    val listedCount: Int = lures.size,
    /** The whole list's count (step 217). */
    val totalCount: Int = listedCount,
    /** The list page shown (step 217). */
    val listPage: Int = 0,
    /** How many pages the (filtered) list runs to (step 217) — at least one. */
    val listPageCount: Int = 1,
    /**
     * The message filter query standing (step 247
     * — docs/M6-TELEPORT-MESSAGE-FILTER.md): blank
     * is no filter. One query for the open lure's
     * message — the activity clears it when the
     * detail closes or the lure changes, so it
     * never narrows another lure's text.
     * Detail-only: the list never passes it, and
     * it is not the list's [filterQuery] (step
     * 217).
     */
    val messageFilterQuery: String = "",
    /** The message page standing (step 247) — clamped in the renderer and written back by the activity. */
    val messagePage: Int = 0,
) {
    // The status can embed a typed query and both filter
    // queries are text the wearer typed: none of them ride
    // a toString (M6 step 505). The listed entries stand
    // as a count; the open entry redacts through its own
    // override.
    override fun toString(): String =
        "LurePanelState(mode=$mode, " +
            "lures=<redacted:${lures.size}>, " +
            "lure=$lure, hover=$hover, " +
            "status=<redacted>, " +
            "statusError=$statusError, " +
            "filterQuery=<redacted>, " +
            "listedCount=$listedCount, " +
            "totalCount=$totalCount, " +
            "listPage=$listPage, " +
            "listPageCount=$listPageCount, " +
            "messageFilterQuery=<redacted>, " +
            "messagePage=$messagePage)"
}

/** One hit of the lure list — a lure row (by visible index) or BACK. */
sealed interface LurePanelHit {
    /** A tap on the [index]-th visible lure row — opens that lure. */
    data class LureRow(val index: Int) : LurePanelHit
    /** BACK — returns to the teleport view. */
    object Back : LurePanelHit
}

/**
 * The lure list's hit test — the IM thread list's layout
 * ([ImPanelLayout]), shared by design: the same 1024×512
 * panel, the same nine rows at 28 px pitch, the same BACK
 * rect, so the lists can never drift. The hit type is the
 * lure's own ([LurePanelHit]) so the activity's `when`
 * reads as lures, not threads.
 */
object LurePanelLayout {
    /**
     * FILTER / PREV / NEXT — the free band between the
     * rows (ending y 0.586) and the footer (y 0.7656),
     * in thirds (step 217): the group-invite list's
     * geometry (y 0.625, h 0.1016, x 0.0469 / 0.3594 /
     * 0.6719, w 0.2812), clear of the rows above and of
     * BACK below — the lure footer holds BACK centred
     * and no SAVE, so the band is wholly free. The hit
     * test does NOT cover them ([hitAt] rides the
     * shared [ImPanelLayout.hitAt]) — the activity
     * checks these rects first, before [hitAt], on the
     * lure list only, the saveButton discipline.
     */
    val filterButton = PanelRect(0.0469f, 0.625f, 0.2812f, 0.1016f)
    val prevButton = PanelRect(0.3594f, 0.625f, 0.2812f, 0.1016f)
    val nextButton = PanelRect(0.6719f, 0.625f, 0.2812f, 0.1016f)

    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). BACK wins
     * over a row — the rects do not overlap, so the order is
     * only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): LurePanelHit? {
        return when (val hit = ImPanelLayout.hitAt(u, v)) {
            null -> null
            ImPanelHit.Back -> LurePanelHit.Back
            is ImPanelHit.ThreadRow -> LurePanelHit.LureRow(hit.index)
        }
    }
}

/** One hit of the lure detail — ACCEPT, DECLINE, BACK, FILTER, PREV or NEXT. */
sealed interface LureDetailHit {
    /** ACCEPT — answers the open lure yes (inert once answered). */
    object Accept : LureDetailHit
    /** DECLINE — answers the open lure no (inert once answered). */
    object Decline : LureDetailHit
    /** BACK — returns to the lure list. */
    object Back : LureDetailHit

    /**
     * FILTER — opens the keyboard for a message
     * query, or clears the standing one (step
     * 247): the role detail's FILTER (step 246) on
     * the MESSAGE label band, narrowing the open
     * lure's wrapped message lines. It draws only
     * while a lure stands, and the hit lands only
     * then too.
     */
    object Filter : LureDetailHit

    /** PREV — one message page back (a no-op on the first page, step 247). */
    object Prev : LureDetailHit

    /** NEXT — one message page forward (a no-op on the last page, step 247). */
    object Next : LureDetailHit
}

/**
 * The lure detail's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests. The
 * panel is 1024×512 by default (VrPanelGeometry.DEFAULT); the
 * fractions are the 1024×512 pixel layout (the details at y
 * 48..300 — the chat log's area — ACCEPT / DECLINE at y
 * 320..372, the composer's row, BACK at y 392..436, the
 * form's button rect, the status line at y 478), so the
 * layout survives any panel size. ACCEPT / DECLINE are the
 * offer detail's rects ([OfferDetailLayout.acceptButton] /
 * [OfferDetailLayout.declineButton]) — one two-answer shape,
 * so the two can never drift.
 */
object LureDetailLayout {
    /** The lure details' area — the chat log's area, 14 px type. */
    val detailArea = OfferDetailLayout.detailArea
    /** ACCEPT — left half of the composer row (the offer detail's ACCEPT rect). */
    val acceptButton = OfferDetailLayout.acceptButton
    /** DECLINE — right half of the composer row (the offer detail's DECLINE rect). */
    val declineButton = OfferDetailLayout.declineButton
    /** BACK — centred under the answer row, the form's button rect. */
    val backButton = OfferDetailLayout.backButton
    /**
     * FILTER / PREV / NEXT — the message paging
     * band (step 247 — docs/M6-TELEPORT-MESSAGE-
     * FILTER.md): every lower band is spoken for
     * (ACCEPT / DECLINE, BACK, the status line),
     * so the three ride the MESSAGE label band
     * itself — y 76..104 at the default panel
     * size, the label row between FROM (ending
     * y 76) and the message lines (starting
     * y 104), 28 px tall, the row's own pitch.
     * FILTER x 404..524, PREV x 548..668, NEXT
     * x 692..812 — the role label band's x
     * geometry (step 246), and the label with its
     * counts keeps x 48..380 left of FILTER. They
     * draw only while a lure stands; FILTER lit
     * while a query stands, PREV / NEXT dimmed
     * past either end.
     */
    val messageFilterButton = PanelRect(0.3945f, 0.1484f, 0.1172f, 0.0547f)
    /** PREV — one message page back (step 247), the label band's middle button. */
    val messagePrevButton = PanelRect(0.5352f, 0.1484f, 0.1172f, 0.0547f)
    /** NEXT — one message page forward (step 247), the label band's right button. */
    val messageNextButton = PanelRect(0.6758f, 0.1484f, 0.1172f, 0.0547f)

    /**
     * The detail hit at a click's UV, or null when the click
     * lands on no hit (title, details, gaps, status line).
     * BACK wins over an answer — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit,
     * never a crash.
     */
    fun hitAt(u: Float, v: Float, messageFilterVisible: Boolean = false): LureDetailHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return LureDetailHit.Back
        // FILTER / PREV / NEXT (step 247): the label
        // band's buttons, live exactly while a lure
        // stands — the rects touch no other hit (the
        // FROM row ends where they begin, the
        // message lines start where they end), so
        // the order is only a guard.
        if (messageFilterVisible && messageFilterButton.contains(u, v)) return LureDetailHit.Filter
        if (messageFilterVisible && messagePrevButton.contains(u, v)) return LureDetailHit.Prev
        if (messageFilterVisible && messageNextButton.contains(u, v)) return LureDetailHit.Next
        if (acceptButton.contains(u, v)) return LureDetailHit.Accept
        if (declineButton.contains(u, v)) return LureDetailHit.Decline
        return null
    }
}

/**
 * Renders the lure view into RGBA8 pixels, top row first —
 * the same convention as the form, the keyboard, the capture
 * view, the chat view, the IM view, the group view and the
 * offer view, so the upload swizzles R↔B for a BGRA runtime
 * exactly like the copy does. [width] / [height] must be
 * positive (a programming error throws); any size works —
 * the layout is fractional, the font scales with the height.
 *
 * LIST: one row per lure — the sender plus the message
 * ([TeleportLureEntry.describe]), with the answer state
 * while answered (" (ACCEPTED)" / " (DECLINED)") —
 * unanswered rows bright, answered rows dim, so the eye
 * finds the unanswered first; or the empty hint when no
 * lure exists yet, so an empty log reads as empty, never as
 * a broken panel. LURE: the lure's details — FROM, MESSAGE
 * (wrapped whole, paged four lines at a time and
 * filtered, step 247), and
 * STATUS (PENDING / ACCEPTED / DECLINED) — with ACCEPT and
 * DECLINE side by side and BACK under them; the answer
 * buttons draw teal while the lure is unanswered and dimmed
 * once it is answered, so an answered lure never reads as
 * answerable. A long row fits whole at a stepped-down scale
 * (step 290), as does the detail's FROM line
 * (step 308), clipping only at the scale-1 floor; a long
 * status fits whole at a stepped-down scale (step 314),
 * clipping only at the scale-1 floor.
 */
fun renderTeleportLurePanelPixels(
    state: LurePanelState,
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

    if (state.mode == LurePanelMode.LURE) {
        val lure = state.lure
        // Title, centred.
        drawTextCentred(
            pixels, width, height, "TELEPORT LURE", titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )
        if (lure != null) {
            // The details: FROM, the MESSAGE label,
            // four wrapped message lines, STATUS on
            // its stable row — seven lines in the
            // log's area. The message is the grid's
            // own text, wrapped whole and paged
            // four lines at a time under its label,
            // filtered by the standing query (step
            // 247 — docs/M6-TELEPORT-MESSAGE-
            // FILTER.md; the view used to cap at
            // four lines with no marker and the
            // rest was unreachable). A blank
            // message reads "-" on the label row
            // unfiltered and draws no lines below
            // it; under a query it reads NO
            // MATCHES like any message with no
            // matching line. The label carries the
            // match counts "(m/t)" while a query
            // stands and the page "(p/n)" while the
            // text pages, fitted to the label space (step 335)
            // left of FILTER so counts never run
            // under the button.
            val (lx, ly) = intArrayOf(
                (LureDetailLayout.detailArea.x * width).toInt(),
                (LureDetailLayout.detailArea.y * height).toInt(),
            )
            val linePitch = pxScale(14, height) * 2
            val maxChars = teleportMessageMaxChars(width, height)
            val messageWrapped = teleportMessageLines(lure.text, maxChars)
            val messageMatched = teleportMessageFilter(
                messageWrapped, state.messageFilterQuery,
            )
            val messagePages = teleportMessagePageCount(messageMatched)
            val messageLabel = teleportMessageLabel(
                state.messageFilterQuery,
                messageMatched.size, messageWrapped.size,
                state.messagePage, messagePages,
            )
            val messageLabelSpanPx =
                (LureDetailLayout.messageFilterButton.x * width).toInt() - lx
            val messageLines = when {
                lure.text.isBlank() &&
                    state.messageFilterQuery.isBlank() -> emptyList()
                state.messageFilterQuery.isNotBlank() &&
                    messageMatched.isEmpty() -> listOf("NO MATCHES")
                else -> teleportMessagePageLines(messageMatched, state.messagePage)
            }
            val lines = listOf(
                "FROM: ${lure.fromName}",
                (if (lure.text.isBlank() &&
                    state.messageFilterQuery.isBlank()
                ) {
                    "$messageLabel -"
                } else {
                    messageLabel
                }),
            ) + messageLines.map { it.take(maxChars) } +
                List(TELEPORT_MESSAGE_MAX_LINES - messageLines.size) { "" } +
                listOf("STATUS: ${lure.answer}".take(maxChars))
            val detailWidth = (LureDetailLayout.detailArea.w * width).toInt()
            lines.forEachIndexed { i, line ->
                if (line.isEmpty()) return@forEachIndexed
                // FROM fits whole (step 308): the detail
                // area holds only 77 chars at line type
                // at the default panel, while the sender
                // name is grid-supplied and uncapped, so
                // its tail clipped on the very detail
                // the wearer opened to read it. That line
                // steps down via centredTextScale from
                // base type 2, capped at that scale's
                // span, vertically centred in the pitch;
                // a line of 77 or fewer draws exactly as
                // before, and a longer line clips only
                // at the scale-1 floor (154 held). The
                // MESSAGE lines and STATUS keep line
                // type — the message wraps whole.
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
                    i == 0 ->
                        centredTextScale(line, detailWidth, height, 2)
                    i == 1 ->
                        centredTextScale(line, messageLabelSpanPx, height, 2)
                    else -> lineScale
                }
                val shown = when {
                    i == 0 ->
                        line.take(centredTitleMaxChars(detailWidth, scale))
                    i == 1 -> line.take(
                        centredTitleMaxChars(messageLabelSpanPx, scale),
                    )
                    else -> line
                }
                val y = ly + i * linePitch + (linePitch - 7 * scale) / 2
                drawText(
                    pixels, width, height, shown,
                    scale, lx, y, VALUE_TEXT,
                )
            }
            // FILTER / PREV / NEXT — the label
            // band's buttons (step 247), drawn while
            // a lure stands: FILTER lit while a
            // query stands, PREV / NEXT dimmed past
            // either end of the matched pages, the
            // list footer's idiom.
            fun drawMessageButton(rect: PanelRect, label: String, lit: Boolean, dimmed: Boolean) {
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
            val clampedMessagePage = state.messagePage.coerceIn(0, messagePages - 1)
            drawMessageButton(
                LureDetailLayout.messageFilterButton, "FILTER",
                lit = state.messageFilterQuery.isNotBlank(), dimmed = false,
            )
            drawMessageButton(
                LureDetailLayout.messagePrevButton, "PREV",
                lit = false, dimmed = clampedMessagePage <= 0,
            )
            drawMessageButton(
                LureDetailLayout.messageNextButton, "NEXT",
                lit = false, dimmed = clampedMessagePage >= messagePages - 1,
            )
            // ACCEPT / DECLINE: teal while the lure waits for
            // an answer, dimmed once it is answered — an
            // answered lure never reads as answerable, and the
            // dim is the same fill the chat view's SEND wears
            // while its draft is blank.
            val answered = lure.isAnswered
            val (ax, ay, aw, ah) = intArrayOf(
                (LureDetailLayout.acceptButton.x * width).toInt(),
                (LureDetailLayout.acceptButton.y * height).toInt(),
                (LureDetailLayout.acceptButton.w * width).toInt(),
                (LureDetailLayout.acceptButton.h * height).toInt(),
            )
            val acceptHovered = !answered &&
                (state.hover?.let { LureDetailLayout.acceptButton.contains(it.u, it.v) } ?: false)
            fillRect(
                pixels, width, height, ax, ay, aw, ah,
                when {
                    answered -> BUTTON_FILL_BUSY
                    acceptHovered -> BUTTON_FILL_HOVER
                    else -> BUTTON_FILL
                },
            )
            if (acceptHovered) {
                drawRectOutline(pixels, width, height, ax, ay, aw, ah, pxScale(2, height), HOVER_OUTLINE)
            }
            val acceptY = ay + (ah - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, "ACCEPT", valueScale, ax + aw / 2, acceptY, BUTTON_TEXT)

            val (dx, dy, dw, dh) = intArrayOf(
                (LureDetailLayout.declineButton.x * width).toInt(),
                (LureDetailLayout.declineButton.y * height).toInt(),
                (LureDetailLayout.declineButton.w * width).toInt(),
                (LureDetailLayout.declineButton.h * height).toInt(),
            )
            val declineHovered = !answered &&
                (state.hover?.let { LureDetailLayout.declineButton.contains(it.u, it.v) } ?: false)
            fillRect(
                pixels, width, height, dx, dy, dw, dh,
                when {
                    answered -> BUTTON_FILL_BUSY
                    declineHovered -> BUTTON_FILL_HOVER
                    else -> BUTTON_FILL
                },
            )
            if (declineHovered) {
                drawRectOutline(pixels, width, height, dx, dy, dw, dh, pxScale(2, height), HOVER_OUTLINE)
            }
            val declineY = dy + (dh - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, "DECLINE", valueScale, dx + dw / 2, declineY, BUTTON_TEXT)
        }
        // BACK: teal, centred under the answer row.
        val (bx, by, bw, bh) = intArrayOf(
            (LureDetailLayout.backButton.x * width).toInt(),
            (LureDetailLayout.backButton.y * height).toInt(),
            (LureDetailLayout.backButton.w * width).toInt(),
            (LureDetailLayout.backButton.h * height).toInt(),
        )
        val backHovered = state.hover?.let { LureDetailLayout.backButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, bx, by, bw, bh, if (backHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (backHovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val backY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "BACK", valueScale, bx + bw / 2, backY, BUTTON_TEXT)
    } else {
        // Title, centred — count and page ride it
        // (step 217), matches against total filtered.
        drawTextCentred(
            pixels, width, height,
            lureTitle(
                state.listedCount, state.listPage, state.listPageCount,
                state.filterQuery, state.totalCount,
            ),
            titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )

        // The lures: one row each, latest first — or the empty
        // hint when nobody has lured yet.
        val (lx, ly, lw, lh) = intArrayOf(
            (ImPanelLayout.threadArea.x * width).toInt(),
            (ImPanelLayout.threadArea.y * height).toInt(),
            (ImPanelLayout.threadArea.w * width).toInt(),
            (ImPanelLayout.threadArea.h * height).toInt(),
        )
        val linePitch = pxScale(14, height) * 2
        if (state.lures.isEmpty()) {
            drawTextCentred(
                pixels, width, height,
                if (state.filterQuery.isNotBlank() && state.totalCount > 0) "NO MATCHES"
                else "NO LURES YET",
                lineScale,
                lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
            )
        } else {
            val shown = state.lures.take(LURE_PANEL_VISIBLE_LURES)
            shown.forEachIndexed { i, lure ->
                val row = buildString {
                    append(lure.describe())
                    when (lure.answer) {
                        LureAnswerState.ACCEPTED -> append(" (ACCEPTED)")
                        LureAnswerState.DECLINED -> append(" (DECLINED)")
                        LureAnswerState.PENDING -> {}
                    }
                }
                // A long teleport-lure row fits whole (step
                // 290): the list holds only 77 chars at line
                // type at the default panel, while a 20-char
                // sender + ": " + a 50-char message +
                // " (ACCEPTED)" runs to 83, so the message
                // tail and the ACCEPTED / DECLINED mark
                // clipped off the end. The message is the
                // grid's own uncapped text. The row steps
                // down via centredTextScale from base type 2,
                // capped at that scale's span, vertically
                // centred in its pitch; a row of 77 or fewer
                // draws exactly as before, and a longer row
                // clips only at the scale-1 floor (154 held).
                val rowScale = centredTextScale(row, lw, height, 2)
                val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
                // Unanswered rows draw bright, answered rows dim
                // — the eye finds the unanswered first, and an
                // answered row never shouts.
                drawText(
                    pixels, width, height,
                    row.take(centredTitleMaxChars(lw, rowScale)),
                    rowScale, lx, y,
                    if (lure.isAnswered) LABEL_TEXT else VALUE_TEXT,
                )
            }
        }

        // BACK: teal, centred under the rows.
        val (bx, by, bw, bh) = intArrayOf(
            (ImPanelLayout.backButton.x * width).toInt(),
            (ImPanelLayout.backButton.y * height).toInt(),
            (ImPanelLayout.backButton.w * width).toInt(),
            (ImPanelLayout.backButton.h * height).toInt(),
        )
        val backHovered = state.hover?.let { ImPanelLayout.backButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, bx, by, bw, bh, if (backHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (backHovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val backY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "BACK", valueScale, bx + bw / 2, backY, BUTTON_TEXT)

        // FILTER / PREV / NEXT (step 217) — the free
        // band's thirds, the group-invite list's
        // geometry. FILTER lit while a query stands;
        // PREV / NEXT dimmed past their end.
        fun drawBandButton(rect: PanelRect, label: String, lit: Boolean, dimmed: Boolean) {
            val (tx, ty, tw, th) = intArrayOf(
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
            fillRect(pixels, width, height, tx, ty, tw, th, fill)
            if (hovered) {
                drawRectOutline(pixels, width, height, tx, ty, tw, th, pxScale(2, height), HOVER_OUTLINE)
            }
            val labelY = ty + (th - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, label, valueScale, tx + tw / 2, labelY, BUTTON_TEXT)
        }
        drawBandButton(
            LurePanelLayout.filterButton, "FILTER",
            lit = state.filterQuery.isNotBlank(), dimmed = false,
        )
        drawBandButton(LurePanelLayout.prevButton, "PREV", lit = false, dimmed = state.listPage <= 0)
        drawBandButton(
            LurePanelLayout.nextButton, "NEXT",
            lit = false, dimmed = state.listPage >= state.listPageCount - 1,
        )
    }

    // The status line, centred at the bottom — red when it is an error.
    // It fits whole (step 314): the status embeds
    // grid-supplied names (the filter status names the
    // query, SAVED names the export file), uncapped,
    // while status type holds only 85 chars at the
    // default panel, so the tail clipped. The line steps
    // down via centredTextScale from base type 2 over
    // the full panel width, capped at that scale's span,
    // vertically centred on the status row; a line of 85
    // or fewer draws exactly as before, and a longer
    // line clips only at the scale-1 floor (170 held),
    // as the offer status already does (step 313).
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
