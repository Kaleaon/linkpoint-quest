package app.linkpoint.quest.xr

import java.util.UUID
import kotlin.math.max

/**
 * M6 parity, step 51 — the group-invite view + ACCEPT /
 * DECLINE buttons (docs/M6-GROUP-INVITES.md).
 *
 * Pure Kotlin, no Android imports: the invite log step 51
 * built ([VrGroupInviteLog]) becomes something the wearer
 * can read and answer while in-world. The group view (step
 * 6) gains an INVITES button that opens the invite list; a
 * row opens that invitation — who invited us, what they
 * wrote, what joining costs, and its answer state, with
 * ACCEPT and DECLINE side by side and BACK under them — and
 * the answer rides the region connect's
 * [RegionConnect.answerGroupInvite] path step 51 built (or
 * its capability half for an offline invitation). The panel
 * is the same quad swapchain, the same panel geometry, the
 * same laser + trigger-click pointer as the form, the
 * keyboard, the capture view, the chat view, the IM view,
 * the group view, the offer view and the friend view — no
 * native change rides this step.
 *
 * The list view reuses the IM thread list's layout
 * ([ImPanelLayout]: the invite rows at y 48..300, BACK at y
 * 392..436) and its row shape — one list shape, drawn five
 * times now, so the views can never drift. The invite view
 * is its own layout ([GroupInviteDetailLayout]): the details
 * in the log's area, ACCEPT and DECLINE on the composer row,
 * BACK on the form's button rect — the same view shape as
 * the friend detail ([FriendDetailLayout]), so the two answer
 * views can never drift.
 *
 * Answer state: opening an invitation marks nothing — the
 * invitation is only answered by tapping ACCEPT or DECLINE,
 * and the unanswered count ([VrGroupInviteLog.totalUnanswered])
 * clears invitation by invitation as the answers land. An
 * answered invitation still opens — the wearer can see what
 * they answered — but its buttons draw dimmed and are inert:
 * the model refuses a second answer ([VrGroupInviteLog
 * .markAnswered] is a no-op on an answered session) and the
 * activity never sends one, so answering twice can never
 * join twice. While an offline invitation's capability answer
 * is in flight the buttons draw dimmed too ([answering]) —
 * the cap POST is one round trip, and a second tap in that
 * window would send the answer twice. The flat status line
 * keeps naming the latest invitation + the unanswered count;
 * the count clears as the wearer answers, and the group
 * view's INVITES badge is the same count, so the wearer sees
 * it before opening the panel.
 *
 * The group's name is not in the invitation (see
 * [VrGroupInvite.kt]) — the detail shows it once the
 * group-profile lookup (step 52, docs/M6-GROUP-PROFILE.md)
 * answers, and reads "GROUP: ..." until then, never an
 * invented name; the list rows prefix it the same way.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many group invitations the list shows — the newest ones, latest first. */
const val GROUP_INVITE_PANEL_VISIBLE_INVITES: Int = 9

/** Which group-invite view the panel shows — the invite list, or one invitation. */
enum class GroupInvitePanelMode {
    LIST,
    INVITE,
}

/**
 * One snapshot of the group-invite view, as the panel draws
 * it. [mode] picks the view: LIST draws [invites] (the
 * visible slice of the log, latest first — [VrGroupInviteLog
 * .listedInvites]); INVITE draws [invite] (the open
 * invitation, or null when the log cleared under it — the
 * activity falls back to the list) with its ACCEPT / DECLINE
 * buttons. [groupNames] is the resolved group names by group
 * id (step 52 — [VrGroupProfiles]): the list rows prefix
 * them and the detail shows them, so a name resolving while
 * the view is open renames the rows at once, and an
 * unresolved group reads without a prefix, never a UUID.
 * [answering] is true while an offline invitation's
 * capability answer is in flight — the buttons draw dimmed
 * and are inert until it lands. [hover] is the loop thread's
 * live hover. [status] is the one-line confirmation /
 * refusal shown at the bottom.
 */
data class GroupInvitePanelState(
    val mode: GroupInvitePanelMode,
    val invites: List<GroupInviteEntry> = emptyList(),
    val invite: GroupInviteEntry? = null,
    val groupNames: Map<UUID, String> = emptyMap(),
    val answering: Boolean = false,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
)

