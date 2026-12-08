package app.linkpoint.quest.xr

import java.util.UUID
import kotlin.math.max

/**
 * M6 parity, step 39 — the friends list view
 * (docs/M6-FRIENDS-LIST.md).
 *
 * Pure Kotlin, no Android imports: the friends list step
 * 39 built ([VrFriends]) becomes something the wearer can
 * read and act on while in-world. The IM view (M6 step 4)
 * gains a FRIENDS button — bottom-left of BACK, badged with
 * the online count while any friend is online — that opens
 * the list; a row opens that friend's IM thread (created
 * empty when they have never messaged), so the wearer can
 * write first. The panel is the same quad swapchain, the
 * same panel geometry, the same laser + trigger-click
 * pointer as the form, the keyboard, the capture view, the
 * chat view, the IM view, the group view, the offer view,
 * the friend view and the inventory view — no native change
 * rides this step.
 *
 * The list view reuses the IM thread list's layout
 * ([ImPanelLayout]: the rows at y 48..300, BACK at y
 * 392..436) and its row shape — one list shape, drawn six
 * times now, so the views can never drift. The FRIENDS
 * button on the IM list is its own rect
 * ([ImPanelLayout.friendsButton]) — the hit test checks it
 * before the rows, in the activity, so the other panels
 * that share [ImPanelLayout.hitAt] never see it.
 *
 * The friends list is a sub-view of the IM view, not a
 * chat-view button: the chat view is full (the step-19 doc
 * says so — the next view lives inside another view), and
 * the IM view is where a friend becomes a conversation —
 * the row opens the thread, so the list lives where the
 * threads do. BACK from the list returns to the IM thread
 * list; opening a thread closes the list with it.
 *
 * Honesty rules: the list is the live friends value, read
 * each frame — a name resolving or a friend coming online
 * while the view is open re-sorts its rows at once, and a
 * row whose friend left the list (a fresh login cleared it
 * under the view) never opens a dead thread: the activity
 * falls back to the IM list, never a dead view. A friend
 * with no resolved name reads "Resident", never a UUID.
 * Online rows draw bright with "(online)", offline rows
 * dim with "(offline)" — the state is written out, not
 * left to brightness alone.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many friends the list shows — the newest ones, online first then by name. */
const val FRIEND_LIST_PANEL_VISIBLE_ROWS: Int = 9

/**
 * One snapshot of the friends list view, as the panel draws
 * it. [rows] is the visible slice of the list, in view order
 * ([VrFriends.listedFriends]); [hover] is the loop thread's
 * live hover. [status] is the one-line confirmation /
 * refusal shown at the bottom. [removeArmed] says REMOVE is
 * latched (M6 step 50 — docs/M6-FRIENDS-LIST.md), and
 * [removePendingId] is the friend waiting for its confirming
 * second tap — their row reads " (REMOVE?)".
 */
data class FriendListPanelState(
    val rows: List<FriendRow> = emptyList(),
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    val removeArmed: Boolean = false,
    val removePendingId: UUID? = null,
    val rightsArmed: Boolean = false,
    val addArmed: Boolean = false,
    val searchArmed: Boolean = false,
)

/** One hit of the friends list — a friend row (by visible index), ADD, SEARCH, REMOVE, RIGHTS, or BACK. */
sealed interface FriendListPanelHit {
    /** A tap on the [index]-th visible row — opens that friend's IM thread, or arms/confirms a removal. */
    data class Row(val index: Int) : FriendListPanelHit
    /** ADD — opens the VR keyboard for the name to offer friendship to (M6 step 104). */
    object Add : FriendListPanelHit
    /** SEARCH — opens the VR keyboard for the name to search the people directory for (M6 step 135). */
    object Search : FriendListPanelHit
    /** REMOVE — latches (or drops) the remove arm (M6 step 50). */
    object Remove : FriendListPanelHit
    /** RIGHTS — latches (or drops) the rights arm (M6 step 88). */
    object Rights : FriendListPanelHit
    /** BACK — returns to the IM thread list. */
    object Back : FriendListPanelHit
}

/**
 * The friends list's hit test — the IM thread list's layout
 * ([ImPanelLayout]), shared by design: the same 1024×512
 * panel, the same nine rows at 28 px pitch, the same BACK
 * rect, so the lists can never drift. The hit type is the
 * friends list's own ([FriendListPanelHit]) so the
 * activity's `when` reads as friends, not threads.
 */
object FriendListPanelLayout {
    /**
     * ADD — top-left in the title row, the 1ST LIFE toggle's
     * geometry (M6 step 97: 192×32 px at x 48..240, y
     * 16..48): the footer is full (REMOVE / BACK / RIGHTS),
     * so the add lives where the profile's tab toggle lives
     * — beside the centred title, never over it — and the
     * hit test checks it before the rows, which start below
     * the title row. The hit test does NOT cover it through
     * [ImPanelLayout.hitAt] — the shared hit test must not
     * gain a new arm — the activity checks this rect here,
     * before delegating, on the friends list only.
     */
    val addButton = PanelRect(0.0469f, 0.0312f, 0.1875f, 0.0625f)

