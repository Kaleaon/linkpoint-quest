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
)

/** One hit of the accounts picker — an account row (by visible index), FORGET, or BACK. */
sealed interface SavedAccountsHit {
    /** A tap on the [index]-th visible account row — fills the form with that account. */
    data class AccountRow(val index: Int) : SavedAccountsHit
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
     * The picker hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). A
     * non-finite UV is no hit, never a crash. FORGET wins
     * over a row — the rects do not overlap, but the
     * button is checked first so a footer tap is never
     * read as a row.
     */
    fun hitAt(u: Float, v: Float): SavedAccountsHit? {
        if (!u.isFinite() || !v.isFinite()) return null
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
 * A row longer than the list area clips to its prefix; a
 * status longer than the panel clips to its centred prefix.
 */
fun renderSavedAccountsPanelPixels(
    state: SavedAccountsPanelState,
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

    // Title, centred — "SAVED ACCOUNTS", clipped to the
    // panel like the status line, so a long title never
    // draws off the panel's edge.
    val title = "SAVED ACCOUNTS"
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
    val maxChars = max(1, lw / (6 * lineScale))
    if (state.accounts.isEmpty()) {
        drawText(
            pixels, width, height, "NO SAVED ACCOUNTS YET", lineScale,
            lx, ly + (linePitch - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        state.accounts.take(SAVED_ACCOUNTS_CAP).forEachIndexed { i, account ->
            val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
            drawText(
                pixels, width, height, savedAccountRowLabel(account, state.forget).take(maxChars),
                lineScale, lx, y, VALUE_TEXT,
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
    drawFooterButton(SavedAccountsPanelLayout.backButton, "BACK")
    drawFooterButton(
        SavedAccountsPanelLayout.forgetButton, "FORGET",
        lit = state.forget.armed,
    )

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