/**
 * The group invitations in list order: the invitation that
 * arrived last first, then the rest newest-created first. The
 * log carries the arrival time on each entry
 * ([GroupInviteEntry.atEpochMs], M6 step 174), but the list
 * still orders by the map's insertion order reversed — an
 * invitation is created by its first arrival, so insertion
 * order is first-arrival order, and a re-offer refreshes the
 * entry in place. An empty log lists nothing.
 */
fun VrGroupInviteLog.listedInvites(): List<GroupInviteEntry> {
    val ordered = entries.values.toList()
    if (ordered.isEmpty()) return ordered
    val latest = latestSessionId?.let { entries[it] }
    val rest = ordered.filter { it.sessionId != latestSessionId }.asReversed()
    return if (latest != null) listOf(latest) + rest else rest
}

/** One hit of the invite list — an invite row (by visible index) or BACK. */
sealed interface GroupInvitePanelHit {
    /** A tap on the [index]-th visible invite row — opens that invitation. */
    data class InviteRow(val index: Int) : GroupInvitePanelHit
    /** BACK — returns to the group view. */
    object Back : GroupInvitePanelHit
}

/**
 * The invite list's hit test — the IM thread list's layout
 * ([ImPanelLayout]), shared by design: the same 1024×512
 * panel, the same nine rows at 28 px pitch, the same BACK
 * rect, so the five lists can never drift. The hit type is
 * the invite's own ([GroupInvitePanelHit]) so the activity's
 * `when` reads as invites, not threads.
 */
object GroupInvitePanelLayout {
    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). BACK wins
     * over a row — the rects do not overlap, so the order is
     * only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): GroupInvitePanelHit? {
        return when (val hit = ImPanelLayout.hitAt(u, v)) {
            null -> null
            ImPanelHit.Back -> GroupInvitePanelHit.Back
            is ImPanelHit.ThreadRow -> GroupInvitePanelHit.InviteRow(hit.index)
        }
    }
}

/** One hit of the invite detail — ACCEPT, DECLINE, or BACK. */
sealed interface GroupInviteDetailHit {
    /** ACCEPT — answers the open invitation yes (inert once answered, or while its answer is in flight). */
    object Accept : GroupInviteDetailHit
    /** DECLINE — answers the open invitation no (inert once answered, or while its answer is in flight). */
    object Decline : GroupInviteDetailHit
    /** BACK — returns to the invite list. */
    object Back : GroupInviteDetailHit
}

/**
 * The invite detail's layout in panel fractions — the one
 * definition the rasterizer draws and [hitAt] hit-tests. The
 * panel is 1024×512 by default (VrPanelGeometry.DEFAULT); the
 * fractions are the 1024×512 pixel layout (the details at y
 * 48..300 — the chat log's area, five lines at 28 px pitch —
 * ACCEPT / DECLINE at y 320..372, the composer's row, BACK at
 * y 392..436, the form's button rect, the status line at y
 * 478), so the layout survives any panel size. The rects are
 * the friend detail's ([FriendDetailLayout]) — the same view
 * shape, so the two answer views can never drift.
 */
object GroupInviteDetailLayout {
    /** The invitation details' area — four lines at 28 px pitch, 14 px type. */
    val detailArea = PanelRect(0.0469f, 0.0938f, 0.9062f, 0.4922f)
    /** ACCEPT — left half of the composer row. */
    val acceptButton = PanelRect(0.0469f, 0.625f, 0.4297f, 0.1016f)
    /** DECLINE — right half of the composer row. */
    val declineButton = PanelRect(0.5234f, 0.625f, 0.4297f, 0.1016f)
    /** BACK — centred under the answer row, the form's button rect. */
    val backButton = PanelRect(0.3828f, 0.7656f, 0.2344f, 0.0859f)

    /**
     * The detail hit at a click's UV, or null when the click
     * lands on no hit (title, details, gaps, status line).
     * BACK wins over an answer — the rects do not overlap, so
     * the order is only a guard. A non-finite UV is no hit,
     * never a crash.
     */
    fun hitAt(u: Float, v: Float): GroupInviteDetailHit? {
        if (!u.isFinite() || !v.isFinite()) return null
        if (backButton.contains(u, v)) return GroupInviteDetailHit.Back
        if (acceptButton.contains(u, v)) return GroupInviteDetailHit.Accept
        if (declineButton.contains(u, v)) return GroupInviteDetailHit.Decline
        return null
    }
}