    /**
     * SEARCH — top-right in the title row, the membership
     * list's SEARCH geometry (M6 step 117: 192×32 px at x
     * 784..976, y 16..48): the mirror of ADD across the
     * centred title, clear of it — the title is shorter
     * here ("FRIENDS", seven letters) than the membership
     * title it already clears. The hit test checks it
     * before the rows, which start below the title row.
     * The hit test does NOT cover it through
     * [ImPanelLayout.hitAt] — the shared hit test must not
     * gain a new arm — the activity checks this rect here,
     * before delegating, on the friends list only.
     */
    val searchButton = PanelRect(0.7656f, 0.0312f, 0.1875f, 0.0625f)

    /**
     * RIGHTS — bottom-right of BACK, the form's button rect
     * (M6 step 88): the mirror of REMOVE across BACK (the
     * membership button's rect, 0.7188 — the same gap from
     * BACK as REMOVE's on the left), so the footer reads
     * REMOVE / BACK / RIGHTS. The hit test does NOT cover
     * it through [ImPanelLayout.hitAt] — the shared hit test
     * must not gain a new arm — the activity checks this
     * rect here, before delegating, on the friends list
     * only.
     */
    val rightsButton = PanelRect(0.7188f, 0.7656f, 0.2344f, 0.0859f)

    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). REMOVE wins
     * over a row — the rects do not overlap, so the order is
     * only a guard — and BACK wins over a row the same way. A
     * non-finite UV is no hit, never a crash. REMOVE sits on
     * the IM list's FRIENDS rect ([ImPanelLayout.friendsButton],
     * bottom-left of BACK): the friends list has nothing there,
     * and the rect is the button's own — the shared `hitAt`
     * never sees it, so the other panels that share it need no
     * new arm. RIGHTS sits on the mirror rect, bottom-right
     * of BACK, by the same rule.
     */
    fun hitAt(u: Float, v: Float): FriendListPanelHit? {
        if (addButton.contains(u, v)) return FriendListPanelHit.Add
        if (searchButton.contains(u, v)) return FriendListPanelHit.Search
        if (ImPanelLayout.friendsButton.contains(u, v)) return FriendListPanelHit.Remove
        if (rightsButton.contains(u, v)) return FriendListPanelHit.Rights
        return when (val hit = ImPanelLayout.hitAt(u, v)) {
            null -> null
            ImPanelHit.Back -> FriendListPanelHit.Back
            is ImPanelHit.ThreadRow -> FriendListPanelHit.Row(hit.index)
        }
    }
}

/**
 * Renders the friends list view into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard, the
 * capture view and the chat view, so the upload swizzles R↔B
 * for a BGRA runtime exactly like the copy does. [width] /
 * [height] must be positive (a programming error throws); any
 * size works — the layout is fractional, the font scales with
 * the height.
 *
 * One row per friend — the name with "(online)" / "(offline)"
 * and the rights we grant them as words ("- SEE ONLINE, SEE
 * ON MAP", "NONE" when the set grants nothing — the step-88
 * words, M6 step 103, docs/M6-FRIEND-RIGHTS-LINE.md) — online
 * rows bright, offline rows dim, so the eye finds who is
 * reachable first; or the empty hint when the wearer has no
 * friends on the list yet, so an empty list reads as empty,
 * never as a broken panel. A row longer than the list area
 * clips to its prefix; a status longer than the panel clips
 * to its centred prefix. The rights shown are the ones we
 * grant (rightsGiven) — what the friend may do with us — the
 * set they grant us stays in the editor's read-only line.
 */
