package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 88 — the friend-rights editor view
 * (docs/M6-FRIEND-RIGHTS.md).
 *
 * Pure Kotlin, no Android imports: the friends list's RIGHTS
 * arm opens this editor for one friend — the three rights we
 * grant them as toggle rows, the rights they grant us as a
 * read-only line, and APPLY sending the whole draft as one
 * GrantUserRights. The panel is the same quad swapchain, the
 * same panel geometry, the same laser + trigger-click pointer
 * as the form, the keyboard, the capture view, the chat view,
 * the IM view, the group view, the offer view, the friend view
 * and the inventory view — no native change rides this step.
 *
 * The editor is a sub-view of the friends list, not a
 * chat-view button: the chat view is full (the step-19 doc
 * says so — the next view lives inside another view), and the
 * friends list is where a friend's record lives. BACK from
 * the editor returns to the list with the draft dropped — a
 * draft never stands while the panel is down — and closing
 * the chat panel drops it too, like the remove arm.
 *
 * Honesty rules: the toggle rows draw the DRAFT, not the
 * stored set — the wearer sees what APPLY will send — and
 * each row names its state in words ("ON" / "OFF") as well as
 * brightness, so brightness is never the only signal. APPLY
 * lights exactly while the draft differs from the stored set;
 * a dimmed APPLY tap names the refusal ("RIGHTS UNCHANGED")
 * instead of sending a no-op. The "THEY GRANT US" line is
 * read-only — the friend changes that set from their own
 * viewer, and the echo carries it here — so it never draws as
 * a toggle. A friend whose entry left the list (a fresh login
 * cleared it under the view) never opens a dead editor: the
 * activity falls back to the list, never a stale draft.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * One snapshot of the friend-rights editor, as the panel draws
 * it. [name] is the friend's display name ("Resident" while
 * unresolved); [draft] is the editor's working copy — its
 * `draft` bits are what the rows draw, its `storedGiven` is
 * what APPLY compares against; [hover] is the loop thread's
 * live hover; [status] is the one-line confirmation / refusal
 * shown at the bottom.
 */
data class FriendRightsPanelState(
    val name: String = "",
    val draft: FriendRightsDraft,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
) {
    // M6 step 520: the friend's name and
    // the status stand as redacted
    // presence; draft / hover / flag stay
    // (docs/M6-BUILD-FRIENDS-SECRET-TOSTRING.md).
    override fun toString(): String =
        "FriendRightsPanelState(" +
            "name=<redacted:${name.isNotBlank()}>, " +
            "draft=$draft, hover=$hover, " +
            "status=<redacted:${status.isNotBlank()}>, " +
            "statusError=$statusError)"
}

/** One hit of the friend-rights editor — a toggle row (by right bit), APPLY, or BACK. */
sealed interface FriendRightsPanelHit {
    /** A tap on the toggle row for [bit] — the draft flips that bit. */
    data class Toggle(val bit: Int) : FriendRightsPanelHit
    /** APPLY — sends the draft as one GrantUserRights. */
    object Apply : FriendRightsPanelHit
    /** BACK — returns to the friends list, dropping the draft. */
    object Back : FriendRightsPanelHit
}

/**
 * The friend-rights editor's hit test — the IM thread list's
 * layout ([ImPanelLayout]), shared by design: the same
 * 1024×512 panel, the same nine rows at 28 px pitch, the same
 * BACK rect, so the views can never drift. The toggle rows are
 * rows 1..3 of the thread area (row 0 is the NAME line, row 4
 * is the read-only "THEY GRANT US" line, neither a hit).
 * APPLY sits on the IM list's FRIENDS rect
 * ([ImPanelLayout.friendsButton], bottom-left of BACK): the
 * friends list's REMOVE lives there, and the editor has
 * nothing there — the rect is the button's own, so the other
 * panels that share [ImPanelLayout.hitAt] never see it.
 */
object FriendRightsPanelLayout {
    /**
     * The editor hit at a click's UV, or null when the click
     * lands on no hit (title, NAME, the read-only line, gaps,
     * status line). APPLY wins over a row — the rects do not
     * overlap, so the order is only a guard — and BACK wins
     * over a row the same way. A non-finite UV is no hit,
     * never a crash.
     */
    fun hitAt(u: Float, v: Float): FriendRightsPanelHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (ImPanelLayout.friendsButton.contains(u, v)) return FriendRightsPanelHit.Apply
        if (ImPanelLayout.backButton.contains(u, v)) return FriendRightsPanelHit.Back
        val row = ImPanelLayout.rowAt(u, v) ?: return null
        val bit = when (row) {
            1 -> FRIEND_RIGHT_SEE_ONLINE
            2 -> FRIEND_RIGHT_SEE_ON_MAP
            3 -> FRIEND_RIGHT_MODIFY_OBJECTS
            else -> return null
        }
        return FriendRightsPanelHit.Toggle(bit)
    }
}

