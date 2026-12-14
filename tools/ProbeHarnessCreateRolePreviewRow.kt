package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.GroupRolesPanelMode
import app.linkpoint.quest.xr.GroupRolesPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderGroupRolesPanelPixels

/**
 * ProbeHarness section 385 (M6 step 331) lives in its
 * own file, like sections 332-384: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun createRolePreviewRowFitChecks() {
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
    // --- 385. M6, create-role preview fits whole,
    // step 331 (docs/M6-CREATE-ROLE-PREVIEW-FIT.md).
    // Survey: the composer preview still clipped at
    // 77 chars -- the preview area is 928 px at the
    // default panel -- losing a long typed role
    // name's tail (ROLE_NAME_MAX_LENGTH is 254
    // bytes) and the picked-power count after it.
    // The blank-name hint is a short fixed line.
    // Group powers / script-question pick passed
    // over, Asset Blacklist waits on Joe. No new
    // state, no wire/trunk/SEAM. Preview x 48,
    // y 224, type 2 glyphs at y 231, stepped down
    // at y 234 glyphs 7 tall, pitch 28.
    // LABEL 203,213,225.
    fun renderCreate(
        name: String = "Pyn",
        mask: Long = 0L,
        w: Int = 1024, h: Int = 512,
    ): ByteArray = renderGroupRolesPanelPixels(
        GroupRolesPanelState(
            mode = GroupRolesPanelMode.CREATE,
            createName = name,
            createPowersMask = mask,
        ),
        w, h,
    )
    check("create-role preview draws a long name tail whole at the stepped-down scale") {
        val pixels = renderCreate(name = "A".repeat(100))
        countPx(pixels, 1024, 700, 234, 56, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 200, 231, 400, 3, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 200, 241, 400, 3, 203, 213, 225) == 0
    }
    check("a stepped-down create-role preview stays inside the preview area") {
        val pixels = renderCreate(name = "A".repeat(100))
        countPx(pixels, 1024, 48, 234, 40, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 976, 234, 10, 7, 203, 213, 225) == 0
    }
    check("the short create-role preview is unchanged at line type") {
        val pixels = renderCreate()
        countPx(pixels, 1024, 48, 231, 36, 14, 203, 213, 225) > 0
    }
    check("a long create-role preview keeps its power count stepped down") {
        val pixels = renderCreate(name = "A".repeat(90), mask = 2L)
        countPx(pixels, 1024, 640, 234, 50, 7, 203, 213, 225) > 0
    }
    check("the blank-name create-role hint keeps line type") {
        val pixels = renderCreate(name = "")
        countPx(pixels, 1024, 48, 231, 36, 14, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 234, 36, 7, 203, 213, 225) > 0
    }
    check("a real 154-char create-role preview fits whole at scale 1") {
        val line = "ROLE '" + "A".repeat(136) + "' - 0 POWERS"
        centredTextScale(line, 928, 512, 2) == 1 &&
            centredTitleMaxChars(928, 1) >= line.length &&
            countPx(
                renderCreate(name = "A".repeat(136)),
                1024, 924, 234, 48, 7, 203, 213, 225,
            ) > 0
    }
    check("create-role preview clips only at the scale-1 floor at the half panel") {
        fun half(n: Int): ByteArray = renderCreate(
            name = "A".repeat(n), w = 512, h = 256,
        )
        val clipped = half(100)
        clipped.size == 512 * 256 * 4 &&
            clipped.contentEquals(half(71)) &&
            !clipped.contentEquals(half(3))
    }
    check("154-char create-role previews fit whole at scale 1, boundaries stay then step") {
        centredTextScale("A".repeat(77), 928, 512, 2) == 2 &&
            centredTextScale("A".repeat(78), 928, 512, 2) == 1 &&
            centredTextScale("A".repeat(154), 928, 512, 2) == 1 &&
            renderCreate().size == 1024 * 512 * 4
    }
    check("a create-role preview at the 77-char boundary keeps line type, one more steps down") {
        val atBoundary = renderCreate(name = "A".repeat(59))
        val pastBoundary = renderCreate(name = "A".repeat(60))
        countPx(atBoundary, 1024, 900, 231, 60, 3, 203, 213, 225) > 0 &&
            countPx(pastBoundary, 1024, 200, 231, 400, 3, 203, 213, 225) == 0 &&
            countPx(pastBoundary, 1024, 450, 234, 60, 7, 203, 213, 225) > 0
    }
    check("a create-role preview past the floor clips to the same prefix") {
        renderCreate(name = "A".repeat(200))
            .contentEquals(renderCreate(name = "A".repeat(148))) &&
            !renderCreate(name = "A".repeat(200))
                .contentEquals(renderCreate(name = "A".repeat(100)))
    }
}
