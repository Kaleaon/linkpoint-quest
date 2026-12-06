package app.linkpoint.quest.xr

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
 * refusal shown at the bottom.
 */
data class FriendListPanelState(
    val rows: List<FriendRow> = emptyList(),
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
)

/** One hit of the friends list — a friend row (by visible index) or BACK. */
sealed interface FriendListPanelHit {
    /** A tap on the [index]-th visible row — opens that friend's IM thread. */
    data class Row(val index: Int) : FriendListPanelHit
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
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). BACK wins
     * over a row — the rects do not overlap, so the order is
     * only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): FriendListPanelHit? {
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
 * — online rows bright, offline rows dim, so the eye finds
 * who is reachable first; or the empty hint when the wearer
 * has no friends on the list yet, so an empty list reads as
 * empty, never as a broken panel. A row longer than the list
 * area clips to its prefix; a status longer than the panel
 * clips to its centred prefix.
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
            val text = row.name + if (row.online) " (online)" else " (offline)"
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
