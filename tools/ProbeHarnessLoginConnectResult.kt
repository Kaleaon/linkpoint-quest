package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.loginConnectResultStands
import java.io.File

/**
 * ProbeHarness section 904 (M6 step 850)
 * lives in its own file, like sections
 * 332-903. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 849's candidate — other
 * silent per-login launches in the connect
 * coroutine with the same cross-login
 * landing shape. The caps/environment job
 * and the display-name resolve inside
 * RegionConnect are state-guarded and die
 * with their own connect instance on a
 * re-login (a fresh login builds a fresh
 * RegionConnect and logs the old one out),
 * but the connect coroutine's own landing
 * in the activity was not guarded at all:
 * rc.connect() waits out the handshake on
 * the region scope, then its Connected /
 * Failed branch wrote loginStatusView (and
 * formStatusError on failure) naming no
 * login. A re-login mid-handshake replaces
 * regionConnect, bumps the login
 * generation, and launches old.logout() —
 * which disconnects the old connect and
 * makes it return Failed — so the old
 * login's failure landing overwrote the
 * new login's status and stood the error
 * flag over it. Step 850 judges
 * loginConnectResultStands inside both
 * runOnUiThread landings (the UI thread is
 * where a fresh login bumps the
 * generation, so judgement and replacement
 * cannot interleave). The root/outfit
 * fetches after a Connected landing keep
 * step 849's own guard. Shell-owned, no
 * SEAM. Docs: docs/M6-LOGIN-CONNECT-RESULT.md.
 */
internal fun loginConnectResultChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()

    // --- 904. M6, login connect result, step 850
    // (docs/M6-LOGIN-CONNECT-RESULT.md).
    check("connect result: same login, current connect stands") {
        loginConnectResultStands(3, 3, true)
    }
    check("connect result: later login drops") {
        !loginConnectResultStands(3, 4, true)
    }
    check("connect result: replaced connect drops") {
        !loginConnectResultStands(3, 3, false)
    }
    check("connect result: later login and replaced drops") {
        !loginConnectResultStands(3, 4, false)
    }
    check("connect result: generation zero stands only current") {
        loginConnectResultStands(0, 0, true) &&
            !loginConnectResultStands(0, 1, true)
    }
    check("connect result: both branches judged") {
        activity.split("loginConnectResultStands(")
            .size - 1 >= 2
    }
    check("connect result: judged against captured generation") {
        activity.contains(
            "loginConnectResultStands(\n" +
                "                                                    loginGeneration,\n" +
                "                                                    loginInventoryGeneration,\n" +
                "                                                    regionConnect === rc,",
        )
    }
    check("connect result: error flag inside the guard") {
        val guard = activity.indexOf(
            "loginConnectResultStands(",
            activity.indexOf("is RegionConnectResult.Failed ->"),
        )
        val flag = activity.indexOf(
            "formStatusError = true", guard,
        )
        guard >= 0 && flag > guard
    }
    check("connect result: connected status inside the guard") {
        val guard = activity.indexOf(
            "loginConnectResultStands(",
            activity.indexOf("is RegionConnectResult.Connected ->"),
        )
        val status = activity.indexOf(
            "connected to ", guard,
        )
        guard >= 0 && status > guard
    }
    check("connect result: silent fetches keep step 849 guard") {
        activity.contains(
            "loadInventoryRoot(rc, loginGeneration)",
        ) && activity.contains(
            "loadOutfit(rc, loginGeneration)",
        )
    }
}
