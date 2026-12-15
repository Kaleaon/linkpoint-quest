package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.CHAT_SESSION_INVITE_PANEL_VISIBLE
import app.linkpoint.quest.xr.ChatSessionInviteEntry
import app.linkpoint.quest.xr.ChatSessionInvitePanelHit
import app.linkpoint.quest.xr.ChatSessionInvitePanelLayout
import app.linkpoint.quest.xr.ChatSessionInvitePanelState
import app.linkpoint.quest.xr.ImPanelLayout
import app.linkpoint.quest.xr.PanelRect
import app.linkpoint.quest.xr.VrChatSessionInviteLog
import app.linkpoint.quest.xr.chatSessionInviteAcceptLabel
import app.linkpoint.quest.xr.chatSessionInvitePageCount
import app.linkpoint.quest.xr.chatSessionInvitePageDown
import app.linkpoint.quest.xr.chatSessionInvitePageRows
import app.linkpoint.quest.xr.chatSessionInvitePageUp
import app.linkpoint.quest.xr.chatSessionInviteTitle
import app.linkpoint.quest.xr.listedChatSessionInvites
import app.linkpoint.quest.xr.renderChatSessionInvitePanelPixels
import app.linkpoint.quest.xr.resolvedChatSessionInviteSelection
import app.linkpoint.quest.xr.rowText
import app.linkpoint.quest.xr.selectLine
import java.util.UUID

/**
 * ProbeHarness section 431 (M6 step 377) lives
 * in its own file, like sections 332-430:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: step 376 answered the latest
 * chat-session invitation only, so older ones
 * surfaced only as the latest cleared. Now the
 * pending list shows them all, latest first,
 * paged nine at a time, with a selection the
 * wearer moves by row tap and ACCEPT / DISMISS
 * answering the selected one. Docs:
 * docs/M6-CHAT-SESSION-INVITE-LIST.md.
 */
