package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ProfileEntry
import app.linkpoint.quest.xr.ProfilePanelState
import app.linkpoint.quest.xr.ScriptDialogEntry
import app.linkpoint.quest.xr.ScriptDialogPanelState
import app.linkpoint.quest.xr.ScriptQuestionEntry
import app.linkpoint.quest.xr.ScriptQuestionPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderProfilePanelPixels
import app.linkpoint.quest.xr.renderScriptDialogPanelPixels
import app.linkpoint.quest.xr.renderScriptQuestionPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 363 (M6 step 309) lives in its
 * own file, like sections 332-362: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun scriptProfileDetailRowFitChecks() {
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
    // --- 363. M6, script-dialog and script-question
    // FROM lines and the profile URL line fit whole,
    // step 309 (docs/M6-SCRIPT-PROFILE-DETAIL-ROW-FIT.md).
    // Survey: steps 263-308 fitted titles, statuses,
    // the notice ATTACHED label, the list rows and the
    // role / invite / teleport detail lines; these
    // three lines still clipped at 77 chars (927 px
    // areas at line type 2), while the object / owner
    // names and the URL are grid-supplied and uncapped,
    // so their tails clipped on the views themselves.
    // The dialog message and REQUESTS paragraph wrap
    // whole; profile NAME / PARTNER clip the same way
    // (narrower beside the picture) and are next. Group
    // powers / script-question pick passed over, Asset
    // Blacklist waits on Joe. No new state, no
    // wire/trunk/SEAM. FROM glyph top y 48, stepped
    // down centred in the glyph box at y 51; message /
    // REQUESTS y 76..83; URL row y 291 pitch 28, line
    // type y 298, stepped down y 301. VALUE
    // 235,240,245, LABEL 203,213,225.
    val longName = "A".repeat(84)
    fun dialogRender(
        objectName: String, w: Int = 1024, h: Int = 512,
    ) = renderScriptDialogPanelPixels(
        ScriptDialogPanelState(
            entry = ScriptDialogEntry(
                UUID(0, 1), objectName, "", "hi there", 0,
                listOf("OK"), 1L,
            ),
        ),
        w, h,
    )
    fun questionRender(objectName: String) =
        renderScriptQuestionPanelPixels(
            ScriptQuestionPanelState(
                entry = ScriptQuestionEntry(
                    UUID(0, 1), UUID(0, 2), objectName, "", 2, 1L,
                ),
            ),
            1024, 512,
        )
    fun profileRender(url: String) = renderProfilePanelPixels(
        ProfilePanelState(
            displayName = "Pyn",
            entry = ProfileEntry(
                UUID(0, 1), "", "2020-01-01", UUID(0, 0), url,
                UUID(0, 0),
            ),
        ),
        1024, 512,
    )
    check("script dialog draws a long FROM tail whole") {
        val pixels = dialogRender(longName)
        longName.length == 84 &&
            countPx(pixels, 1024, 540, 51, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 48, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 58, 927, 4, 235, 240, 245) == 0
    }
    check("a stepped-down script-dialog FROM stays left-aligned inside the area") {
        val pixels = dialogRender(longName)
        countPx(pixels, 1024, 48, 51, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 700, 51, 275, 7, 235, 240, 245) == 0
    }
    check("the short script-dialog FROM and message are unchanged at line type") {
        val pixels = dialogRender("Pyn")
        countPx(pixels, 1024, 48, 48, 927, 3, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 83, 600, 3, 235, 240, 245) > 0
    }
    check("script question draws a long FROM tail whole, REQUESTS keeps line type") {
        val pixels = questionRender(longName)
        countPx(pixels, 1024, 540, 51, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 48, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 76, 600, 3, 203, 213, 225) > 0
    }
    check("the short script-question FROM and REQUESTS label are unchanged") {
        val pixels = questionRender("Pyn")
        countPx(pixels, 1024, 48, 48, 927, 3, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 76, 600, 3, 203, 213, 225) > 0
    }
    check("profile draws a long URL tail whole, NAME keeps line type") {
        val pixels = profileRender(longName)
        countPx(pixels, 1024, 534, 301, 48, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 298, 927, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 308, 927, 4, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 59, 600, 3, 235, 240, 245) > 0
    }
    check("the short profile URL is unchanged at line type") {
        val pixels = profileRender("example.com")
        countPx(pixels, 1024, 48, 299, 927, 3, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 59, 600, 3, 235, 240, 245) > 0
    }
    check("a stepped-down script / profile line keeps its bright colour") {
        val dialog = dialogRender(longName)
        val profile = profileRender(longName)
        countPx(dialog, 1024, 48, 51, 927, 7, 235, 240, 245) > 0 &&
            countPx(dialog, 1024, 48, 48, 927, 28, 203, 213, 225) == 0 &&
            countPx(profile, 1024, 48, 301, 927, 7, 235, 240, 245) > 0 &&
            countPx(profile, 1024, 48, 291, 927, 28, 203, 213, 225) == 0
    }
    check("script-dialog FROM clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray =
            dialogRender("A".repeat(n), w = 512, h = 256)
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 && clipped.contentEquals(half(90)) &&
            !clipped.contentEquals(half(10)) &&
            countPx(clipped, 512, 24, 24, 463, 7, 235, 240, 245) > 0
    }
    check("a 139-char script / profile line fits whole at scale 1, 77 stays, 78 steps") {
        val text = "A".repeat(139)
        centredTextScale(text, 927, 512, 2) == 1 &&
            centredTitleMaxChars(927, 1) >= text.length &&
            centredTextScale("V".repeat(77), 927, 512, 2) == 2 &&
            centredTextScale("V".repeat(78), 927, 512, 2) == 1
    }
}
