package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.LoginPrefill
import app.linkpoint.quest.xr.SavedAccountsForget
import app.linkpoint.quest.xr.SavedAccountsPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderSavedAccountsPanelPixels

/**
 * ProbeHarness section 358 (M6 step 304) lives in its
 * own file, like sections 332-357: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun savedAccountsRowFitChecks() {
    fun countPx(
        pixels: ByteArray, width: Int, x0: Int, y0: Int,
        w: Int, h: Int, r: Int, g: Int, b: Int,
    ): Int {
        var n = 0
        for (y in y0 until y0 + h) {
            for (x in x0 until x0 + w) {
                val o = (y * width + x) * 4
                if ((pixels[o].toInt() and 0xFF) == r &&
                    (pixels[o + 1].toInt() and 0xFF) == g &&
                    (pixels[o + 2].toInt() and 0xFF) == b
                ) {
                    n++
                }
            }
        }
        return n
    }
    // --- 358. M6, saved-accounts rows fit whole,
    // step 304 (docs/M6-SAVED-ACCOUNTS-ROW-FIT.md).
    // Survey: steps 263-303 fitted titles, statuses,
    // the notice ATTACHED label and the inventory /
    // friend-list / transactions / group-notices /
    // objects / group-members / area-search /
    // task-contents / offer / friend-request / IM /
    // group / teleport-lure / group-invite /
    // event-search / group-search / place-search /
    // people-search / landmark / mute-list /
    // teleport-history / move-folder / give-recipient /
    // group-title / friend-rights / teleport-request
    // rows; the saved-accounts list rows still clipped
    // at 77 chars (927 px list at line type 2), while
    // the avatar name as typed at login (uncapped)
    // plus " @ <grid>" — and " (FORGET?)" while
    // pending — runs well past that, so the grid tail
    // (and the forget mark) clipped. Group powers /
    // script-question pick passed over, Asset
    // Blacklist waits on Joe. No new state, no
    // wire/trunk/SEAM.
    // Row 0 x 48 y 48 pitch 28, VALUE 235,240,245,
    // LABEL 203,213,225.
    fun accountState(
        vararg accounts: LoginPrefill,
        forget: SavedAccountsForget = SavedAccountsForget.EMPTY,
    ) = SavedAccountsPanelState(
        accounts = accounts.toList(),
        forget = forget,
    )
    fun account(name: String, grid: String = "agni") =
        LoginPrefill(grid, name)
    fun accountRender(
        state: SavedAccountsPanelState, w: Int = 1024, h: Int = 512,
    ) = renderSavedAccountsPanelPixels(state, w, h)
    val longName = "A".repeat(84)
    check("saved accounts draws a long row's grid tail whole") {
        val pixels = accountRender(accountState(account(longName)))
        longName.length == 84 &&
            countPx(pixels, 1024, 540, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 927, 4, 235, 240, 245) == 0
    }
    check("a stepped-down saved-accounts row stays left-aligned inside the list") {
        val pixels = accountRender(accountState(account(longName)))
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 235, 240, 245) == 0
    }
    check("the short saved-accounts row is unchanged at line type") {
        val pixels = accountRender(accountState(account("Pyn Resident")))
        countPx(pixels, 1024, 48, 55, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0
    }
    check("the saved-accounts tail draws whole, not as a shorter twin") {
        val first = accountRender(accountState(account(longName)))
        val second = accountRender(accountState(account("A".repeat(64))))
        !first.contentEquals(second) &&
            countPx(first, 1024, 540, 58, 48, 7, 235, 240, 245) > 0
    }
    check("a short row under a long saved-accounts row keeps line type") {
        val pixels = accountRender(
            accountState(account(longName), account("Pyn Resident")),
        )
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 3, 235, 240, 245) > 0
    }
    check("a pending long saved-accounts row keeps its forget mark whole") {
        val pending = account(longName)
        val pixels = accountRender(
            accountState(
                pending,
                forget = SavedAccountsForget(armed = true, pending = pending),
            ),
        )
        val plain = accountRender(accountState(pending))
        !pixels.contentEquals(plain) &&
            countPx(pixels, 1024, 600, 58, 60, 7, 235, 240, 245) > 0
    }
    check("a stepped-down saved-accounts row keeps its bright colour") {
        val pixels = accountRender(accountState(account(longName)))
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 48, 927, 28, 203, 213, 225) == 0
    }
    check("saved-accounts row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray =
            accountRender(accountState(account("A".repeat(n))), w = 512, h = 256)
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 463, 7, 235, 240, 245) > 0
    }
    check("a 139-char saved-accounts row fits whole at scale 1") {
        val text = "A".repeat(139)
        centredTextScale(text, 927, 512, 2) == 1 &&
            centredTitleMaxChars(927, 1) >= text.length
    }
    check("a 77-char saved-accounts row stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 927, 512, 2) == 2 &&
            centredTextScale(steps, 927, 512, 2) == 1
    }
}
