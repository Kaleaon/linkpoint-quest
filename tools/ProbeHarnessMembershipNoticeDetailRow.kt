package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.GroupNoticeEntry
import app.linkpoint.quest.xr.GroupNoticesPanelMode
import app.linkpoint.quest.xr.GroupNoticesPanelState
import app.linkpoint.quest.xr.MembershipPanelMode
import app.linkpoint.quest.xr.MembershipPanelState
import app.linkpoint.quest.xr.MembershipRow
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderGroupNoticesPanelPixels
import app.linkpoint.quest.xr.renderMembershipPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 381 (M6 step 327) lives in its
 * own file, like sections 332-380: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun membershipNoticeDetailRowFitChecks() {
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
    // --- 381. M6, membership / group-notice detail
    // lines fit whole, step 327
    // (docs/M6-MEMBERSHIP-NOTICE-DETAIL-ROW-FIT.md).
    // Survey: the clipped-status series is done and
    // capture / audio statuses are short fixed strings
    // only; the membership detail's NAME line and the
    // group-notice header's SUBJECT / FROM /
    // ATTACHMENT lines still clipped at 77 chars,
    // losing a long grid-supplied name's tail above
    // details the wearer opened to read. Group powers
    // / script-question pick passed over, Asset
    // Blacklist waits on Joe. No new state, no
    // wire/trunk/SEAM. Detail x 48, first line y 55
    // type 2, stepped down y 58 glyphs 7 tall, pitch
    // 28. VALUE 235,240,245.
    fun renderMembership(
        name: String,
        w: Int = 1024, h: Int = 512,
    ) = renderMembershipPanelPixels(
        MembershipPanelState(
            mode = MembershipPanelMode.DETAIL,
            row = MembershipRow(UUID(0, 1), name),
        ), w, h,
    )
    fun renderNotice(
        subject: String = "Dance night",
        fromName: String = "Pyn",
        attachmentName: String? = null,
        w: Int = 1024, h: Int = 512,
    ) = renderGroupNoticesPanelPixels(
        GroupNoticesPanelState(
            mode = GroupNoticesPanelMode.NOTICE,
            notice = GroupNoticeEntry(
                UUID(0, 2), UUID(0, 3), 1767225600L,
                fromName, subject, body = "",
                hasAttachment = attachmentName != null,
                attachmentAssetType = 6,
                attachmentName = attachmentName,
            ),
        ), w, h,
    )
    check("membership detail draws a long NAME tail whole at the stepped-down scale") {
        val pixels = renderMembership("A".repeat(94))
        countPx(pixels, 1024, 600, 58, 45, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 100, 55, 400, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 100, 65, 400, 3, 235, 240, 245) == 0
    }
    check("a stepped-down membership NAME stays inside the detail area") {
        val pixels = renderMembership("A".repeat(94))
        countPx(pixels, 1024, 48, 58, 40, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 660, 58, 310, 7, 235, 240, 245) == 0
    }
    check("the short membership NAME is unchanged at line type") {
        val pixels = renderMembership("Builders")
        countPx(pixels, 1024, 48, 55, 120, 3, 235, 240, 245) > 0
    }
    check("a real long membership NAME line fits whole at scale 1") {
        val line = "NAME: " + "A".repeat(94)
        val pixels = renderMembership("A".repeat(94))
        line.length == 100 &&
            centredTextScale(line, 928, 512, 2) == 1 &&
            countPx(pixels, 1024, 600, 58, 45, 7, 235, 240, 245) > 0
    }
    check("group-notice detail draws a long SUBJECT tail whole at the stepped-down scale") {
        val pixels = renderNotice(subject = "A".repeat(91))
        countPx(pixels, 1024, 600, 58, 45, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 100, 55, 400, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 100, 65, 400, 3, 235, 240, 245) == 0
    }
    check("group-notice detail draws a long FROM tail whole at the stepped-down scale") {
        val pixels = renderNotice(fromName = "A".repeat(94))
        countPx(pixels, 1024, 600, 86, 45, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 100, 83, 400, 3, 235, 240, 245) == 0
    }
    check("group-notice detail draws a long ATTACHMENT tail whole at the stepped-down scale") {
        val pixels = renderNotice(attachmentName = "A".repeat(85))
        countPx(pixels, 1024, 620, 142, 60, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 100, 139, 400, 3, 235, 240, 245) == 0
    }
    check("the short group-notice header is unchanged at line type") {
        val pixels = renderNotice()
        countPx(pixels, 1024, 48, 55, 160, 3, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 100, 3, 235, 240, 245) > 0
    }
    check("membership / group-notice detail lines clip only at the scale-1 floor at the half panel") {
        fun halfMembership(n: Int): ByteArray = renderMembership(
            "A".repeat(n), w = 512, h = 256,
        )
        fun halfNotice(n: Int): ByteArray = renderNotice(
            subject = "A".repeat(n), w = 512, h = 256,
        )
        val clippedMembership = halfMembership(140)
        val clippedNotice = halfNotice(140)
        clippedMembership.size == 512 * 256 * 4 &&
            clippedMembership.contentEquals(halfMembership(120)) &&
            !clippedMembership.contentEquals(halfMembership(10)) &&
            clippedNotice.contentEquals(halfNotice(120)) &&
            !clippedNotice.contentEquals(halfNotice(10)) &&
            countPx(clippedMembership, 512, 24, 27, 400, 7, 235, 240, 245) > 0 &&
            countPx(clippedNotice, 512, 24, 27, 400, 7, 235, 240, 245) > 0
    }
    check("100-char detail lines fit whole at scale 1, boundaries stay then step") {
        val text = "A".repeat(100)
        centredTextScale(text, 928, 512, 2) == 1 &&
            centredTitleMaxChars(928, 1) >= text.length &&
            centredTextScale("V".repeat(77), 928, 512, 2) == 2 &&
            centredTextScale("V".repeat(78), 928, 512, 2) == 1 &&
            renderMembership("Builders").size == 1024 * 512 * 4 &&
            renderNotice().size == 1024 * 512 * 4
    }
}
