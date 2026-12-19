package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ClassifiedSearchRow
import app.linkpoint.quest.xr.EventSearchDetail
import app.linkpoint.quest.xr.EventSearchRow
import app.linkpoint.quest.xr.EventTeleportTarget
import app.linkpoint.quest.xr.PlaceSearchDetail
import app.linkpoint.quest.xr.PlaceSearchRow
import app.linkpoint.quest.xr.PlaceTeleportTarget
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 579 (M6 step 525)
 * lives in its own file, like sections
 * 332-578. UNVERIFIED-ON-DEVICE.
 *
 * The search / event panel row survey
 * named next found the classified, event
 * and place rows and details still
 * printing their names (and the event's
 * date and host) whole, beside the two
 * search-teleport targets printing their
 * region handle and local position. All
 * seven now stand redacted; the fields
 * still carry the real values. No check
 * claims a search ran on a headset.
 * Docs:
 * docs/M6-SEARCH-EVENT-PANEL-SECRET-TOSTRING.md.
 */
internal fun searchEventPanelSecretToStringChecks(
    seed: File,
) {
    // --- 579. M6, search / event panel
    // secret toString, step 525
    // (docs/M6-SEARCH-EVENT-PANEL-SECRET-TOSTRING.md).
    val secret = "Secret525"
    val pid = UUID(0L, 525L)
    val classified = ClassifiedSearchRow(
        pid, "$secret Listing", 525, 525525L,
    )
    check("classified row hides its name") {
        val word = classified.toString()
        !word.contains(secret) &&
            word.contains("displayName=<redacted>") &&
            word.contains("priceForListing=525") &&
            word.contains("expirationDate=525525") &&
            classified.displayName == "$secret Listing"
    }
    val eventRow = EventSearchRow(
        525L, "$secret Event", "$secret Date", pid,
    )
    check("event row hides name and date") {
        val word = eventRow.toString()
        !word.contains(secret) &&
            word.contains("eventId=525") &&
            word.contains("displayName=<redacted>") &&
            word.contains("date=<redacted>") &&
            eventRow.displayName == "$secret Event" &&
            eventRow.date == "$secret Date"
    }
    val eventDetail = EventSearchDetail(
        "$secret Event", "$secret Date",
        "$secret Host", "MATURE",
    )
    check("event detail hides name date and host") {
        val word = eventDetail.toString()
        !word.contains(secret) &&
            word.contains("name=<redacted>") &&
            word.contains("date=<redacted>") &&
            word.contains("hostName=<redacted>") &&
            word.contains("maturity=MATURE") &&
            eventDetail.hostName == "$secret Host"
    }
    val placeRow = PlaceSearchRow(
        pid, "$secret Place", 525.25f,
    )
    check("place row hides its name") {
        val word = placeRow.toString()
        !word.contains(secret) &&
            word.contains("displayName=<redacted>") &&
            word.contains("dwell=525.25") &&
            placeRow.displayName == "$secret Place"
    }
    val placeDetail = PlaceSearchDetail(
        "$secret Place", true, false, 525.25f,
    )
    check("place detail hides its name") {
        val word = placeDetail.toString()
        !word.contains(secret) &&
            word.contains("name=<redacted>") &&
            word.contains("forSale=true") &&
            word.contains("auction=false") &&
            word.contains("dwell=525.25") &&
            placeDetail.name == "$secret Place"
    }
    val eventTarget = EventTeleportTarget(
        525525L, 525.25f, 525.5f, 525.75f,
    )
    val placeTarget = PlaceTeleportTarget(
        525525L, 525.25f, 525.5f, 525.75f,
    )
    check("teleport targets hide destination") {
        val words = listOf(eventTarget, placeTarget)
            .toString()
        !words.contains("525525") &&
            !words.contains("525.25") &&
            eventTarget.toString()
                .contains("regionHandle=<redacted>") &&
            placeTarget.toString()
                .contains("x=<redacted>") &&
            eventTarget.x == 525.25f &&
            placeTarget.regionHandle == 525525L
    }
    check("a list of the words hides every value") {
        val word = listOf(
            classified, eventRow, eventDetail,
            placeRow, placeDetail, eventTarget,
            placeTarget,
        ).toString()
        // Dwell stays by design; names,
        // dates, host and handles hide.
        !word.contains(secret) &&
            !word.contains("regionHandle=525") &&
            !word.contains("x=525")
    }
    check("all seven words are overridden") {
        val xr = "app/src/main/kotlin/app/linkpoint/quest/xr/"
        fun overrides(path: String): Int =
            File(seed, xr + path).readText()
                .split("override fun toString").size - 1
        // Seven new overrides this step
        // (classified row, event row / detail,
        // place row / detail, event / place
        // teleport targets) beside the panel
        // states redacted at step 508/510.
        overrides("VrClassifiedSearchPanel.kt") == 2 &&
            overrides("VrEventSearchPanel.kt") == 3 &&
            overrides("VrPlaceSearchPanel.kt") == 3 &&
            overrides("VrEventTeleport.kt") == 1 &&
            overrides("VrPlaceTeleport.kt") == 1
    }
}
