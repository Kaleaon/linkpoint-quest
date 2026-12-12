package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.FriendListPanelState
import app.linkpoint.quest.xr.FriendRow
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderFriendListPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 333 (M6 step 279) lives in its
 * own file, like section 332: ProbeHarness.kt's file
 * class hit the JVM class-size limit, so new sections
 * go in sibling files and verify.sh compiles them
 * beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun friendRowFitChecks() {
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
    // --- 333. M6, friend row fits whole, step 279
    // (docs/M6-FRIEND-ROW-FIT.md). Survey: steps
    // 263-278 fitted titles, statuses, the notice
    // ATTACHED label and the inventory rows; friend
    // rows still clipped at 77 chars (928 px list at
    // line type 2), while the row's own tail —
    // " (offline) - SEE ONLINE, SEE ON MAP, MODIFY
    // OBJECTS (REMOVE?)" — runs to 61, so any name
    // past 16 chars lost the rights words and the
    // pending-remove mark. Group powers /
    // script-question pick passed over, Asset
    // Blacklist waits on Joe. No new state, no
    // wire/trunk/SEAM. Row 0 x 48 y 48 pitch 28,
    // LABEL 203,213,225, VALUE 235,240,245.
    val friendId = UUID.fromString("11111111-1111-1111-1111-111111111111")
    fun friendRow(name: String, online: Boolean = false, rights: Int = 7) =
        FriendRow(friendId, name, online, rights)
    fun friendRender(
        rows: List<FriendRow>, pending: Boolean = false,
        w: Int = 1024, h: Int = 512,
    ) = renderFriendListPanelPixels(
        FriendListPanelState(
            rows = rows,
            removePendingId = if (pending) friendId else null,
        ),
        w, h,
    )
    val longRow = friendRow("V".repeat(30))
    check("friends draw a long row's pending-remove tail whole") {
        val pending = friendRender(listOf(longRow), pending = true)
        !pending.contentEquals(friendRender(listOf(longRow))) &&
            countPx(pending, 1024, 540, 58, 54, 7, 203, 213, 225) > 0 &&
            countPx(pending, 1024, 48, 55, 928, 3, 203, 213, 225) == 0 &&
            countPx(pending, 1024, 48, 65, 928, 4, 203, 213, 225) == 0
    }
    check("a stepped-down friend row stays left-aligned inside the list") {
        val pending = friendRender(listOf(longRow), pending = true)
        countPx(pending, 1024, 48, 58, 48, 7, 203, 213, 225) > 0 &&
            countPx(pending, 1024, 700, 58, 276, 7, 203, 213, 225) == 0
    }
    check("the short friend row is unchanged at line type") {
        val pixels = friendRender(listOf(friendRow("Box", online = true, rights = 0)))
        countPx(pixels, 1024, 48, 55, 928, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 928, 3, 235, 240, 245) > 0
    }
    check("a long online friend row fits whole, still bright") {
        val pixels = friendRender(listOf(friendRow("V".repeat(30), online = true)))
        countPx(pixels, 1024, 480, 58, 60, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 480, 58, 60, 7, 203, 213, 225) == 0
    }
    check("the rights words draw whole on a long friend row") {
        val all = friendRender(listOf(longRow))
        val none = friendRender(listOf(friendRow("V".repeat(30), rights = 0)))
        !all.contentEquals(none) &&
            countPx(all, 1024, 480, 58, 60, 7, 203, 213, 225) > 0
    }
    check("a short friend row under a long row keeps line type") {
        val pixels = friendRender(
            listOf(longRow, friendRow("Box", online = true, rights = 0)),
        )
        countPx(pixels, 1024, 48, 58, 928, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 83, 928, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 928, 3, 235, 240, 245) > 0
    }
    check("a long name with no rights still fits its NONE tail") {
        val pixels = friendRender(listOf(friendRow("V".repeat(80), rights = 0)))
        countPx(pixels, 1024, 600, 58, 30, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 55, 928, 3, 203, 213, 225) == 0
    }
    check("friend row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int) = friendRender(
            listOf(friendRow("V".repeat(n), rights = 0)), w = 512, h = 256,
        )
        val long = half(100)
        long.size == 512 * 256 * 4 && long.contentEquals(half(90)) &&
            !long.contentEquals(half(40)) &&
            countPx(long, 512, 24, 27, 464, 7, 203, 213, 225) > 0
    }
    check("a 91-char friend row fits whole at scale 1") {
        val text = "V".repeat(30) +
            " (offline) - SEE ONLINE, SEE ON MAP, MODIFY OBJECTS (REMOVE?)"
        text.length == 91 && centredTextScale(text, 928, 512, 2) == 1 &&
            centredTitleMaxChars(928, 1) >= text.length
    }
    check("a 77-char friend row stays at line type, 78 steps down") {
        val tail = " (offline) - SEE ONLINE, SEE ON MAP, MODIFY OBJECTS"
        val fits = "V".repeat(26) + tail
        val steps = "V".repeat(27) + tail
        fits.length == 77 && steps.length == 78 &&
            centredTextScale(fits, 928, 512, 2) == 2 &&
            centredTextScale(steps, 928, 512, 2) == 1
    }
}
