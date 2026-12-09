package app.linkpoint.quest.xr

import kotlin.math.max

/**
 * M6 parity, step 6 — the group session view + reply composer
 * (docs/M6-CHAT.md, step 6).
 *
 * Pure Kotlin, no Android imports: the group log step 5 built
 * ([VrGroupLog]) becomes something the wearer can read and
 * reply to while in-world. The chat view (step 2) gains a
 * GROUPS button that opens the session list; a row opens that
 * group's session — the same log + composer + SEND shape as
 * the chat view, with BACK instead of DONE — and the composer
 * opens the VR keyboard on the group draft
 * ([LoginFormField.GROUP]). The panel is the same quad
 * swapchain, the same panel geometry, the same laser +
 * trigger-click pointer as the form, the keyboard, the capture
 * view, the chat view and the IM view — no native change rides
 * this step.
 *
 * The session view reuses the chat view's layout and
 * rasterizer ([ChatPanelLayout] + [renderChatPanelPixels]
 * with the group's display name as the title and BACK for
 * DONE) — one log + composer shape, drawn three times now, so
 * the views can never drift. The list view reuses the IM
 * thread list's layout ([ImPanelLayout]: the session rows at
 * y 48..300, BACK at y 392..436) and its row shape — one list
 * shape, drawn twice.
 *
 * Read state: opening a session marks it read — the wearer is
 * looking at it — and lines arriving while it is open are
 * marked read at once, like the chat panel (step 2) and the IM
 * thread (step 4). Opening the list marks nothing read: the
 * wearer has not read any session yet. The flat status line
 * keeps naming the latest group line + the total unread count;
 * the count clears session by session as the wearer opens
 * them. The chat view's GROUPS badge is the same count, so the
 * wearer sees it before opening the panel.
 *
 * The group-name resolution rides with this step: the region
 * connect's onAgentGroupData listener (docs/M6-CHAT.md) names
 * the sessions from the wearer's group list
 * (AgentGroupDataUpdate) — [VrGroupLog.applyGroupData] — so a
 * session shows its real name once the grid has given it, and
 * "Group chat" only while unnamed.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** How many sessions the list shows — the newest ones, latest first. */
const val GROUP_PANEL_VISIBLE_SESSIONS: Int = 9

/** How many lines the session view shows — the newest ones, oldest first. */
const val GROUP_PANEL_VISIBLE_LINES: Int = 9

/** Which group view the panel shows — the session list, or one session. */
enum class GroupPanelMode {
    LIST,
    SESSION,
}

/**
 * One snapshot of the group view, as the panel draws it.
 * [mode] picks the view: LIST draws [sessions] (the visible
 * slice of the log, latest first — [VrGroupLog
 * .listedSessions]); SESSION draws [lines] (the visible slice
 * of the open session — [GroupSession.panelLines]) under the
 * group's display name, with the reply composer. [draft] is
 * the unsent reply text and [cursor] its caret (0 is before
 * the first character, [draft].length is after the last; out of
 * range clamps in the rasterizer). [hover] is the loop
 * thread's live hover. [status] is the one-line confirmation /
 * refusal shown at the bottom.
 */
data class GroupPanelState(
    val mode: GroupPanelMode,
    val sessions: List<GroupSession> = emptyList(),
    val groupName: String = "",
    val lines: List<GroupLine> = emptyList(),
    val draft: String = "",
    val cursor: Int = 0,
    val hover: LoginFormHover? = null,
    val status: String = "",
    val statusError: Boolean = false,
    /**
     * How many group invitations still wait for an answer
     * (M6 step 51): the INVITES button on the session list
     * wears the count as its badge while any wait, so the
     * wearer sees it before opening the list.
     */
    val inviteCount: Int = 0,
    /**
     * The LEAVE button's label on the session view (M6 step
     * 54 — leaving a group, docs/M6-GROUP-LEAVE.md): "LEAVE",
     * "LEAVE?" while the arm is live, "LEAVING" while the
     * grid's answer is in flight. Null draws nothing — the
     * list view has no session to leave. [leaveArmed] says
     * the arm is live, so the button draws lit.
     */
    val leaveLabel: String? = null,
    val leaveArmed: Boolean = false,
    /**
     * The MUTE button's label on the session view (M6 step
     * 63 — mute a group, docs/M6-MUTE-GROUP.md): "MUTE",
     * or "MUTED" while the session's group is muted.
     * Null draws nothing — the list view has no session
     * to mute. [muteDimmed] says the group is muted, so
     * the button draws dimmed, like the profile view's
     * MUTED button (M6 step 53).
     */
    val muteLabel: String? = null,
    val muteDimmed: Boolean = false,
    /**
     * The scrollback page the session shows (M6 step 157 —
     * docs/M6-IM-GROUP-SCROLLBACK.md) — page 0 is the
     * newest page, and [pageCount] is how many pages the
     * session holds. [showScrollback] says the paging row
     * draws: the session view only — the list view leaves
     * it false and keeps its nine rows, so a caller that
     * never passes these three fields renders exactly as
     * before. The same three fields the chat view gained
     * in step 156, on the same model.
     */
    val page: Int = 0,
    val pageCount: Int = 1,
    val showScrollback: Boolean = false,
    /**
     * The open session holds no lines (M6 step 161) — the
     * session view's SAVE button draws dimmed, the flat
     * viewer's `enabled = filtered.isNotEmpty()`. The
     * list view never passes it: it draws no SAVE.
     */
    val saveDimmed: Boolean = false,
)

