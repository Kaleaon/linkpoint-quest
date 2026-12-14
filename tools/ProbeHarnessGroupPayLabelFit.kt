package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.MembershipPanelMode
import app.linkpoint.quest.xr.MembershipPanelState
import app.linkpoint.quest.xr.MembershipRow
import app.linkpoint.quest.xr.PAY_AMOUNT_MAX_LENGTH
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderMembershipPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 394 (M6 step 340) lives in its
 * own file, like sections 332-393: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun groupPayLabelFitChecks() {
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
    fun detailPixels(armed: Boolean, draft: String): ByteArray =
        renderMembershipPanelPixels(
            MembershipPanelState(
                mode = MembershipPanelMode.DETAIL,
                row = MembershipRow(UUID(0, 11), "Furries of the Grid"),
                activateLabel = "ACTIVATE",
                noticesLabel = "NOTICES",
                leaveLabel = "LEAVE",
                payArmed = armed,
                payDraft = draft,
            ),
            1024, 512,
        )
    // --- 394. M6, group-pay label fits whole, step 340
    // (docs/M6-GROUP-PAY-LABEL-FIT.md).
    // Survey: the membership detail's PAY button drew
    // its armed label bare at value type in a quarter
    // button holding 11 chars, while the draft caps at
    // PAY_AMOUNT_MAX_LENGTH = 9 digits — a five-digit
    // draft's 12-char label already ran past both edges,
    // the 16-char maximum well past. It now steps down
    // via centredTextScale, standing whole at scale 2.
    // Dropped with proof: the profile PAY label (214 px
    // at composer type holds 17, past the 16 maximum),
    // the capped 99+ badge labels, and the fixed quarter
    // labels beside it. No wire/trunk/SEAM.
    // PAY button: x 528, y 320, w 208, h 52.
    // BUTTON_TEXT 13,17,23.
    check("group pay label fit: max draft steps down whole") {
        val label = "PAY L$ " + "9".repeat(PAY_AMOUNT_MAX_LENGTH)
        label.length == 16 &&
            centredTitleMaxChars(208, 3) == 11 &&
            centredTextScale(label, 208, 512, 3) == 2 &&
            label.length <= centredTitleMaxChars(208, 2)
    }
    check("group pay label fit: the 11/12 boundary") {
        // Four digits is the last label value type holds.
        centredTextScale("PAY L$ 9999", 208, 512, 3) == 3 &&
            centredTextScale("PAY L$ 99999", 208, 512, 3) == 2 &&
            centredTitleMaxChars(208, 2) == 17
    }
    check("group pay label fit: a short draft is unchanged") {
        // "PAY L$ 50" at value type, glyphs y 335..355.
        val pixels = detailPixels(true, "50")
        centredTextScale("PAY L$ 50", 208, 512, 3) == 3 &&
            countPx(pixels, 1024, 560, 335, 140, 6, 13, 17, 23) > 0
    }
    check("group pay label fit: PAY alone is unchanged") {
        val pixels = detailPixels(false, "")
        centredTextScale("PAY", 208, 512, 3) == 3 &&
            countPx(pixels, 1024, 590, 335, 90, 6, 13, 17, 23) > 0
    }
    check("group pay label fit: max tail stands whole") {
        // Fitted scale 2 glyphs y 339..352, tail reaching
        // x ~727 inside the button; nothing at value
        // type's top rows inside the button.
        val pixels = detailPixels(true, "999999999")
        countPx(pixels, 1024, 690, 339, 44, 14, 13, 17, 23) > 0 &&
            countPx(pixels, 1024, 530, 335, 204, 4, 13, 17, 23) == 0
    }
    check("group pay label fit: max head stands whole") {
        val pixels = detailPixels(true, "999999999")
        countPx(pixels, 1024, 530, 339, 44, 14, 13, 17, 23) > 0 &&
            countPx(pixels, 1024, 528, 339, 8, 14, 13, 17, 23) == 0
    }
    check("group pay label fit: two max drafts stay distinct") {
        val a = detailPixels(true, "999999999")
        val b = detailPixels(true, "111111111")
        countPx(a, 1024, 690, 339, 44, 14, 13, 17, 23) > 0 &&
            countPx(b, 1024, 690, 339, 44, 14, 13, 17, 23) > 0 &&
            !a.contentEquals(b)
    }
    check("group pay label fit: draft cap bounds the label") {
        PAY_AMOUNT_MAX_LENGTH == 9 &&
            ("PAY L$ " + "9".repeat(PAY_AMOUNT_MAX_LENGTH)).length == 16 &&
            16 <= centredTitleMaxChars(208, 2)
    }
    check("group pay label fit: profile pay label bounded") {
        // Dropped: the profile PAY button is 214 px at
        // composer type (scale 2), holding 18 — the
        // 16-char maximum already stands whole there.
        val label = "PAY L$ " + "9".repeat(PAY_AMOUNT_MAX_LENGTH)
        centredTitleMaxChars(214, 2) == 18 &&
            centredTextScale(label, 214, 512, 2) == 2 &&
            label.length <= centredTitleMaxChars(214, 2)
    }
    check("group pay label fit: badges and quarters bounded") {
        // Dropped: 99+-capped badges fit their buttons
        // (FRIENDS 176 px at line type; INVITES / MUTED
        // 240 px at value type), and the fixed quarter
        // labels beside PAY fit the 11-char quarter.
        "FRIENDS (99+)".length <= centredTitleMaxChars(176, 2) &&
            "INVITES (99+)".length <= centredTitleMaxChars(240, 3) &&
            "MUTED (99+)".length <= centredTitleMaxChars(240, 3) &&
            "ACTIVATE".length <= centredTitleMaxChars(208, 3) &&
            "NOTICES".length <= centredTitleMaxChars(208, 3) &&
            "LEAVING".length <= centredTitleMaxChars(208, 3)
    }
}