internal fun chatSessionInviteListChecks() {
    val from = UUID.randomUUID()
    fun invite(name: String, message: String = "", voice: Boolean = false) =
        ChatSessionInviteEntry(UUID.randomUUID(), from, name, message, voice)
    val first = invite("Pyn", "join us")
    val second = invite("Sen", "", voice = true)
    val third = invite("Jorge", "conference?")
    val log = VrChatSessionInviteLog.EMPTY
        .appended(first).appended(second).appended(third)

    // --- 431. M6, pending chat-session invite list, step 377
    check("listed latest first, then newest-arrived first; empty lists nothing") {
        log.listedChatSessionInvites() == listOf(third, second, first) &&
            VrChatSessionInviteLog.EMPTY.listedChatSessionInvites().isEmpty()
    }
    check("pages run nine a page, at least one, rows clamp a stale page") {
        val many = (1..20).map { invite("Resident$it") }
        chatSessionInvitePageCount(emptyList()) == 1 &&
            chatSessionInvitePageCount(many) == 3 &&
            chatSessionInvitePageRows(many, 0).size == CHAT_SESSION_INVITE_PANEL_VISIBLE &&
            chatSessionInvitePageRows(many, 2).size == 2 &&
            chatSessionInvitePageRows(many, 99) == chatSessionInvitePageRows(many, 2) &&
            chatSessionInvitePageRows(many, -1) == chatSessionInvitePageRows(many, 0) &&
            chatSessionInvitePageRows(emptyList(), 0).isEmpty()
    }
    check("page up/down stop at either end") {
        chatSessionInvitePageUp(0) == 0 && chatSessionInvitePageUp(2) == 1 &&
            chatSessionInvitePageDown(0, 20) == 1 &&
            chatSessionInvitePageDown(2, 20) == 2 &&
            chatSessionInvitePageDown(0, 0) == 0 &&
            chatSessionInvitePageDown(0, 9) == 0
    }
    check("title carries the count and the page") {
        chatSessionInviteTitle(0, 0, 1) == "CHAT INVITES" &&
            chatSessionInviteTitle(3, 0, 1) == "CHAT INVITES (3)" &&
            chatSessionInviteTitle(20, 1, 3) == "CHAT INVITES (20) (2/3)"
    }
    check("selection resolves: standing, stale to latest, empty to nothing") {
        resolvedChatSessionInviteSelection(log, first.sessionId) == first &&
            resolvedChatSessionInviteSelection(log, UUID.randomUUID()) == third &&
            resolvedChatSessionInviteSelection(log, null) == third &&
            resolvedChatSessionInviteSelection(
                VrChatSessionInviteLog.EMPTY, first.sessionId,
            ) == null &&
            // The selected one answered/dismissed: the
            // latest remaining takes the selection.
            resolvedChatSessionInviteSelection(
                log.without(third.sessionId), third.sessionId,
            ) == second
    }
    check("row text marks the selection, the voice form and the message") {
        first.rowText(selected = true) == "> Pyn: join us" &&
            first.rowText(selected = false) == "  Pyn: join us" &&
            second.rowText(selected = true) == "> Sen (VOICE)" &&
            invite("").rowText(selected = false).isNotBlank()
    }
    check("select line names the inviter and message, then the ACCEPT tap") {
        first.selectLine() == "CHAT INVITE FROM Pyn: join us - TAP ACCEPT" &&
            second.selectLine() == "CHAT INVITE FROM Sen - TAP ACCEPT"
    }
    check("accept label: ACCEPT, ACCEPT? armed, ACCEPTING in flight") {
        chatSessionInviteAcceptLabel(armed = false, accepting = false) == "ACCEPT" &&
            chatSessionInviteAcceptLabel(armed = true, accepting = false) == "ACCEPT?" &&
            chatSessionInviteAcceptLabel(armed = true, accepting = true) == "ACCEPTING" &&
            chatSessionInviteAcceptLabel(armed = false, accepting = true) == "ACCEPTING"
    }
    check("layout rects sit inside the panel and touch no other rect") {
        fun disjoint(a: PanelRect, b: PanelRect) =
            a.x + a.w <= b.x || b.x + b.w <= a.x ||
                a.y + a.h <= b.y || b.y + b.h <= a.y
        val rects = listOf(
            ImPanelLayout.threadArea,
            ChatSessionInvitePanelLayout.acceptButton,
            ChatSessionInvitePanelLayout.dismissButton,
            ChatSessionInvitePanelLayout.prevButton,
            ImPanelLayout.backButton,
            ChatSessionInvitePanelLayout.nextButton,
        )
        rects.all { it.x >= 0f && it.y >= 0f && it.x + it.w <= 1f && it.y + it.h <= 1f } &&
            rects.indices.all { i ->
                rects.indices.all { j -> i == j || disjoint(rects[i], rects[j]) }
            }
    }
    check("hit test reads rows, answer buttons, paging and BACK; gaps and NaN miss") {
        fun centre(rect: PanelRect) = (rect.x + rect.w / 2) to (rect.y + rect.h / 2)
        val (ax, ay) = centre(ChatSessionInvitePanelLayout.acceptButton)
        val (dx, dy) = centre(ChatSessionInvitePanelLayout.dismissButton)
        val (px, py) = centre(ChatSessionInvitePanelLayout.prevButton)
        val (nx, ny) = centre(ChatSessionInvitePanelLayout.nextButton)
        val (bx, by) = centre(ImPanelLayout.backButton)
        ChatSessionInvitePanelLayout.hitAt(ax, ay) == ChatSessionInvitePanelHit.Accept &&
            ChatSessionInvitePanelLayout.hitAt(dx, dy) == ChatSessionInvitePanelHit.Dismiss &&
            ChatSessionInvitePanelLayout.hitAt(px, py) == ChatSessionInvitePanelHit.Prev &&
            ChatSessionInvitePanelLayout.hitAt(nx, ny) == ChatSessionInvitePanelHit.Next &&
            ChatSessionInvitePanelLayout.hitAt(bx, by) == ChatSessionInvitePanelHit.Back &&
            ChatSessionInvitePanelLayout.hitAt(0.5f, 0.12f) ==
            ChatSessionInvitePanelHit.InviteRow(0) &&
            ChatSessionInvitePanelLayout.hitAt(0.5f, 0.02f) == null &&
            ChatSessionInvitePanelLayout.hitAt(Float.NaN, 0.5f) == null
    }
    check("renders empty, pending and a moved selection differently, deterministically") {
        fun pixels(state: ChatSessionInvitePanelState) =
            renderChatSessionInvitePanelPixels(state, 1024, 512)
        val listed = log.listedChatSessionInvites()
        val empty = pixels(ChatSessionInvitePanelState())
        val latestSelected = pixels(
            ChatSessionInvitePanelState(
                invites = listed, selectedSessionId = third.sessionId, totalCount = 3,
            ),
        )
        val olderSelected = pixels(
            ChatSessionInvitePanelState(
                invites = listed, selectedSessionId = first.sessionId, totalCount = 3,
            ),
        )
        empty.size == 1024 * 512 * 4 && !empty.contentEquals(latestSelected) &&
            !latestSelected.contentEquals(olderSelected) &&
            latestSelected.contentEquals(
                pixels(
                    ChatSessionInvitePanelState(
                        invites = listed,
                        selectedSessionId = third.sessionId,
                        totalCount = 3,
                    ),
                ),
            )
    }
    check("armed and accepting selections render apart from a plain selection") {
        fun pixels(armed: UUID?, accepting: Set<UUID>) =
            renderChatSessionInvitePanelPixels(
                ChatSessionInvitePanelState(
                    invites = log.listedChatSessionInvites(),
                    selectedSessionId = first.sessionId,
                    armedSessionId = armed,
                    acceptingSessionIds = accepting,
                    totalCount = 3,
                ), 1024, 512,
            )
        val plain = pixels(null, emptySet())
        val armed = pixels(first.sessionId, emptySet())
        val accepting = pixels(first.sessionId, setOf(first.sessionId))
        !plain.contentEquals(armed) && !armed.contentEquals(accepting)
    }
    check("no selection renders apart from a selection, answer buttons dimmed") {
        // The activity resolves the selection
        // against the live log before the state
        // is built (check above), so the panel
        // only ever sees a standing selection or
        // none — none dims ACCEPT / DISMISS.
        fun pixels(selected: UUID?) = renderChatSessionInvitePanelPixels(
            ChatSessionInvitePanelState(
                invites = log.listedChatSessionInvites(),
                selectedSessionId = selected,
                totalCount = 3,
            ), 1024, 512,
        )
        !pixels(null).contentEquals(pixels(first.sessionId)) &&
            pixels(null).contentEquals(pixels(null))
    }
    check("second page renders apart from the first, paging dimmed at the ends") {
        val many = (1..20).map { invite("Resident$it", "invite $it") }
        fun pixels(page: Int) = renderChatSessionInvitePanelPixels(
            ChatSessionInvitePanelState(
                invites = chatSessionInvitePageRows(many, page),
                selectedSessionId = many.first().sessionId,
                totalCount = many.size,
                listPage = page,
                listPageCount = chatSessionInvitePageCount(many),
            ), 1024, 512,
        )
        !pixels(0).contentEquals(pixels(1)) &&
            !pixels(1).contentEquals(pixels(2))
    }
}
