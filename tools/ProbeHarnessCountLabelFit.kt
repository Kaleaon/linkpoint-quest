package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.GroupNoticeSendPanelState
import app.linkpoint.quest.xr.ObjectInspectEntry
import app.linkpoint.quest.xr.ObjectInspectPanelState
import app.linkpoint.quest.xr.ProfileEntry
import app.linkpoint.quest.xr.ProfilePanelState
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.centredTitleMaxChars
import app.linkpoint.quest.xr.eventDetailLabel
import app.linkpoint.quest.xr.inviteMessageLabel
import app.linkpoint.quest.xr.noticePreviewLabel
import app.linkpoint.quest.xr.objectDescriptionLabel
import app.linkpoint.quest.xr.profileAboutLabel
import app.linkpoint.quest.xr.renderGroupNoticeSendPanelPixels
import app.linkpoint.quest.xr.renderObjectInspectPanelPixels
import app.linkpoint.quest.xr.renderProfilePanelPixels
import app.linkpoint.quest.xr.roleDescriptionLabel
import java.util.UUID

/**
 * ProbeHarness section 389 (M6 step 335) lives in its
 * own file, like sections 332-388: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun countLabelFitChecks() {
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
    // --- 389. M6, count labels fit whole, step 335
    // (docs/M6-COUNT-LABEL-FIT.md). Survey: the
    // remaining take(maxChars) sites are wrapped
    // lines / short fixed lines, but the thirteen
    // count labels left of FILTER (DETAIL / MESSAGE /
    // DESCRIPTION / ABOUT / PREVIEW, with match
    // counts and page) still clipped to the 29 chars
    // that span holds at line type at the default
    // panel, so a long filtered text lost the page
    // tail. All thirteen now centredTextScale from
    // base type 2 over the 356 px span, whole to the
    // 59-char scale-1 floor. Group powers /
    // script-question pick passed over, Asset
    // Blacklist waits on Joe. No wire/trunk/SEAM.
    // Label x 48; stepped-down glyphs 7 tall centred
    // in the 28 px pitch / band. VALUE 235,240,245,
    // LABEL 203,213,225.
    val longLines = "A\n".repeat(2000)
    check("count label fit: inspector DESCRIPTION label tail stands whole") {
        // 2000 wrapped lines, query matches all, 1000
        // pages: "DESCRIPTION: (2000/2000) (1/1000)",
        // 33 chars. Label row y 80, stepped down y 90.
        val pixels = renderObjectInspectPanelPixels(
            ObjectInspectPanelState(
                entry = ObjectInspectEntry(
                    UUID(0, 1), UUID(0, 2), UUID(0, 3),
                    "Chair", longLines,
                ),
                descriptionFilterQuery = "A",
            ),
            1024, 512,
        )
        objectDescriptionLabel("A", 2000, 2000, 0, 1000).length == 33 &&
            countPx(pixels, 1024, 210, 90, 36, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 87, 356, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 97, 356, 3, 235, 240, 245) == 0
    }
    check("count label fit: a short DESCRIPTION label is unchanged") {
        val pixels = renderObjectInspectPanelPixels(
            ObjectInspectPanelState(
                entry = ObjectInspectEntry(
                    UUID(0, 1), UUID(0, 2), UUID(0, 3),
                    "Chair", "Wooden",
                ),
            ),
            1024, 512,
        )
        // "DESCRIPTION:" at line type, row y 80 + 7.
        countPx(pixels, 1024, 48, 87, 144, 3, 235, 240, 245) > 0
    }
    check("count label fit: profile ABOUT label tail stands whole") {
        // 100000 wrapped lines: "ABOUT: (100000/100000)
        // (1/25000)", 32 chars. Label row y 148,
        // stepped down y 158.
        val pixels = renderProfilePanelPixels(
            ProfilePanelState(
                displayName = "Pyn",
                entry = ProfileEntry(
                    UUID(0, 1), "A\n".repeat(100000), "2020-01-01",
                    UUID(0, 0), "", UUID(0, 0),
                ),
                aboutFilterQuery = "A",
            ),
            1024, 512,
        )
        profileAboutLabel(false, "A", 100000, 100000, 0, 25000)
            .length == 32 &&
            countPx(pixels, 1024, 204, 158, 36, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 48, 155, 356, 3, 235, 240, 245) == 0 &&
            countPx(pixels, 1024, 48, 165, 356, 3, 235, 240, 245) == 0
    }
    check("count label fit: notice PREVIEW label tail stands whole") {
        // "PREVIEW: (20000/20000) (1/10000)", 32 chars.
        // Label row y 224, stepped down y 234, LABEL.
        val pixels = renderGroupNoticeSendPanelPixels(
            GroupNoticeSendPanelState(
                subject = "Hi",
                body = "A\n".repeat(20000),
                previewFilterQuery = "A",
            ),
            1024, 512,
        )
        noticePreviewLabel("A", 20000, 20000, 0, 10000).length == 32 &&
            countPx(pixels, 1024, 204, 234, 36, 7, 203, 213, 225) > 0 &&
            countPx(pixels, 1024, 48, 231, 356, 3, 203, 213, 225) == 0 &&
            countPx(pixels, 1024, 48, 241, 356, 3, 203, 213, 225) == 0
    }
    check("count label fit: MESSAGE and DETAIL labels past 29 step down") {
        val message = inviteMessageLabel("A", 20000, 20000, 0, 10000)
        val detail = eventDetailLabel("A", 20000, 20000, 0, 10000)
        message.length == 32 && detail.length == 31 &&
            centredTextScale(message, 356, 512, 2) == 1 &&
            centredTextScale(detail, 356, 512, 2) == 1
    }
    check("count label fit: role DESCRIPTION label past 29 steps down") {
        val label = roleDescriptionLabel("A", 267, 267, 0, 134)
        label.length == 30 &&
            centredTextScale(label, 356, 512, 2) == 1 &&
            centredTitleMaxChars(356, 1) >= label.length
    }
    check("count label fit: the 29/30 boundary and the 59 floor") {
        centredTextScale("A".repeat(29), 356, 512, 2) == 2 &&
            centredTextScale("A".repeat(30), 356, 512, 2) == 1 &&
            centredTitleMaxChars(356, 2) == 29 &&
            centredTitleMaxChars(356, 1) == 59
    }
    check("count label fit: a stepped-down label stays left of FILTER") {
        val pixels = renderObjectInspectPanelPixels(
            ObjectInspectPanelState(
                entry = ObjectInspectEntry(
                    UUID(0, 1), UUID(0, 2), UUID(0, 3),
                    "Chair", longLines,
                ),
                descriptionFilterQuery = "A",
            ),
            1024, 512,
        )
        // FILTER starts at x 404; the 33-char label at
        // scale 1 ends at 48 + 33 * 6 = 246.
        countPx(pixels, 1024, 48, 90, 40, 7, 235, 240, 245) > 0 &&
            countPx(pixels, 1024, 252, 90, 152, 7, 235, 240, 245) == 0
    }
    check("count label fit: short count labels keep line type") {
        centredTextScale(
            inviteMessageLabel("", 0, 0, 0, 1), 356, 512, 2,
        ) == 2 &&
            centredTextScale(
                eventDetailLabel("A", 3, 40, 0, 10), 356, 512, 2,
            ) == 2 &&
            centredTextScale(
                profileAboutLabel(false, "", 0, 0, 0, 1), 356, 512, 2,
            ) == 2
    }
    check("count label fit: labels clip only at the scale-1 floor") {
        // Even Int.MAX_VALUE counts keep the label
        // inside the 59-char floor, so it stands
        // whole at scale 1; a generic 60-char label
        // is the first that clips, at that floor.
        val huge = objectDescriptionLabel(
            "A", Int.MAX_VALUE, Int.MAX_VALUE, 0, Int.MAX_VALUE,
        )
        huge.length in 30..59 &&
            centredTextScale(huge, 356, 512, 2) == 1 &&
            centredTextScale("X".repeat(60), 356, 512, 2) == 1 &&
            centredTitleMaxChars(356, 1) == 59
    }
}
