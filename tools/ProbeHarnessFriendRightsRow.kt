package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.FRIEND_RIGHT_SEE_ONLINE
import app.linkpoint.quest.xr.FriendRightsDraft
import app.linkpoint.quest.xr.FriendRightsPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderFriendRightsPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 356 (M6 step 302) lives in its
 * own file, like sections 332-355: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun friendRightsRowFitChecks() {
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
    // --- 356. M6, friend-rights rows fit whole,
    // step 302 (docs/M6-FRIEND-RIGHTS-ROW-FIT.md).
    // Survey: steps 263-301 fitted titles, statuses,
    // the notice ATTACHED label and the inventory /
    // friend-list / transactions / group-notices /
    // objects / group-members / area-search /
    // task-contents / offer / friend-request / IM /
    // group / lure / group-invite / event-search /
    // group-search / place-search / people-search /
    // landmark / mute-list / teleport-history /
    // move-folder / give-recipient / group-title
    // rows; the friend-rights editor's NAME row still
    // clipped at 77 chars (927 px list at line type
    // 2), while "NAME: " plus a long display name
    // runs well past that, so the name's tail
    // clipped. The name is grid-supplied uncapped.
    // The toggle / read-only rows are fixed short
    // text. Group powers / script-question pick
    // passed over, Asset Blacklist waits on Joe. No
    // new state, no wire/trunk/SEAM.
    // Row 0 x 48 y 48 pitch 28, VALUE 235,240,245,
    // LABEL 203,213,225.
    val friendId = UUID.fromString("11111111-2222-3333-4444-555555555555")
    fun rightsState(name: String, draft: Int = 0, storedHas: Int = 0) =
        FriendRightsPanelState(
            name = name,
            draft = FriendRightsDraft(friendId, draft, draft, storedHas),
        )
    fun rightsRender(
        state: FriendRightsPanelState, w: Int = 1024, h: Int = 512,
    ) = renderFriendRightsPanelPixels(state, w, h)
    val longName = "A".repeat(84)
    check("friend rights draws a long NAME row's tail whole") {
        val pixels = rightsRender(rightsState(longName))
        ("NAME: " + longName).length == 90 &&
            countPx(pixels, 1024, 540, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 65, 927, 4, 235, 240, 245) == 0
    }
    check("a stepped-down friend-rights row stays left-aligned inside the list") {
        val pixels = rightsRender(rightsState(longName))
        countPx(pixels, 1024, 48, 58, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 58, 275, 7, 235, 240, 245) == 0
    }
    check("the short friend-rights NAME row is unchanged at line type") {
        val pixels = rightsRender(rightsState("Officer"))
        countPx(pixels, 1024, 48, 55, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 55, 927, 3, 235, 240, 245) > 0
    }
    check("the friend-rights NAME tail draws whole, not as a shorter twin") {
        val first = rightsRender(rightsState(longName))
        val second = rightsRender(rightsState("A".repeat(64)))
        !first.contentEquals(second) &&
            countPx(first, 1024, 540, 58, 48, 7, 235, 240, 245) > 0
    }
    check("a toggle row under a long NAME row keeps line type") {
        val pixels = rightsRender(
            rightsState(longName, draft = FRIEND_RIGHT_SEE_ONLINE),
        )
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 14, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 927, 3, 235, 240, 245) > 0
    }
    check("the THEY GRANT US row is unchanged at line type") {
        val pixels = rightsRender(rightsState(longName, storedHas = 7))
        countPx(pixels, 1024, 48, 167, 927, 14, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 167, 927, 3, 203, 213, 225) > 0
    }
    check("a stepped-down NAME row keeps its bright colour") {
        val pixels = rightsRender(rightsState(longName))
        countPx(pixels, 1024, 48, 58, 927, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 48, 927, 28, 203, 213, 225) == 0
    }
    check("friend-rights row clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray =
            rightsRender(rightsState("A".repeat(n)), w = 512, h = 256)
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 27, 463, 7, 235, 240, 245) > 0
    }
    check("a 139-char friend-rights row fits whole at scale 1") {
        val text = "A".repeat(139)
        centredTextScale(text, 927, 512, 2) == 1 &&
            centredTitleMaxChars(927, 1) >= text.length
    }
    check("a 77-char friend-rights row stays at line type, 78 steps down") {
        val fits = "V".repeat(77)
        val steps = "V".repeat(78)
        centredTextScale(fits, 927, 512, 2) == 2 &&
            centredTextScale(steps, 927, 512, 2) == 1
    }
}
