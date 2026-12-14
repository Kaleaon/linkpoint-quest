package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.NAMEPLATE_WHOLE_TEXT_CHARS
import app.linkpoint.quest.xr.RadarDot
import app.linkpoint.quest.xr.RadarPanelState
import app.linkpoint.quest.xr.RadarPlot
import app.linkpoint.quest.xr.centredTextScale
import app.linkpoint.quest.xr.radarFilter
import app.linkpoint.quest.xr.radarRowText
import app.linkpoint.quest.xr.radarRowsFor
import app.linkpoint.quest.xr.renderRadarPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 387 (M6 step 333) lives in its
 * own file, like sections 332-386: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 */
internal fun radarNameFitChecks() {
    // --- 387. M6, radar names stand whole, step 333
    // (docs/M6-RADAR-NAME-FIT.md). VrRadar capped the
    // resident name at NAMEPLATE_MAX_TEXT_CHARS (15)
    // in radarRowText + radarRowsFor, losing a grid
    // display name's tail (up to 31) on the tap-to-IM
    // row and in the filter haystack. Now whole to
    // NAMEPLATE_WHOLE_TEXT_CHARS (31, step 332's
    // plate rule); the row renderer already steps
    // type down (step 329) and 31 + " - 362 M" fits
    // its 40-char scale-1 floor. No wire/trunk/SEAM.
    fun dot(name: String?, dist: Float = 12f) =
        RadarDot(UUID(0, 7), 3f, 4f, dist, name, name != null)
    val whole31 = "ABCDEFGHIJKLMNOPQRSTUVWXYZABCDE"
    check("radar name fit: a 31-char display name stands whole on the row") {
        radarRowText(dot(whole31)) == "$whole31 - 12 M"
    }
    check("radar name fit: the 15/16 boundary no longer cuts") {
        radarRowText(dot("A".repeat(15))) == "${"A".repeat(15)} - 12 M" &&
            radarRowText(dot("A".repeat(16))) == "${"A".repeat(16)} - 12 M"
    }
    check("radar name fit: text past 31 chars clips only at that floor") {
        radarRowText(dot("A".repeat(40))) == "${"A".repeat(31)} - 12 M" &&
            NAMEPLATE_WHOLE_TEXT_CHARS == 31
    }
    check("radar name fit: the unresolved fallback is unchanged") {
        radarRowText(dot(null)) == "Resident - 12 M"
    }
    check("radar name fit: listed rows carry the whole name") {
        val plot = RadarPlot(listOf(dot(whole31)), 1)
        radarRowsFor(plot).single().name == whole31
    }
    check("radar name fit: the filter finds a name by its tail past 15") {
        val residents = listOf(dot(whole31), dot("Pyn"))
        radarFilter(residents, "xyzabcde").single().displayName == whole31 &&
            radarFilter(residents, "pyn").single().displayName == "Pyn"
    }
    check("radar name fit: the filter still matches the distance") {
        radarFilter(listOf(dot(whole31, 12f)), "12 m").size == 1
    }
    check("radar name fit: short names read exactly as before") {
        radarRowText(dot("Pyn", 3f)) == "Pyn - 3 M"
    }
    check("radar name fit: whole name + longest distance fits the row floor") {
        val text = radarRowText(dot(whole31, 362f)).uppercase()
        text.length == 39 &&
            centredTextScale(text, 240, 512, 2) == 1
    }
    check("radar name fit: the rendered row holds the tail glyphs") {
        val plot = RadarPlot(listOf(dot(whole31)), 1)
        val pixels = renderRadarPanelPixels(
            RadarPanelState(plot = plot, rows = radarRowsFor(plot), headKnown = true),
            1024, 512,
        )
        // Row 0 name area x 488..728, y 88..116; tail
        // glyphs land past x 680 at scale 1. VALUE
        // 235,240,245.
        var tail = 0
        for (y in 88 until 116) {
            for (x in 680 until 728) {
                val o = (y * 1024 + x) * 4
                if ((pixels[o].toInt() and 0xFF) == 235 &&
                    (pixels[o + 1].toInt() and 0xFF) == 240
                ) {
                    tail++
                }
            }
        }
        tail > 0
    }
}
