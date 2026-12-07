package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 37 — the mute-list view + unmute
 * (docs/M6-MUTE-LIST.md).
 *
 * Pure Kotlin, no Android imports: the mute set step
 * 35 built ([VrMute]) and the seed step 36 fetched
 * ([MuteListFetch]) become something the wearer can
 * read and undo while in-world. The inventory view
 * (M6 step 14) gains a MUTED button — bottom-left of
 * BACK, badged with the muted count while any object
 * is muted — that opens the list; a row opens that
 * object's detail — its name, its id, and whether
 * the grid holds the mute — with UNMUTE on the
 * composer row and BACK under it, and the unmute
 * rides the region connect's
 * [RegionConnect.unmuteObject] path (reliable
 * `RemoveMuteListEntry`, Low 264). The panel is the
 * same quad swapchain, the same panel geometry, the
 * same laser + trigger-click pointer as the form, the
 * keyboard, the capture view, the chat view, the IM
 * view, the group view, the offer view, the friend
 * view and the inventory view — no native change
 * rides this step.
 *
 * The list view reuses the IM thread list's layout
 * ([ImPanelLayout]: the rows at y 48..300, BACK at y
 * 392..436) and its row shape — one list shape, drawn
 * five times now, so the views can never drift. The
 * detail view is its own layout
 * ([MuteListDetailLayout]): the details in the log's
 * area, UNMUTE on the composer row, BACK on the
 * form's button rect.
 *
 * The mute list is a sub-view of the inventory view,
 * not a chat-view button: the chat view is full (the
 * step-19 doc says so — the next view lives inside
 * another view), and the inventory view is already
 * the wearer's per-account-lists hub in VR — folders,
 * wearables, animations, gestures, the outfit — so
 * the mute list, another per-account list the grid
 * keeps, lives there. BACK from the list returns to
 * the inventory view; BACK from a detail returns to
 * the list.
 *
 * Honesty rules: the list is the live set, read each
 * frame — an unmute landing while the view is open
 * drops its row at once, and a detail whose object
 * left the set falls back to the list, never a dead
 * view. An unmute removes locally only when the grid
 * send succeeds — the opposite of a mute (step 35
 * mutes locally even when the send fails, because
 * the suppression is local and immediate): a failed
 * unmute keeps the mute, because the grid would
 * re-seed it on the next login anyway and a mute
 * that silently returns reads as broken. The status
 * names the refusal ("NOT CONNECTED"), never a
 * pretend unmute. A mute made in VR whose grid send
 * failed reads "MUTED — THIS VIEWER ONLY" on its
 * detail — the grid does not have it, and the list
 * says so.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many muted objects the list shows — the newest ones, by name. */
const val MUTE_LIST_PANEL_VISIBLE_ROWS: Int = 9

/** Which mute-list view the panel shows — the muted list, or one entry's detail. */
enum class MuteListPanelMode {
    LIST,
    DETAIL,
}

/**
 * One snapshot of the mute-list view, as the panel draws
 * it. [mode] picks the view: LIST draws [rows] (the visible
 * slice of the muted set, by name — [listedMuteRows]);
 * DETAIL draws [row] (the open object, or null when it left
 * the set under the view — the activity falls back to the
 * list) with its UNMUTE button. [hover] is the loop
 * thread's live hover. [status] is the one-line
 * confirmation / refusal shown at the bottom.
 */
data class MuteListPanelState(
    val mode: MuteListPanelMode,
    val rows: List<MutedObjectRow> = emptyList(),
    val row: MutedObjectRow? = null,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
)

/** One hit of the mute list — a muted-object row (by visible index) or BACK. */
sealed interface MuteListPanelHit {
    /** A tap on the [index]-th visible row — opens that object's detail. */
    data class Row(val index: Int) : MuteListPanelHit
    /** BACK — returns to the inventory view. */
    object Back : MuteListPanelHit
}

/**
 * The mute list's hit test — the IM thread list's layout
 * ([ImPanelLayout]), shared by design: the same 1024×512
 * panel, the same nine rows at 28 px pitch, the same BACK
 * rect, so the five lists can never drift. The hit type is
 * the mute list's own ([MuteListPanelHit]) so the
 * activity's `when` reads as mutes, not threads.
 */
