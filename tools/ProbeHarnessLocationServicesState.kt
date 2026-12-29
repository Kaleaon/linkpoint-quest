package app.linkpoint.quest.tools

import app.linkpoint.quest.location.LocationServicesState
import app.linkpoint.quest.location.locationServicesIsNoted
import app.linkpoint.quest.location.locationServicesLoopLine
import app.linkpoint.quest.location.locationServicesState
import app.linkpoint.quest.location.locationServicesStatusWord
import java.io.File

/**
 * ProbeHarness section 1058 (M6 step 1004)
 * lives in its own file, like sections
 * 332-1057. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1003 exhausted the
 * CaptioningManager boolean
 * getters; isHighContrastTextEnabled
 * (API 36) waits above verify.sh's
 * android-34 jar pin;
 * LocationManager isLocationEnabled
 * (since API 28, below minSdk 29,
 * so unguarded) was still unread;
 * a refused read or a missing
 * service is unknown, never
 * disabled; no state speaks
 * in-world; no location is read.
 * Fix: read at create, re-read
 * on resume (no listener), flat
 * status always names it,
 * nothing gated, no permission
 * needed. Shell-owned, no SEAM,
 * no wire.
 * Docs: docs/M6-LOCATION-SERVICES-STATE.md.
 */
internal fun locationServicesStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/location/LocationServicesState.kt",
    )

    // --- 1058. M6, location services
    // state, step 1004
    // (docs/M6-LOCATION-SERVICES-STATE.md).
    check("location services: doc exists") {
        File(
            seed,
            "docs/M6-LOCATION-SERVICES-STATE.md",
        ).exists()
    }
    check("location services: enabled") {
        locationServicesState(true) ==
            LocationServicesState.ENABLED
    }
    check("location services: disabled") {
        locationServicesState(false) ==
            LocationServicesState.DISABLED
    }
    check("location services: unread unknown") {
        locationServicesState(null) ==
            LocationServicesState.UNKNOWN &&
            locationServicesState(null) !=
            LocationServicesState.DISABLED
    }
    check("location services: noted set") {
        LocationServicesState.entries.filter {
            locationServicesIsNoted(it)
        } == emptyList<LocationServicesState>()
    }
    check("location services: flat word") {
        locationServicesStatusWord(
            LocationServicesState.UNKNOWN,
        ) == "unknown" &&
            locationServicesStatusWord(
                LocationServicesState.ENABLED,
            ) == "enabled" &&
            locationServicesStatusWord(
                LocationServicesState.DISABLED,
            ) == "disabled"
    }
    check("location services: loop line") {
        LocationServicesState.entries.all {
            locationServicesLoopLine(it) == ""
        }
    }
    check("location services: initial read") {
        activity.contains(
            "LocationServicesState =\n" +
                "        LocationServicesState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyCallCaptioningRead()\n" +
                    "        // M6 step 1004",
            ).let { tail ->
                tail.indexOf(
                    "applyLocationServicesRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("location services: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyLocationServicesRead()",
        ) &&
            !activity.contains(
                "locationServicesListener",
            )
    }
    check("location services: status lines") {
        activity.contains(
            "\"Location services: \" +",
        ) &&
            activity.contains(
                "locationServicesStatusWord(",
            ) &&
            activity.contains(
                "locationServicesLoopLine(",
            )
    }
    check("location services: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "isLocationEnabled",
            ) &&
            activity.contains(
                "Context.LOCATION_SERVICE",
            )
    }
    check("location services: own words") {
        LocationServicesState.entries
            .map { locationServicesStatusWord(it) }
            .distinct().size ==
            LocationServicesState.entries.size
    }
    vibratorPresenceStateChecks(seed)
}