/**
 * Renders the friend-rights editor into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard, the
 * capture view and the chat view, so the upload swizzles R↔B
 * for a BGRA runtime exactly like the copy does. [width] /
 * [height] must be positive (a programming error throws); any
 * size works — the layout is fractional, the font scales with
 * the height.
 *
 * One row per line — NAME, the three toggle rows, "THEY GRANT
 * US" — in the thread area, at the list's pitch; APPLY
 * bottom-left of BACK, lit exactly while the draft differs
 * from the stored set. A row longer than the list area steps
 * down a size so it fits whole (step 302); a status longer
 * than the panel steps down a size so it fits whole
 * (step 334).
 */
fun renderFriendRightsPanelPixels(
    state: FriendRightsPanelState,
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

    // Title, centred.
    drawTextCentred(
        pixels, width, height, "FRIEND RIGHTS", titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // The rows: NAME, the three toggles, THEY GRANT US — at
    // the list's pitch, in the thread area.
    val (lx, ly, lw, lh) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    val rows = listOf(
        "NAME: ${state.name}" to VALUE_TEXT,
        "SEE ONLINE: ${if (state.draft.draft and FRIEND_RIGHT_SEE_ONLINE != 0) "ON" else "OFF"}" to
            if (state.draft.draft and FRIEND_RIGHT_SEE_ONLINE != 0) VALUE_TEXT else LABEL_TEXT,
        "SEE ON MAP: ${if (state.draft.draft and FRIEND_RIGHT_SEE_ON_MAP != 0) "ON" else "OFF"}" to
            if (state.draft.draft and FRIEND_RIGHT_SEE_ON_MAP != 0) VALUE_TEXT else LABEL_TEXT,
        "MODIFY OBJECTS: ${if (state.draft.draft and FRIEND_RIGHT_MODIFY_OBJECTS != 0) "ON" else "OFF"}" to
            if (state.draft.draft and FRIEND_RIGHT_MODIFY_OBJECTS != 0) VALUE_TEXT else LABEL_TEXT,
        "THEY GRANT US: ${friendRightsWords(state.draft.storedHas)}" to LABEL_TEXT,
    )
    rows.forEachIndexed { i, (text, color) ->
        // A long row fits whole (step 302): the list
        // holds only 77 chars at line type at the
        // default panel, while the NAME row — the
        // friend's grid-supplied uncapped display name
        // behind a "NAME: " prefix — runs well past
        // that, so the name's tail clipped off the end
        // of the very editor that names whose rights
        // these are. The row steps down via
        // centredTextScale from base type 2, capped at
        // that scale's span, vertically centred in its
        // pitch; a row of 77 or fewer draws exactly as
        // before, and a longer row clips only at the
        // scale-1 floor (154 held). The toggle and
        // read-only rows are fixed short text and never
        // step down.
        val rowScale = centredTextScale(text, lw, height, 2)
        val y = ly + i * linePitch + (linePitch - 7 * rowScale) / 2
        drawText(
            pixels, width, height,
            text.take(centredTitleMaxChars(lw, rowScale)),
            rowScale, lx, y, color,
        )
    }

    // APPLY: teal, bottom-left of BACK — the IM list's
    // FRIENDS rect, free on this view (the friends list's
    // REMOVE lives there). Lit exactly while the draft
    // differs from the stored set, so the wearer sees the
    // sendable state without reading the status line.
    val (ax, ay, aw, ah) = intArrayOf(
        (ImPanelLayout.friendsButton.x * width).toInt(),
        (ImPanelLayout.friendsButton.y * height).toInt(),
        (ImPanelLayout.friendsButton.w * width).toInt(),
        (ImPanelLayout.friendsButton.h * height).toInt(),
    )
    val applyHovered = state.hover?.let { ImPanelLayout.friendsButton.contains(it.u, it.v) } ?: false
    val applyFill = if (state.draft.differs || applyHovered) BUTTON_FILL_HOVER else BUTTON_FILL
    fillRect(pixels, width, height, ax, ay, aw, ah, applyFill)
    if (applyHovered) {
        drawRectOutline(pixels, width, height, ax, ay, aw, ah, pxScale(2, height), HOVER_OUTLINE)
    }
    val applyY = ay + (ah - 7 * valueScale) / 2
    drawTextCentred(pixels, width, height, "APPLY", valueScale, ax + aw / 2, applyY, BUTTON_TEXT)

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
    // It fits whole (step 334): these were the last
    // seven panels still clipping the status to its
    // 85-char prefix at the default panel, while every
    // other panel's status steps down (steps 311-325);
    // a status naming grid text (the pay line names the
    // object, the people filter names the query) lost
    // its tail. The line steps down via
    // centredTextScale from base type 2 over the full
    // panel width, capped at that scale's span,
    // vertically centred on the status row; a line of
    // 85 or fewer draws exactly as before, and a longer
    // line clips only at the scale-1 floor (170 held).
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
