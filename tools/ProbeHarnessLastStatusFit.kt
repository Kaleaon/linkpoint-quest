package app.linkpoint.quest.tools

import app.linkpoint.core.model.ObjectPayPrice
import app.linkpoint.quest.xr.AudioSettingsPanelState
import app.linkpoint.quest.xr.CaptureSettingsState
import app.linkpoint.quest.xr.FriendRightsDraft
import app.linkpoint.quest.xr.FriendRightsPanelState
import app.linkpoint.quest.xr.ObjectPayPanelState
import app.linkpoint.quest.xr.PeopleSearchPanelState
import app.linkpoint.quest.xr.SitPanelState
import app.linkpoint.quest.xr.TexturePreviewPanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.renderAudioSettingsPanelPixels
import app.linkpoint.quest.xr.renderCaptureSettingsPixels
import app.linkpoint.quest.xr.renderFriendRightsPanelPixels
import app.linkpoint.quest.xr.renderObjectPayPanelPixels
import app.linkpoint.quest.xr.renderPeopleSearchPanelPixels
import app.linkpoint.quest.xr.renderSitPanelPixels
import app.linkpoint.quest.xr.renderTexturePreviewPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 388 (M6 step 334) lives in its
 * own file, like sections 332-387: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun lastStatusFitChecks() {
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
    // --- 388. M6, the last seven status lines fit
    // whole, step 334 (docs/M6-LAST-STATUS-FIT.md).
    // Survey: every other panel's status already steps
    // down (steps 311-325, login wraps at step 262);
    // capture, sound, friend-rights, object-pay,
    // people-search, sit and texture-preview still
    // clipped the status to its 85-char prefix at the
    // default 1024x512 panel, while statuses naming
    // grid text (the pay line names the object, the
    // people filter names the query) can run past it,
    // so the tail was lost. Now centredTextScale from
    // base type 2 over the full width, like the rest:
    // 85 or fewer draws exactly as before, longer fits
    // whole to the 170-char scale-1 floor. Group
    // powers / script-question pick passed over, Asset
    // Blacklist waits on Joe. No wire/trunk/SEAM.
    // Status row y 478 at type 2 (14 tall), stepped
    // down y 481 glyphs 7 tall. STATUS 203,213,225,
    // error 248,113,113.
    val longStatus = "A".repeat(120)
    fun tailWhole(pixels: ByteArray): Boolean =
        countPx(pixels, 1024, 820, 481, 50, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 100, 478, 824, 3, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 100, 488, 824, 4, 203, 213, 225) == 0
    check("last status fit: capture status tail stands whole") {
        tailWhole(renderCaptureSettingsPixels(
            CaptureSettingsState(status = longStatus), 1024, 512,
        ))
    }
    check("last status fit: sound status tail stands whole") {
        tailWhole(renderAudioSettingsPanelPixels(
            AudioSettingsPanelState(status = longStatus), 1024, 512,
        ))
    }
    check("last status fit: friend-rights status tail stands whole") {
        tailWhole(renderFriendRightsPanelPixels(
            FriendRightsPanelState(
                draft = FriendRightsDraft(UUID(0, 7), 0, 0, 0),
                status = longStatus,
            ),
            1024, 512,
        ))
    }
    check("last status fit: object-pay status tail stands whole") {
        tailWhole(renderObjectPayPanelPixels(
            ObjectPayPanelState(
                payPrice = ObjectPayPrice(UUID(0, 7), 50, listOf(10, 25)),
                objectName = "Vendor",
                status = longStatus,
            ),
            1024, 512,
        ))
    }
    check("last status fit: people-search status tail stands whole") {
        tailWhole(renderPeopleSearchPanelPixels(
            PeopleSearchPanelState(status = longStatus), 1024, 512,
        ))
    }
    check("last status fit: sit status tail stands whole") {
        tailWhole(renderSitPanelPixels(
            SitPanelState(status = longStatus), 1024, 512,
        ))
    }
    check("last status fit: texture-preview status tail stands whole") {
        tailWhole(renderTexturePreviewPanelPixels(
            TexturePreviewPanelState(status = longStatus), 1024, 512,
        ))
    }
    check("last status fit: a short status is unchanged at status type") {
        val pixels = renderSitPanelPixels(
            SitPanelState(status = "NOT CONNECTED"), 1024, 512,
        )
        countPx(pixels, 1024, 400, 478, 224, 3, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 820, 481, 50, 7, 203, 213, 225) == 0
    }
    check("last status fit: a long error status keeps the error colour") {
        val pixels = renderPeopleSearchPanelPixels(
            PeopleSearchPanelState(status = longStatus, statusError = true),
            1024, 512,
        )
        countPx(pixels, 1024, 820, 481, 50, 7, 248, 113, 113) > 0 &&
            countPx(pixels, 1024, 820, 481, 50, 7, 203, 213, 225) == 0
    }
    check("last status fit: the 85/86 boundary and the 170 floor") {
        centredTextScale("A".repeat(85), 1024, 512, 2) == 2 &&
            centredTextScale("A".repeat(86), 1024, 512, 2) == 1 &&
            centredTitleMaxChars(1024, 1) == 170
    }
}
