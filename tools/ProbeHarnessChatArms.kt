package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 935 (M6 step 881)
 * lives in its own file, like sections
 * 332-934. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 880's candidate — the same
 * transient family in remaining chat-view
 * switches (chat composer/filter arms across
 * panel switches and landings writing chat
 * status over a switch), for state judging
 * neither identity nor generation. Already
 * stood, now pinned: the draft stands across
 * close/open/sub-views and clears on SEND,
 * Exit VR and fresh login; the filter stands
 * across sub-views and clears on close, fresh
 * open and login, its keyboard field cleared
 * by the close; export/balance landings judge
 * generation+session / line+clock. The real
 * set: the chat status survived the panel
 * close (filter count / TYPE TEXT / SENT over
 * the reopened whole log), a SAVE landing
 * wrote over a close/reopen judging neither
 * switch, and clearing the status naively
 * would strand the balance ask's narration.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-CHAT-ARMS.md.
 */
internal fun chatArmsChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    fun count(needle: String) =
        activity.split(needle).size - 1
    fun block(marker: String, span: Int): String {
        val at = activity.indexOf(marker)
        return if (at < 0) "" else
            activity.substring(at, minOf(at + span, activity.length))
    }

    // --- 935. M6, chat arms, step 881
    // (docs/M6-CHAT-ARMS.md).
    check("chat arms: doc referenced") {
        activity.contains("M6-CHAT-ARMS")
    }
    check("chat arms: panel close clears status, bumps export") {
        block("Step 881 — the chat status goes", 1400).let {
            it.contains("chatStatus = \"\"") &&
                it.contains("chatStatusError = false") &&
                it.contains("chatExportGeneration++")
        }
    }
    check("chat arms: fresh open mirrors, re-stands balance ask") {
        block("Step 881: the fresh open mirrors", 900).let {
            it.contains("balanceRequestedAtMs != 0L") &&
                it.contains("chatStatus = BALANCE_STATUS_ASKING") &&
                it.contains("chatStatus = \"\"")
        }
    }
    check("chat arms: export landing judges generation+session") {
        block("M6 step 855: judged before any", 700).let {
            it.contains("logExportLandingStands(") &&
                it.contains("chatExportGeneration") &&
                it.contains("viewerSession === ownerSession")
        }
    }
    check("chat arms: balance landing and timeout judge line+clock") {
        activity.contains("balanceRefreshStatusAfterLanding(") &&
            activity.contains("balanceRefreshExpired(balanceRequestedAtMs, nowMs)") &&
            block("881: the close clears the", 500)
                .contains("the clock stands")
    }
    check("chat arms: draft stands close, clears send/exit/login") {
        activity.contains("The draft stands: closing") &&
            count("chatDraft = \"\"") >= 3 &&
            activity.contains("LoginFormField.CHAT -> chatDraft")
    }
    check("chat arms: filter stands sub-views, clears close/open/login") {
        activity.contains("STANDS\n     * across sub-views") &&
            count("chatLogFilterQuery = \"\"") >= 4 &&
            count("chatPage = 0") >= 3
    }
    check("chat arms: filter DONE applies, close clears keyboard") {
        block("DONE applies query (step 240)", 700)
            .contains("chatLogFilterApply(chatLogFilterDraft)") &&
            block("The keyboard goes with the panel", 900)
                .contains("keyboardField = null")
    }
    radarArmsChecks(seed)
}