fun renderFriendListPanelPixels(
    state: FriendListPanelState,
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

    // Title, centred.
    drawTextCentred(
        pixels, width, height, "FRIENDS", titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // ADD: teal, top-left in the title row — the 1ST LIFE
    // toggle's geometry (M6 step 97), free on this view
    // (M6 step 104). Lit while the add flow is live (the
    // name keyboard open, or a search in flight), so the
    // wearer sees the flow's state without reading the
    // status line.
    val (ax, ay, aw, ah) = intArrayOf(
        (FriendListPanelLayout.addButton.x * width).toInt(),
        (FriendListPanelLayout.addButton.y * height).toInt(),
        (FriendListPanelLayout.addButton.w * width).toInt(),
        (FriendListPanelLayout.addButton.h * height).toInt(),
    )
    val addHovered = state.hover?.let { FriendListPanelLayout.addButton.contains(it.u, it.v) } ?: false
    val addFill = if (state.addArmed || addHovered) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, ax, ay, aw, ah, addFill)
    if (addHovered) {
        drawRectOutline(pixels, width, height, ax, ay, aw, ah, pxScale(2, height), HOVER_OUTLINE)
    }
    val addY = ay + (ah - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "ADD", valueScale, ax + aw / 2, addY, BUTTON_TEXT)

    // SEARCH: teal, top-right in the title row — the
    // membership SEARCH geometry (M6 step 117), free on
    // this view (M6 step 135). Lit while the people-search
    // flow is live (the name keyboard open, or a search in
    // flight), so the wearer sees the flow's state without
    // reading the status line.
    val (sx, sy, sw, sh) = intArrayOf(
        (FriendListPanelLayout.searchButton.x * width).toInt(),
        (FriendListPanelLayout.searchButton.y * height).toInt(),
        (FriendListPanelLayout.searchButton.w * width).toInt(),
        (FriendListPanelLayout.searchButton.h * height).toInt(),
    )
    val searchHovered = state.hover?.let { FriendListPanelLayout.searchButton.contains(it.u, it.v) } ?: false
    val searchFill = if (state.searchArmed || searchHovered) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, sx, sy, sw, sh, searchFill)
    if (searchHovered) {
        drawRectOutline(pixels, width, height, sx, sy, sw, sh, pxScale(2, height), HOVER_OUTLINE)
    }
    val searchY = sy + (sh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "SEARCH", valueScale, sx + sw / 2, searchY, BUTTON_TEXT)

    // The friends: one row each, online first then by name —
    // or the empty hint when the list holds nobody yet.
    val (lx, ly, lw, lh) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    if (state.rows.isEmpty()) {
        drawTextCentred(
            pixels, width, height, "NO FRIENDS YET", lineScale,
            lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        val maxChars = max(1, lw / (6 * lineScale))
        val shown = state.rows.take(FRIEND_LIST_PANEL_VISIBLE_ROWS)
        shown.forEachIndexed { i, row ->
            val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
            val text = row.name + if (row.online) " (online)" else " (offline)" +
                // The rights we grant this friend, as words
                // (M6 step 103) — the row names what the
                // friend may do with us, so the wearer need
                // not open the editor to read it.
                " - " + friendRightsWords(row.rightsGiven) +
                // A pending removal's row reads " (REMOVE?)"
                // after its state (M6 step 50) — the confirm
                // is visible on the row itself, not only on
                // the status line.
                if (row.id == state.removePendingId) " (REMOVE?)" else ""
            // Online rows draw bright, offline rows dim — the
            // eye finds the reachable first, and the text names
            // the state either way, so brightness is never the
            // only signal.
            drawText(
                pixels, width, height, text.take(maxChars),
                lineScale, lx, y,
                if (row.online) VALUE_TEXT else LABEL_TEXT,
            )
        }
    }

    // REMOVE: teal, bottom-left of BACK — the IM list's
    // FRIENDS rect, free on this view (M6 step 50). Lit
    // while the arm is latched, so the wearer sees the
    // armed state without reading the status line.
    val (rx, ry, rw, rh) = intArrayOf(
        (ImPanelLayout.friendsButton.x * width).toInt(),
        (ImPanelLayout.friendsButton.y * height).toInt(),
        (ImPanelLayout.friendsButton.w * width).toInt(),
        (ImPanelLayout.friendsButton.h * height).toInt(),
    )
    val removeHovered = state.hover?.let { ImPanelLayout.friendsButton.contains(it.u, it.v) } ?: false
    val removeFill = if (state.removeArmed || removeHovered) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, rx, ry, rw, rh, removeFill)
    if (removeHovered) {
        drawRectOutline(pixels, width, height, rx, ry, rw, rh, pxScale(2, height), HOVER_OUTLINE)
    }
    val removeY = ry + (rh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "REMOVE", valueScale, rx + rw / 2, removeY, BUTTON_TEXT)

    // RIGHTS: teal, bottom-right of BACK — the mirror rect,
    // free on this view (M6 step 88). Lit while the arm is
    // latched, so the wearer sees the armed state without
    // reading the status line.
    val (gx, gy, gw, gh) = intArrayOf(
        (FriendListPanelLayout.rightsButton.x * width).toInt(),
        (FriendListPanelLayout.rightsButton.y * height).toInt(),
        (FriendListPanelLayout.rightsButton.w * width).toInt(),
        (FriendListPanelLayout.rightsButton.h * height).toInt(),
    )
    val rightsHovered = state.hover?.let { FriendListPanelLayout.rightsButton.contains(it.u, it.v) } ?: false
    val rightsFill = if (state.rightsArmed || rightsHovered) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, gx, gy, gw, gh, rightsFill)
    if (rightsHovered) {
        drawRectOutline(pixels, width, height, gx, gy, gw, gh, pxScale(2, height), HOVER_OUTLINE)
    }
    val rightsY = gy + (gh - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "RIGHTS", valueScale, gx + gw / 2, rightsY, BUTTON_TEXT)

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

    // The status line, centred at the bottom — red when it is an error.
    if (state.status.isNotEmpty()) {
        val maxStatusChars = max(1, width / (6 * statusScale))
        val shown = state.status.uppercase().take(maxStatusChars)
        drawTextCentred(
            pixels, width, height, shown, statusScale,
            width / 2, (0.935f * height).toInt(),
            if (state.statusError) STATUS_ERROR else STATUS_TEXT,
        )
    }
    return pixels
}