/**
 * Renders the group-invite view into RGBA8 pixels, top row
 * first — the same convention as the form, the keyboard, the
 * capture view, the chat view, the IM view, the group view,
 * the offer view and the friend view, so the upload swizzles
 * R↔B for a BGRA runtime exactly like the copy does. [width]
 * / [height] must be positive (a programming error throws);
 * any size works — the layout is fractional, the font scales
 * with the height.
 *
 * LIST: one row per invitation — the group name when the
 * lookup answered it, then the inviter plus the message
 * ([GroupInviteEntry.describe] with the resolved name — an
 * unresolved group reads without a prefix, never a UUID),
 * with the answer state while answered (" (ACCEPTED)" /
 * " (DECLINED)") — unanswered rows bright, answered rows
 * dim, so the eye finds the unanswered first; or the empty
 * hint when no invitation exists yet, so an empty log reads
 * as empty, never as a broken panel.
 * INVITE: the invitation's details — GROUP (the resolved
 * name, or "..." while the lookup has not answered — the
 * dots are ASCII, so the panel font carries them), FROM,
 * MESSAGE (the grid's own text, or "—" when the grid sent
 * none), FEE ("L$ 300", or "FREE" when joining costs
 * nothing) and STATUS (PENDING / ACCEPTED / DECLINED) — with
 * ACCEPT and DECLINE side by side and BACK under them; the
 * answer buttons draw teal while the invitation is
 * unanswered and dimmed once it is answered (or while its
 * capability answer is in flight), so an answered
 * invitation never reads as answerable. A row longer than
 * the invite area clips to its prefix; a status longer than
 * the panel clips to its centred prefix.
 */