/** The log lines this session view shows — the newest [GROUP_PANEL_VISIBLE_LINES], oldest first. */
fun GroupSession.panelLines(): List<GroupLine> = lines.takeLast(GROUP_PANEL_VISIBLE_LINES)

/**
 * The sessions in list order: the session that spoke last
 * first, then the rest newest-created first. The log holds no
 * per-session timestamp, so "newest-created" is the map's
 * insertion order reversed — a session is created by its first
 * message, so insertion order is first-message order. An empty
 * log lists nothing.
 */
fun VrGroupLog.listedSessions(): List<GroupSession> {
    val ordered = sessions.values.toList()
    if (ordered.isEmpty()) return ordered
    val latest = latestSessionId?.let { sessions[it] }
    val rest = ordered.filter { it.sessionId != latestSessionId }.asReversed()
    return if (latest != null) listOf(latest) + rest else rest
}

/** One hit of the session list — a session row (by visible index) or BACK. */
sealed interface GroupPanelHit {
    /** A tap on the [index]-th visible session row — opens that session. */
    data class SessionRow(val index: Int) : GroupPanelHit
    /** BACK — returns to the chat view. */
    object Back : GroupPanelHit
}

/**
 * The session list's hit test — the IM thread list's layout
 * ([ImPanelLayout]), shared by design: the same 1024×512
 * panel, the same nine rows at 28 px pitch, the same BACK
 * rect, so the two lists can never drift. The hit type is the
 * group's own ([GroupPanelHit]) so the activity's `when` reads
 * as groups, not threads.
 */
object GroupPanelLayout {
    /**
     * The list hit at a click's UV, or null when the click
     * lands on no hit (title, gaps, status line). BACK wins
     * over a row — the rects do not overlap, so the order is
     * only a guard. A non-finite UV is no hit, never a crash.
     */
    fun hitAt(u: Float, v: Float): GroupPanelHit? {
        return when (val hit = ImPanelLayout.hitAt(u, v)) {
            null -> null
            ImPanelHit.Back -> GroupPanelHit.Back
            is ImPanelHit.ThreadRow -> GroupPanelHit.SessionRow(hit.index)
        }
    }
}

/**
 * Renders the group view into RGBA8 pixels, top row first —
 * the same convention as the form, the keyboard, the capture
 * view, the chat view and the IM view, so the upload swizzles
 * R↔B for a BGRA runtime exactly like the copy does. [width]
 * / [height] must be positive (a programming error throws);
 * any size works — the layout is fractional, the font scales
 * with the height.
 *
 * LIST: one row per session — the group's display name (its
 * real name once the grid has given it, "Group chat" while
 * unnamed), the unread count while any, and the latest line as
 * its preview — unread rows bright, read rows dim, so the eye
 * finds the unread first; or the empty hint when no session
 * exists yet, so an empty log reads as empty, never as a
 * broken panel. SESSION: the chat view's rasterizer with the
 * group's display name as the title and BACK for DONE, and no
 * IMS / GROUPS button — the session view is already inside the
 * groups. A row longer than the session area clips to its
 * prefix; a draft longer than the composer box windows to the
 * cursor (the window follows the caret so it stays visible); a
 * status longer than the panel clips to its centred prefix.
 */
