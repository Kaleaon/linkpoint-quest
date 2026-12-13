package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ProfileEntry
import app.linkpoint.quest.xr.ProfilePanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderProfilePanelPixels
import java.util.UUID

/**
 * ProbeHarness section 364 (M6 step 310) lives in its
 * own file, like sections 332-363: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun profileNameRowFitChecks() {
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
    // --- 364. M6, profile NAME / PARTNER lines fit
    // whole, step 310 (docs/M6-PROFILE-NAME-ROW-FIT.md).
    // Survey: steps 263-309 fitted titles, statuses,
    // the notice ATTACHED label, the list rows and the
    // detail lines through the profile URL; NAME /
    // PARTNER still clipped at 64 chars (776 px field
    // rows beside the picture box, 768 px span at line
    // type 2), while both names are grid-supplied and
    // uncapped, so their tails clipped. BORN is a short
    // grid date, passed over; ABOUT wraps whole. Group
    // powers / script-question pick passed over, Asset
    // Blacklist waits on Joe. No new state, no
    // wire/trunk/SEAM. NAME row y 52 pitch 28, line
    // type y 59, stepped down y 62; BORN y 91; PARTNER
    // row y 116, line type y 123, stepped down y 126.
    // VALUE 235,240,245, teal 45,212,191.
    val longName = "A".repeat(70)
    fun profileRender(
        displayName: String = "Pyn",
        partnerName: String = "",
        partnerId: UUID = UUID(0, 0),
        w: Int = 1024, h: Int = 512,
    ) = renderProfilePanelPixels(
        ProfilePanelState(
            displayName = displayName,
            partnerName = partnerName,
            entry = ProfileEntry(
                UUID(0, 1), "", "2020-01-01", partnerId,
                "example.com", UUID(0, 0),
            ),
        ),
        w, h,
    )
    check("profile draws a long NAME tail whole, BORN keeps line type") {
        val pixels = profileRender(displayName = longName)
        ("NAME: " + longName).length == 76 &&
            countPx(pixels, 1024, 450, 62, 54, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 59, 776, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 69, 776, 4, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 91, 600, 3, 235, 240, 245) > 0
    }
    check("a stepped-down NAME stays left-aligned inside the field row") {
        val pixels = profileRender(displayName = longName)
        countPx(pixels, 1024, 48, 62, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 600, 62, 224, 7, 235, 240, 245) == 0
    }
    check("the short NAME and BORN are unchanged at line type") {
        val pixels = profileRender()
        countPx(pixels, 1024, 48, 59, 600, 3, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 91, 600, 3, 235, 240, 245) > 0
    }
    check("profile draws a long PARTNER tail whole in teal") {
        val pixels = profileRender(
            partnerName = longName, partnerId = UUID(0, 2),
        )
        ("PARTNER: " + longName).length == 79 &&
            countPx(pixels, 1024, 470, 126, 52, 7, 45, 212, 191) > 0 &&
            countPx(pixels, 1024, 48, 123, 776, 3, 45, 212, 191) == 0 &&
            countPx(pixels, 1024, 48, 126, 54, 7, 235, 240, 245) > 0
    }
    check("the short PARTNER label and teal name are unchanged") {
        val pixels = profileRender(
            partnerName = "Jorge", partnerId = UUID(0, 2),
        )
        countPx(pixels, 1024, 48, 123, 108, 3, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 156, 123, 60, 3, 45, 212, 191) > 0
    }
    check("no partner still reads PARTNER dash at line type") {
        val pixels = profileRender()
        countPx(pixels, 1024, 48, 123, 200, 3, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 116, 776, 28, 45, 212, 191) == 0
    }
    check("a long NAME does not step the PARTNER row down with it") {
        val pixels = profileRender(
            displayName = longName,
            partnerName = "Jorge", partnerId = UUID(0, 2),
        )
        countPx(pixels, 1024, 48, 62, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 156, 123, 60, 3, 45, 212, 191) > 0
    }
    check("stepped-down NAME / PARTNER keep their colours") {
        val pixels = profileRender(
            displayName = longName,
            partnerName = longName, partnerId = UUID(0, 2),
        )
        countPx(pixels, 1024, 48, 62, 776, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 102, 126, 420, 7, 45, 212, 191) > 0
    }
    check("NAME clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray = profileRender(
            displayName = "A".repeat(n), w = 512, h = 256,
        )
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 29, 388, 7, 235, 240, 245) > 0
    }
    check("a 120-char profile field line fits whole at scale 1, 64 stays, 65 steps") {
        val text = "A".repeat(120)
        centredTextScale(text, 768, 512, 2) == 1 &&
            centredTitleMaxChars(768, 1) >= text.length &&
            centredTextScale("V".repeat(64), 768, 512, 2) == 2 &&
            centredTextScale("V".repeat(65), 768, 512, 2) == 1
    }
}