fun renderGroupInvitePanelPixels(
    state: GroupInvitePanelState,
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

    if (state.mode == GroupInvitePanelMode.INVITE) {
        val invite = state.invite
        // Title, centred.
        drawTextCentred(
            pixels, width, height, "GROUP INVITE", titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )
        if (invite != null) {
            // The details: GROUP, FROM, MESSAGE, FEE, STATUS —
            // one line each in the log's area. The group name is
            // the lookup's answer (step 52); while it has not
            // landed the line reads "GROUP: ..." — the dots are
            // ASCII, so the panel font carries them — never an
            // invented name and never a UUID. The message is the
            // grid's own text; when the grid sent none the line
            // reads "—", never an invented message.
            val (lx, ly, lw) = intArrayOf(
                (GroupInviteDetailLayout.detailArea.x * width).toInt(),
                (GroupInviteDetailLayout.detailArea.y * height).toInt(),
                (GroupInviteDetailLayout.detailArea.w * width).toInt(),
            )
            val linePitch = pxScale(14, height) * 2
            val maxChars = max(1, lw / (6 * lineScale))
            val lines = listOf(
                "GROUP: ${state.groupNames[invite.groupId] ?: "..."}",
                "FROM: ${invite.fromName}",
                "MESSAGE: ${invite.text.ifBlank { "—" }}",
                "FEE: ${invite.feeLine()}",
                "STATUS: ${invite.answer}",
            )
            lines.forEachIndexed { i, line ->
                val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
                drawText(
                    pixels, width, height, line.take(maxChars),
                    lineScale, lx, y, VALUE_TEXT,
                )
            }
            // ACCEPT / DECLINE: teal while the invitation waits
            // for an answer, dimmed once it is answered (or
            // while its capability answer is in flight) — an
            // answered invitation never reads as answerable, and
            // the dim is the same fill the chat view's SEND
            // wears while its draft is blank.
            val inert = invite.isAnswered || state.answering
            val (ax, ay, aw, ah) = intArrayOf(
                (GroupInviteDetailLayout.acceptButton.x * width).toInt(),
                (GroupInviteDetailLayout.acceptButton.y * height).toInt(),
                (GroupInviteDetailLayout.acceptButton.w * width).toInt(),
                (GroupInviteDetailLayout.acceptButton.h * height).toInt(),
            )
            val acceptHovered = !inert &&
                (state.hover?.let { GroupInviteDetailLayout.acceptButton.contains(it.u, it.v) } ?: false)
            fillRect(
                pixels, width, height, ax, ay, aw, ah,
                when {
                    inert -> BUTTON_FILL_BUSY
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
                (GroupInviteDetailLayout.declineButton.x * width).toInt(),
                (GroupInviteDetailLayout.declineButton.y * height).toInt(),
                (GroupInviteDetailLayout.declineButton.w * width).toInt(),
                (GroupInviteDetailLayout.declineButton.h * height).toInt(),
            )
            val declineHovered = !inert &&
                (state.hover?.let { GroupInviteDetailLayout.declineButton.contains(it.u, it.v) } ?: false)
            fillRect(
                pixels, width, height, dx, dy, dw, dh,
                when {
                    inert -> BUTTON_FILL_BUSY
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
            (GroupInviteDetailLayout.backButton.x * width).toInt(),
            (GroupInviteDetailLayout.backButton.y * height).toInt(),
            (GroupInviteDetailLayout.backButton.w * width).toInt(),
            (GroupInviteDetailLayout.backButton.h * height).toInt(),
        )
        val backHovered = state.hover?.let { GroupInviteDetailLayout.backButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, bx, by, bw, bh, if (backHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (backHovered) {
            drawRectOutline(pixels, width, height, bx, by, bw, bh, pxScale(2, height), HOVER_OUTLINE)
        }
        val backY = by + (bh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "BACK", valueScale, bx + bw / 2, backY, BUTTON_TEXT)
    } else {
        // Title, centred.
        drawTextCentred(
            pixels, width, height, "GROUP INVITES", titleScale,
            width / 2, (0.039f * height).toInt(), TITLE_TEXT,
        )

        // The invitations: one row each, latest first — or the
        // empty hint when nobody has invited us yet.
        val (lx, ly, lw, lh) = intArrayOf(
            (ImPanelLayout.threadArea.x * width).toInt(),
            (ImPanelLayout.threadArea.y * height).toInt(),
            (ImPanelLayout.threadArea.w * width).toInt(),
            (ImPanelLayout.threadArea.h * height).toInt(),
        )
        val linePitch = pxScale(14, height) * 2
        if (state.invites.isEmpty()) {
            drawTextCentred(
                pixels, width, height, "NO GROUP INVITES YET", lineScale,
                lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
            )
        } else {
            val maxChars = max(1, lw / (6 * lineScale))
            val shown = state.invites.take(GROUP_INVITE_PANEL_VISIBLE_INVITES)
            shown.forEachIndexed { i, invite ->
                val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
                val row = buildString {
                    append(invite.describe(state.groupNames[invite.groupId]))
                    when (invite.answer) {
                        GroupInviteAnswerState.ACCEPTED -> append(" (ACCEPTED)")
                        GroupInviteAnswerState.DECLINED -> append(" (DECLINED)")
                        GroupInviteAnswerState.PENDING -> {}
                    }
                }
                // Unanswered rows draw bright, answered rows dim
                // — the eye finds the unanswered first, and an
                // answered row never shouts.
                drawText(
                    pixels, width, height, row.take(maxChars),
                    lineScale, lx, y,
                    if (invite.isAnswered) LABEL_TEXT else VALUE_TEXT,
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

        // SAVE (M6 step 174 — docs/M6-OFFER-EXPORT.md):
        // bottom-left of BACK, the chat view's SAVE fill rule —
        // dimmed (BUTTON_FILL_BUSY) while the log is empty, the
        // button's own guard, teal while there is a log to save.
        val (sx, sy, sw, sh) = intArrayOf(
            (ImPanelLayout.saveButton.x * width).toInt(),
            (ImPanelLayout.saveButton.y * height).toInt(),
            (ImPanelLayout.saveButton.w * width).toInt(),
            (ImPanelLayout.saveButton.h * height).toInt(),
        )
        val saveHovered = state.hover?.let { ImPanelLayout.saveButton.contains(it.u, it.v) } ?: false
        val saveFill = when {
            state.invites.isEmpty() -> BUTTON_FILL_BUSY
            saveHovered -> BUTTON_FILL_HOVER
            else -> BUTTON_FILL
        }
        fillRect(pixels, width, height, sx, sy, sw, sh, saveFill)
        if (saveHovered) {
            drawRectOutline(pixels, width, height, sx, sy, sw, sh, pxScale(2, height), HOVER_OUTLINE)
        }
        val saveY = sy + (sh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "SAVE", valueScale, sx + sw / 2, saveY, BUTTON_TEXT)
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
