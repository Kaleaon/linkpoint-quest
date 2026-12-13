package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ObjectInspectPanelState
import app.linkpoint.quest.xr.ObjectsPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.objectDescriptionFilterStatus
import app.linkpoint.quest.xr.objectsFilterStatus
import app.linkpoint.quest.xr.renderObjectInspectPanelPixels
import app.linkpoint.quest.xr.renderObjectsPanelPixels

/**
 * ProbeHarness section 376 (M6 step 322) lives in its
 * own file, like sections 332-375: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun inspectObjectsStatusRowFitChecks() {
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
    // --- 376. M6, inspector / objects status lines
    // fit whole, step 322
    // (docs/M6-INSPECT-OBJECTS-STATUS-ROW-FIT.md).
    // Survey: step 321 fitted the transactions lines
    // and named inspect / pay / give / objects /
    // notecard / script / task-contents statuses
    // next. The pay status was checked and passed
    // over: its longest line, the apply line, holds
    // a 63-char name and a ten-digit amount inside
    // 85 chars. The inspector and objects statuses
    // still clipped at 85 chars, losing a long
    // filter query's counts tail. Group powers /
    // script-question pick passed over, Asset
    // Blacklist waits on Joe.
    // No new state, no wire/trunk/SEAM. Status row
    // y 478 type 2, stepped down y 481 glyphs 7
    // tall, centre x 512. STATUS 203,213,225.
    fun renderInspect(
        status: String = "",
        w: Int = 1024, h: Int = 512,
    ) = renderObjectInspectPanelPixels(
        ObjectInspectPanelState(status = status), w, h,
    )
    fun renderObjects(
        status: String = "",
        w: Int = 1024, h: Int = 512,
    ) = renderObjectsPanelPixels(
        ObjectsPanelState(status = status), w, h,
    )
    check("inspector draws a long status tail whole at the stepped-down scale") {
        val pixels = renderInspect(status = "A".repeat(100))
        countPx(pixels, 1024, 760, 481, 45, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 300, 478, 400, 2, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 300, 489, 400, 3, 203, 213, 225) == 0
    }
    check("a stepped-down inspector status stays centred inside the panel") {
        val pixels = renderInspect(status = "A".repeat(100))
        countPx(pixels, 1024, 220, 481, 40, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 10, 481, 180, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 830, 481, 180, 7, 203, 213, 225) == 0
    }
    check("the short inspector status is unchanged at status type") {
        val pixels = renderInspect(status = "REFRESHING...")
        countPx(pixels, 1024, 470, 478, 80, 3, 203, 213, 225) > 0
    }
    check("a real long-query inspector filter status fits whole") {
        val status = objectDescriptionFilterStatus("A".repeat(63), 1234, 5678)
        val pixels = renderInspect(status = status)
        status.length > 85 &&
            centredTextScale(status.uppercase(), 1024, 512, 2) == 1 &&
            countPx(pixels, 1024, 720, 481, 45, 7, 203, 213, 225) > 0
    }
    check("objects draw a long status tail whole at the stepped-down scale") {
        val pixels = renderObjects(status = "A".repeat(100))
        countPx(pixels, 1024, 760, 481, 45, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 300, 478, 400, 2, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 300, 489, 400, 3, 203, 213, 225) == 0
    }
    check("a stepped-down objects status stays centred inside the panel") {
        val pixels = renderObjects(status = "A".repeat(100))
        countPx(pixels, 1024, 220, 481, 40, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 10, 481, 180, 7, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 830, 481, 180, 7, 203, 213, 225) == 0
    }
    check("the short objects status is unchanged at status type") {
        val pixels = renderObjects(status = "TYPE NAME OR KIND")
        countPx(pixels, 1024, 470, 478, 80, 3, 203, 213, 225) > 0
    }
    check("a real long-query objects filter status fits whole") {
        val status = objectsFilterStatus("A".repeat(63), 1234, 5678)
        val pixels = renderObjects(status = status)
        status.length > 85 &&
            centredTextScale(status.uppercase(), 1024, 512, 2) == 1 &&
            countPx(pixels, 1024, 720, 481, 45, 7, 203, 213, 225) > 0
    }
    check("inspector / objects statuses clip only at the scale-1 floor at the half panel") {
        fun halfInspect(n: Int): ByteArray = renderInspect(
            status = "A".repeat(n), w = 512, h = 256,
        )
        fun halfObjects(n: Int): ByteArray = renderObjects(
            status = "A".repeat(n), w = 512, h = 256,
        )
        val clippedInspect = halfInspect(120)
        val clippedObjects = halfObjects(120)
        clippedInspect.size == 512 * 256 * 4 &&
            clippedInspect.contentEquals(halfInspect(100)) &&
            !clippedInspect.contentEquals(halfInspect(10)) &&
            clippedObjects.contentEquals(halfObjects(100)) &&
            !clippedObjects.contentEquals(halfObjects(10)) &&
            countPx(clippedInspect, 512, 60, 240, 390, 7, 203, 213, 225) > 0 &&
            countPx(clippedObjects, 512, 60, 240, 390, 7, 203, 213, 225) > 0
    }
    check("100-char inspector / objects statuses fit whole at scale 1, boundaries stay then step") {
        val text = "A".repeat(100)
        centredTextScale(text, 1024, 512, 2) == 1 &&
            centredTitleMaxChars(1024, 1) >= text.length &&
            centredTextScale("V".repeat(85), 1024, 512, 2) == 2 &&
            centredTextScale("V".repeat(86), 1024, 512, 2) == 1 &&
            renderInspect().size == 1024 * 512 * 4 &&
            renderObjects().size == 1024 * 512 * 4
    }
}
