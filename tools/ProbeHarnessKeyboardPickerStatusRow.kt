package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.AttachmentPickerPanelState
import app.linkpoint.quest.xr.LoginFormField
import app.linkpoint.quest.xr.VrKeyboardState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderAttachmentPickerPixels
import app.linkpoint.quest.xr.renderKeyboardPixels

/**
 * ProbeHarness section 371 (M6 step 317) lives in its
 * own file, like sections 332-370: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun keyboardPickerStatusRowFitChecks() {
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
    // --- 371. M6, keyboard / attachment-picker
    // status lines fit whole, step 317
    // (docs/M6-KEYBOARD-PICKER-STATUS-ROW-FIT.md).
    // Survey: step 316 fitted the group-invite /
    // group-members status lines and named the other
    // panels' status lines next; the keyboard and
    // attachment-point picker still clipped at 85
    // chars (full 1024 px width at status type 2),
    // while both embed uncapped text (the keyboard
    // status is the form/login status — the grid's
    // login result, FILLED IN naming the account;
    // the picker status is the inventory status —
    // FILTER quotes the query, WEARING / MOVED name
    // the item and folder), so their tails clipped.
    // Group powers / script-question pick passed
    // over, Asset Blacklist waits on Joe.
    // No new state, no wire/trunk/SEAM. Status row
    // y 478, type 2 glyphs 14 tall, stepped down
    // y 481 glyphs 7 tall.
    // STATUS 203,213,225, error 248,113,113.
    val longStatus = "A".repeat(120)
    fun keyboardRender(
        status: String = "",
        statusError: Boolean = false,
        w: Int = 1024, h: Int = 512,
    ) = renderKeyboardPixels(
        VrKeyboardState(
            field = LoginFormField.USERNAME,
            status = status,
            statusError = statusError,
        ),
        w, h,
    )
    fun pickerRender(
        status: String = "",
        statusError: Boolean = false,
        w: Int = 1024, h: Int = 512,
    ) = renderAttachmentPickerPixels(
        AttachmentPickerPanelState(
            status = status,
            statusError = statusError,
        ),
        w, h,
    )
    check("keyboard draws a long status tail whole at the stepped-down scale") {
        val pixels = keyboardRender(status = longStatus)
        countPx(pixels, 1024, 820, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 100, 478, 824, 3, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 100, 488, 824, 4, 203, 213, 225) == 0
    }
    check("a stepped-down keyboard status stays centred inside the panel") {
        val pixels = keyboardRender(status = longStatus)
        countPx(pixels, 1024, 152, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 0, 481, 140, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 884, 481, 140, 7, 203, 213, 225) == 0
    }
    check("the short keyboard status is unchanged at status type") {
        val pixels = keyboardRender(status = "NOT CONNECTED")
        countPx(pixels, 1024, 400, 478, 224, 3, 203, 213, 225) > 0
    }
    check("a long keyboard error status fits whole in the error colour") {
        val pixels = keyboardRender(status = longStatus, statusError = true)
        countPx(pixels, 1024, 820, 481, 50, 7, 248, 113, 113) > 0 &&
            countPx(pixels, 1024, 100, 481, 824, 7, 203, 213, 225) == 0
    }
    check("attachment picker draws a long status tail whole at the stepped-down scale") {
        val pixels = pickerRender(status = longStatus)
        countPx(pixels, 1024, 820, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 100, 478, 824, 3, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 100, 488, 824, 4, 203, 213, 225) == 0
    }
    check("a stepped-down attachment-picker status stays centred inside the panel") {
        val pixels = pickerRender(status = longStatus)
        countPx(pixels, 1024, 152, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 0, 481, 140, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 884, 481, 140, 7, 203, 213, 225) == 0
    }
    check("the short attachment-picker status is unchanged at status type") {
        val pixels = pickerRender(status = "NOT CONNECTED")
        countPx(pixels, 1024, 400, 478, 224, 3, 203, 213, 225) > 0
    }
    check("a long attachment-picker error status fits whole in the error colour") {
        val pixels = pickerRender(status = longStatus, statusError = true)
        countPx(pixels, 1024, 820, 481, 50, 7, 248, 113, 113) > 0 &&
            countPx(pixels, 1024, 100, 481, 824, 7, 203, 213, 225) == 0
    }
    check("keyboard / attachment-picker status clips only at the scale-1 floor at the half panel") {
        fun halfKeyboard(n: Int): ByteArray = keyboardRender(
            status = "A".repeat(n), w = 512, h = 256,
        )
        fun halfPicker(n: Int): ByteArray = pickerRender(
            status = "A".repeat(n), w = 512, h = 256,
        )
        val clippedKeyboard = halfKeyboard(100)
        val clippedPicker = halfPicker(100)
        clippedKeyboard.size == 512 * 256 * 4 &&
            clippedKeyboard.contentEquals(halfKeyboard(90)) &&
            !clippedKeyboard.contentEquals(halfKeyboard(10)) &&
            clippedPicker.contentEquals(halfPicker(90)) &&
            !clippedPicker.contentEquals(halfPicker(10)) &&
            countPx(clippedKeyboard, 512, 10, 239, 492, 7, 203, 213, 225) > 0 &&
            countPx(clippedPicker, 512, 10, 239, 492, 7, 203, 213, 225) > 0
    }
    check("a 160-char keyboard / attachment-picker status fits whole at scale 1, 85 stays, 86 steps") {
        val text = "A".repeat(160)
        centredTextScale(text, 1024, 512, 2) == 1 &&
            centredTitleMaxChars(1024, 1) >= text.length &&
            centredTextScale("V".repeat(85), 1024, 512, 2) == 2 &&
            centredTextScale("V".repeat(86), 1024, 512, 2) == 1 &&
            keyboardRender(status = "").size == 1024 * 512 * 4 &&
            pickerRender(status = "").size == 1024 * 512 * 4
    }
}
