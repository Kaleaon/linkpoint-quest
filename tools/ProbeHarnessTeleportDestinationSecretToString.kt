package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.LoginFormHover
import app.linkpoint.quest.xr.TeleportDestination
import app.linkpoint.quest.xr.TeleportForm
import app.linkpoint.quest.xr.TeleportPanelState
import app.linkpoint.quest.xr.TeleportRetryRequest
import app.linkpoint.quest.xr.TeleportRetryState
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 580 (M6 step 526)
 * lives in its own file, like sections
 * 332-579. UNVERIFIED-ON-DEVICE.
 *
 * The remaining-panel survey found the
 * teleport destination types still
 * printing whole: the typed form, the
 * parsed destination, the panel state
 * (form plus a status that can name the
 * destination) and the retry's stored
 * location request. All four now stand
 * redacted; the fields still carry the
 * real values. No check claims a
 * teleport ran on a headset. Docs:
 * docs/M6-TELEPORT-DESTINATION-SECRET-TOSTRING.md.
 */
internal fun teleportDestinationSecretToStringChecks(
    seed: File,
) {
    // --- 580. M6, teleport destination
    // secret toString, step 526
    // (docs/M6-TELEPORT-DESTINATION-SECRET-TOSTRING.md).
    val secret = "Secret526"
    val form = TeleportForm(
        region = "$secret Region",
        regionCursor = 6,
        x = "111.25", xCursor = 3,
        y = "222.5", yCursor = 3,
        z = "333.75", zCursor = 3,
    )
    check("teleport form hides typed destination") {
        val word = form.toString()
        !word.contains(secret) &&
            !word.contains("111.25") &&
            !word.contains("222.5") &&
            !word.contains("333.75") &&
            word.contains("region=<redacted>") &&
            word.contains("regionCursor=6") &&
            form.region == "$secret Region" &&
            form.x == "111.25"
    }
    val destination = TeleportDestination(
        "$secret Region", 111.25f, 222.5f, 333.75f,
    )
    check("teleport destination hides region and spot") {
        val word = destination.toString()
        !word.contains(secret) &&
            !word.contains("111.25") &&
            word.contains("region=<redacted>") &&
            word.contains("x=<redacted>") &&
            destination.region == "$secret Region" &&
            destination.z == 333.75f
    }
    val panel = TeleportPanelState(
        form = form,
        hover = LoginFormHover(0.25f, 0.75f),
        status = "GOING TO $secret",
        statusError = true,
        arrivalHandled = true,
        lureCount = 2,
        requestCount = 3,
        historyCount = 4,
        eventSearchArmed = true,
    )
    check("teleport panel hides form and status") {
        val word = panel.toString()
        !word.contains(secret) &&
            !word.contains("111.25") &&
            word.contains("status=<redacted>") &&
            word.contains("statusError=true") &&
            word.contains("lureCount=2") &&
            word.contains("historyCount=4") &&
            panel.status == "GOING TO $secret" &&
            panel.form.region == "$secret Region"
    }
    val location = TeleportRetryRequest.Location(
        526526L, 111.25f, 222.5f, 333.75f,
    )
    check("retry location hides handle and spot") {
        val word = location.toString()
        !word.contains("526526") &&
            !word.contains("111.25") &&
            word.contains("regionHandle=<redacted>") &&
            location.regionHandle == 526526L &&
            location.y == 222.5f
    }
    val retry = TeleportRetryState()
        .withSent(location)
    check("retry state inherits the redaction") {
        val word = retry.toString()
        !word.contains("526526") &&
            !word.contains("222.5") &&
            word.contains("retriesLeft=1") &&
            retry.retryAvailable &&
            retry.lastRequest == location
    }
    check("landmark and lure ids stay by design") {
        val landmark = TeleportRetryRequest
            .Landmark(UUID(0L, 526L))
        val lure = TeleportRetryRequest
            .Lure(UUID(0L, 527L))
        landmark.toString().contains("itemId=") &&
            lure.toString()
                .contains("lureSessionId=")
    }
    check("a list of the words hides every value") {
        val word = listOf(
            form, destination, panel, location,
            retry,
        ).toString()
        !word.contains(secret) &&
            !word.contains("526526") &&
            !word.contains("111.25")
    }
    check("all four words are overridden") {
        val xr =
            "app/src/main/kotlin/app/linkpoint/quest/xr/"
        fun overrides(path: String): Int =
            File(seed, xr + path).readText()
                .split("override fun toString")
                .size - 1
        // Four new overrides this step
        // (form, destination, panel state,
        // retry location).
        overrides("VrTeleport.kt") == 2 &&
            overrides("VrTeleportPanel.kt") == 1 &&
            // Step 534 added the retry-state word.
            overrides("VrTeleportRetry.kt") == 2
    }
}