object MuteListPanelLayout {
    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). BACK wins
     * over a row — the rects do not overlap, so the order is
     * only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): MuteListPanelHit? {
        return when (val hit = ImPanelLayout.hitAt(u, v)) {
            null -> null
            ImPanelHit.Back -> MuteListPanelHit.Back
            is ImPanelHit.ThreadRow -> MuteListPanelHit.Row(hit.index)
        }
    }
}

/** One hit of the mute detail — UNMUTE, or BACK. */
sealed interface MuteListDetailHit {
    /** UNMUTE — removes the open object from the mute set (and the grid's list). */
    object Unmute : MuteListDetailHit
    /** BACK — returns to the mute list. */
    object Back : MuteListDetailHit
}

/**
 * The mute detail's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests. The
 * panel is 1024×512 by default (VrPanelGeometry.DEFAULT); the
 * fractions are the 1024×512 pixel layout (the details at y
 * 48..300 — the chat log's area, three lines at 28 px pitch —
 * UNMUTE at y 320..372, the composer's row, BACK at y
 * 392..436, the form's button rect, the status line at y
 * 478), so the layout survives any panel size.
 */
object MuteListDetailLayout {
    /** The mute details' area — three lines at 28 px pitch, 14 px type. */
    val detailArea = PanelRect(0.0469f, 0.0938f, 0.9062f, 0.4922f)
    /** UNMUTE — centred on the composer row, the form's button rect. */
    val unmuteButton = PanelRect(0.3828f, 0.625f, 0.2344f, 0.1016f)
    /** BACK — centred under UNMUTE, the form's button rect. */
    val backButton = PanelRect(0.3828f, 0.7656f, 0.2344f, 0.0859f)

    /**
     * The detail hit at a click's UV, or null when the click
     * lands on no hit (title, details, gaps, status line).
     * BACK wins over UNMUTE — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit,
     * never a crash.
     */
    fun hitAt(u: Float, v: Float): MuteListDetailHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return MuteListDetailHit.Back
        if (unmuteButton.contains(u, v)) return MuteListDetailHit.Unmute
        return null
    }
}

/**
 * Renders the mute-list view into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard, the
 * capture view, the chat view, the IM view, the group view,
 * the offer view, the friend view and the inventory view, so
 * the upload swizzles R↔B for a BGRA runtime exactly like the
 * copy does. [width] / [height] must be positive (a
 * programming error throws); any size works — the layout is
 * fractional, the font scales with the height.
 *
 * LIST: one row per muted object — its display name — all
 * bright, because every row opens a detail; or the empty
 * hint when nothing is muted, so an empty set reads as
 * empty, never as a broken panel. DETAIL: the object's
 * details — NAME, ID (the full UUID, so the wearer can
 * tell two same-named objects apart), and STATUS (MUTED,
 * or MUTED — THIS VIEWER ONLY while the grid does not
 * hold the mute) — with UNMUTE teal on the composer row
 * and BACK under it. A row longer than the list area clips
 * to its prefix; a status longer than the panel clips to
 * its centred prefix.
 */
