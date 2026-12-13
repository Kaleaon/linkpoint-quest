package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.TeleportHistoryPanelState
import app.linkpoint.quest.xr.SavedAccountsPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.savedAccountsFilterStatus
import app.linkpoint.quest.xr.teleportHistoryFilterStatus
import app.linkpoint.quest.xr.renderTeleportHistoryPanelPixels
import app.linkpoint.quest.xr.renderSavedAccountsPanelPixels

/**
 * ProbeHarness section 380 (M6 step 326) lives in its
 * own file, like sections 332-379: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun savedAccountsTeleportHistoryStatusRowFitChecks() {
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
    // --- 380. M6, saved-accounts / teleport-history
    // status lines fit whole, step 326
    // (docs/M6-SAVED-ACCOUNTS-TELEPORT-HISTORY-STATUS-ROW-FIT.md).
    // Survey: step 325 fitted the group-search /
    // group-notice-send statuses and named
    // saved-accounts / teleport-history next; both
    // still clipped at 85 chars, losing a long
    // filter query's (63 chars) counts tail. The
    // remaining clipped statuses (sit / pay /
    // people-search / texture-preview /
    // friend-rights) are short fixed strings only.
    // Group powers / script-question
    // pick passed over, Asset Blacklist waits on Joe.
    // No new state, no wire/trunk/SEAM. Status row
    // y 478 type 2, stepped down y 481 glyphs 7
    // tall, centre x 512. STATUS 203,213,225.
    fun renderSavedAccounts(
        status: String = "",
        w: Int = 1024, h: Int = 512,
    ) = renderSavedAccountsPanelPixels(
        SavedAccountsPanelState(status = status), w, h,
    )
    fun renderTeleportHistory(
        status: String = "",
        w: Int = 1024, h: Int = 512,
    ) = renderTeleportHistoryPanelPixels(
        TeleportHistoryPanelState(status = status), w, h,
    )
    check("saved-accounts draws a long status tail whole at the stepped-down scale") {
        val pixels = renderSavedAccounts(status = "A".repeat(100))
        countPx(pixels, 1024, 760, 481, 45, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 300, 478, 400, 2, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 300, 489, 400, 3, 203, 213, 225) == 0
    }
    check("a stepped-down saved-accounts status stays centred inside the panel") {
        val pixels = renderSavedAccounts(status = "A".repeat(100))
        countPx(pixels, 1024, 220, 481, 40, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 10, 481, 180, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 830, 481, 180, 7, 203, 213, 225) == 0
    }
    check("the short saved-accounts status is unchanged at status type") {
        val pixels = renderSavedAccounts(status = "NOT CONNECTED")
        countPx(pixels, 1024, 470, 478, 80, 3, 203, 213, 225) > 0
    }
    check("a real long-query saved-accounts filter status fits whole") {
        val status = savedAccountsFilterStatus("A".repeat(63), 1234, 5678)
        val pixels = renderSavedAccounts(status = status)
        status.length > 85 &&
            centredTextScale(status.uppercase(), 1024, 512, 2) == 1 &&
            countPx(pixels, 1024, 720, 481, 45, 7, 203, 213, 225) > 0
    }
    check("teleport-history draws a long status tail whole at the stepped-down scale") {
        val pixels = renderTeleportHistory(status = "A".repeat(100))
        countPx(pixels, 1024, 760, 481, 45, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 300, 478, 400, 2, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 300, 489, 400, 3, 203, 213, 225) == 0
    }
    check("a stepped-down teleport-history status stays centred inside the panel") {
        val pixels = renderTeleportHistory(status = "A".repeat(100))
        countPx(pixels, 1024, 220, 481, 40, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 10, 481, 180, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 830, 481, 180, 7, 203, 213, 225) == 0
    }
    check("the short teleport-history status is unchanged at status type") {
        val pixels = renderTeleportHistory(status = "NOT CONNECTED")
        countPx(pixels, 1024, 470, 478, 80, 3, 203, 213, 225) > 0
    }
    check("a real long-query teleport-history filter status fits whole") {
        val status = teleportHistoryFilterStatus("A".repeat(63), 1234, 5678)
        val pixels = renderTeleportHistory(status = status)
        status.length > 85 &&
            centredTextScale(status.uppercase(), 1024, 512, 2) == 1 &&
            countPx(pixels, 1024, 720, 481, 45, 7, 203, 213, 225) > 0
    }
    check("saved-accounts / teleport-history statuses clip only at the scale-1 floor at the half panel") {
        fun halfSavedAccounts(n: Int): ByteArray = renderSavedAccounts(
            status = "A".repeat(n), w = 512, h = 256,
        )
        fun halfTeleportHistory(n: Int): ByteArray = renderTeleportHistory(
            status = "A".repeat(n), w = 512, h = 256,
        )
        val clippedSavedAccounts = halfSavedAccounts(120)
        val clippedTeleportHistory = halfTeleportHistory(120)
        clippedSavedAccounts.size == 512 * 256 * 4 &&
            clippedSavedAccounts.contentEquals(halfSavedAccounts(100)) &&
            !clippedSavedAccounts.contentEquals(halfSavedAccounts(10)) &&
            clippedTeleportHistory.contentEquals(halfTeleportHistory(100)) &&
            !clippedTeleportHistory.contentEquals(halfTeleportHistory(10)) &&
            countPx(clippedSavedAccounts, 512, 60, 240, 390, 7, 203, 213, 225) > 0 &&
            countPx(clippedTeleportHistory, 512, 60, 240, 390, 7, 203, 213, 225) > 0
    }
    check("100-char saved-accounts / teleport-history statuses fit whole at scale 1, boundaries stay then step") {
        val text = "A".repeat(100)
        centredTextScale(text, 1024, 512, 2) == 1 &&
            centredTitleMaxChars(1024, 1) >= text.length &&
            centredTextScale("V".repeat(85), 1024, 512, 2) == 2 &&
            centredTextScale("V".repeat(86), 1024, 512, 2) == 1 &&
            renderSavedAccounts().size == 1024 * 512 * 4 &&
            renderTeleportHistory().size == 1024 * 512 * 4
    }
}