fun renderGroupPanelPixels(
    state: GroupPanelState,
    width: Int,
    height: Int,
): ByteArray {
    require(width > 0) { "panel pixel width must be positive, was $width" }
    require(height > 0) { "panel pixel height must be positive, was $height" }
    if (state.mode == GroupPanelMode.SESSION) {
        return renderChatPanelPixels(
            ChatPanelState(
                lines = state.lines.map { line ->
                    // The session's lines are GroupLines; the
                    // chat rasterizer draws ChatLines — the same
                    // "Name: text" shape, rebuilt here so the
                    // session view and the chat view draw one
                    // shape. An own line renders with our name,
                    // like anyone else's. The speaker's id rides
                    // the conversion (M6 step 173), so the
                    // session view's line tap reads the same
                    // profileId the chat view's tap reads.
                    line.toChatLine()
                },
                draft = state.draft,
                cursor = state.cursor,
                hover = state.hover,
                status = state.status,
                statusError = state.statusError,
                // Scrollback (M6 step 157): the session pages
                // its lines in eights, the paging row in the
                // log area's ninth row — the chat view's
                // step-156 shape, passed straight through.
                page = state.page,
                pageCount = state.pageCount,
                showScrollback = state.showScrollback,
                // SAVE (M6 step 161): the session view's SAVE
                // exports this session's log — dimmed while
                // the session holds no lines.
                saveDimmed = state.saveDimmed,
            ),
            width, height,
            title = state.groupName.ifBlank { GROUP_FALLBACK_NAME },
            doneLabel = "BACK",
            showImButton = false,
            // SAVE (M6 step 161): the session view draws SAVE
            // at the bottom-row BALANCE gap — the centred
            // title is the group's display name, and a name of
            // five characters already draws over the title-row
            // SAVE rect.
            saveInBottomGap = true,
            leaveLabel = state.leaveLabel,
            leaveArmed = state.leaveArmed,
            muteLabel = state.muteLabel,
            muteDimmed = state.muteDimmed,
        )
    }
    val pixels = ByteArray(width * height * 4)
    val titleScale = pxScale(4, height)
    val lineScale = pxScale(2, height)
    val valueScale = pxScale(3, height)
    val statusScale = pxScale(2, height)

    // The shared background: gradient + accent border.
    drawPanelBackground(pixels, width, height)

    // Title, centred.
    drawTextCentred(
        pixels, width, height, "GROUPS", titleScale,
        width / 2, (0.039f * height).toInt(), TITLE_TEXT,
    )

    // The sessions: one row each, latest first — or the empty
    // hint when nobody has messaged yet.
    val (lx, ly, lw, lh) = intArrayOf(
        (ImPanelLayout.threadArea.x * width).toInt(),
        (ImPanelLayout.threadArea.y * height).toInt(),
        (ImPanelLayout.threadArea.w * width).toInt(),
        (ImPanelLayout.threadArea.h * height).toInt(),
    )
    val linePitch = pxScale(14, height) * 2
    if (state.sessions.isEmpty()) {
        drawTextCentred(
            pixels, width, height, "NO GROUPS YET", lineScale,
            lx + lw / 2, ly + (lh - 7 * lineScale) / 2, LABEL_TEXT,
        )
    } else {
        val maxChars = max(1, lw / (6 * lineScale))
        val shown = state.sessions.take(GROUP_PANEL_VISIBLE_SESSIONS)
        shown.forEachIndexed { i, session ->
            val y = ly + i * linePitch + (linePitch - 7 * lineScale) / 2
            val preview = session.lastLine?.text ?: ""
            val row = buildString {
                append(session.displayName())
                if (session.unread > 0) append(" (${session.unread})")
                if (preview.isNotEmpty()) append(": $preview")
            }
            // Unread rows draw bright, read rows dim — the eye
            // finds the unread first, and a read row never
            // shouts.
            drawText(
                pixels, width, height, row.take(maxChars),
                lineScale, lx, y,
                if (session.unread > 0) VALUE_TEXT else LABEL_TEXT,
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

    // INVITES (M6 step 51): the group-invite list lives under
    // the rows, bottom-left of BACK — badged with the
    // unanswered count while any invitation waits, so the
    // wearer sees at a glance whether anyone has invited them.
    // List-only: the session view never draws it.
    run {
        val (fx, fy, fw, fh) = intArrayOf(
            (ImPanelLayout.invitesButton.x * width).toInt(),
            (ImPanelLayout.invitesButton.y * height).toInt(),
            (ImPanelLayout.invitesButton.w * width).toInt(),
            (ImPanelLayout.invitesButton.h * height).toInt(),
        )
        val invitesHovered = state.hover?.let { ImPanelLayout.invitesButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, fx, fy, fw, fh, if (invitesHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (invitesHovered) {
            drawRectOutline(pixels, width, height, fx, fy, fw, fh, pxScale(2, height), HOVER_OUTLINE)
        }
        val invitesCount = if (state.inviteCount > 99) "99+" else state.inviteCount.toString()
        val invitesLabel = if (state.inviteCount > 0) "INVITES ($invitesCount)" else "INVITES"
        val invitesY = fy + (fh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, invitesLabel, valueScale, fx + fw / 2, invitesY, BUTTON_TEXT)
    }

    // MEMBERSHIP (M6 step 55): the membership list lives
    // under the rows, bottom-right of BACK, mirroring
    // INVITES — the group view is the groups hub, and the
    // chat view is full. List-only: the session view never
    // draws it.
    run {
        val (mx, my, mw, mh) = intArrayOf(
            (MembershipPanelLayout.membershipButton.x * width).toInt(),
            (MembershipPanelLayout.membershipButton.y * height).toInt(),
            (MembershipPanelLayout.membershipButton.w * width).toInt(),
            (MembershipPanelLayout.membershipButton.h * height).toInt(),
        )
        val membershipHovered = state.hover?.let { MembershipPanelLayout.membershipButton.contains(it.u, it.v) } ?: false
        fillRect(pixels, width, height, mx, my, mw, mh, if (membershipHovered) BUTTON_FILL_HOVER else BUTTON_FILL)
        if (membershipHovered) {
            drawRectOutline(pixels, width, height, mx, my, mw, mh, pxScale(2, height), HOVER_OUTLINE)
        }
        val membershipY = my + (mh - 7 * valueScale) / 2
        drawTextCentred(pixels, width, height, "MEMBERSHIP", valueScale, mx + mw / 2, membershipY, BUTTON_TEXT)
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