fun renderMuteListPanelPixels(
    state: MuteListPanelState,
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

    if (state.mode == MuteListPanelMode.DETAIL) {
        val row = state.row
        // Title, centred — the kind, so a resident's
        // detail never reads as an object's (M6 step 53)
        // and a group's never reads as either (M6 step 63).
        drawTextCentred(
            pixels, width, height,
            when (row?.kind) {
                MuteKind.RESIDENT -> "MUTED RESIDENT"
                MuteKind.GROUP -> "MUTED GROUP"
                else -> "MUTED OBJECT"
            },
            titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )
        if (row != null) {
            // The details: NAME, TYPE, ID, STATUS — one
            // line each in the log's area. The name is the
            // grid's own text (or the "Object <hex>" /
            // "Resident <hex>" / "Group <hex>" fallback when
            // the grid sent none); the id is the full UUID, so two
            // same-named entries stay distinct; the status
            // names a local-only mute, so a mute the grid does
            // not have never reads as held.
            val (lx, ly, lw) = intArrayOf(
                (MuteListDetailLayout.detailArea.x * width).toInt(),
                (MuteListDetailLayout.detailArea.y * height).toInt(),
                (MuteListDetailLayout.detailArea.w * width).toInt(),
            )
            val linePitch = pxScale(14, height) * 2
            val maxChars = max(1, lw / (6 * lineScale))
            val statusLine = if (row.synced) "STATUS: MUTED"
                else "STATUS: MUTED — THIS VIEWER ONLY"
            val lines = listOf(
                "NAME: ${row.displayName}",
                "TYPE: ${when (row.kind) {
                    MuteKind.RESIDENT -> "RESIDENT"
                    MuteKind.GROUP -> "GROUP"
                    else -> "OBJECT"
                }}",
                "ID: ${row.id}",
                statusLine,
            )
            lines.forEachIndexed { i, line ->
                val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
                drawText(
                    pixels, width, height, line.take(maxChars),
                    lineScale, lx, y, VALUE_TEXT,
                )
            }
            // UNMUTE: teal, centred on the composer row.
            val (ux, uy, uw, uh) = intArrayOf(
                (MuteListDetailLayout.unmuteButton.x * width).toInt(),
                (MuteListDetailLayout.unmuteButton.y * height).toInt(),
                (MuteListDetailLayout.unmuteButton.w * width).toInt(),
                (MuteListDetailLayout.unmuteButton.h * height).toInt(),
            )
            val unmuteHovered = state.hover?.let { MuteListDetailLayout.unmuteButton.contains(it.u, it.v) } ?: false
            fillRect(pixels, width, height, ux, uy, uw, uh, if (unmuteHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
            if (unmuteHovered) {
                drawRectOutline(pixels, width, height, ux, uy, uw, uh, pxScale(2, height), HOVER_OUTLINE)
            }
            val unmuteY = uy + (uh - 7 * valueScale) / 2
            drawTextCentred(pixels, width, height, "UNMUTE", valueScale, ux + uw / 2, unmuteY, BUTTON_TEXT)
        }
        // BACK: teal, centred under UNMUTE.
        val (bx, by, bw, bh) = intArrayOf(
            (MuteListDetailLayout.backButton.x * width).toInt(),
            (MuteListDetailLayout.backButton.y * height).toInt(),
            (MuteListDetailLayout.backButton.w * width).toInt(),
            (MuteListDetailLayout.backButton.h * height).toInt(),
        )
        val backHovered = state.hover?.let { MuteListDetailLayout.backButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, bx, by, bw, bh, if (backHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (backHovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val backY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "BACK", valueScale, bx + bw / 2, backY, BUTTON_TEXT)
    } else {
        // Title, centred — the list holds objects and
        // residents both now (M6 step 53), so it is
        // "MUTED", never "MUTED OBJECTS".
        drawTextCentred(
            pixels, width, height, "MUTED", titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )

        // The muted entries: one row each, by name — or the
        // empty hint when nothing is muted.
        val (lx, ly, lw, lh) = intArrayOf(
            (ImPanelLayout.threadArea.x * width).toInt(),
            (ImPanelLayout.threadArea.y * height).toInt(),
            (ImPanelLayout.threadArea.w * width).toInt(),
            (ImPanelLayout.threadArea.h * height).toInt(),
        )
        val linePitch = pxScale(14, height) * 2
        if (state.rows.isEmpty()) {
            drawTextCentred(
                pixels, width, height, "NOTHING MUTED", lineScale,
                lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
            )
        } else {
            val maxChars = max(1, lw / (6 * lineScale))
            val shown = state.rows.take(MUTE_LIST_PANEL_VISIBLE_ROWS)
            shown.forEachIndexed { i, row ->
                val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
                // Every row draws bright: every row opens a
                // detail, so none of them is inert.
                drawText(
                    pixels, width, height, row.displayName.take(maxChars),
                    lineScale, lx, y, VALUE_TEXT,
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
    }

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
