package app.linkpoint.quest.tools

import app.linkpoint.quest.network.AirplaneModeState
import app.linkpoint.quest.network.airplaneModeIsWarning
import app.linkpoint.quest.network.airplaneModeLoopLine
import app.linkpoint.quest.network.airplaneModeState
import app.linkpoint.quest.network.airplaneModeStatusWord
import java.io.File

/**
 * ProbeHarness section 984 (M6 step 930)
 * lives in its own file, like sections
 * 332-983. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-929 claimed
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage and device idle; airplane
 * mode was still unclaimed —
 * nothing read AIRPLANE_MODE_ON, so
 * connectivity said offline but
 * never why, and the wearer hunted
 * Wi-Fi settings for a radio switch
 * that lives elsewhere. Fix:
 * AIRPLANE_MODE_ON read at create,
 * re-read on
 * ACTION_AIRPLANE_MODE_CHANGED
 * (the re-read is authoritative
 * over the broadcast's extra),
 * flat status always names it,
 * in-world line speaks only on,
 * unknown never alarms and is not
 * off, nothing gated and no radio
 * toggle claimed. Shell-owned, no
 * SEAM, no wire, no permission.
 * Docs: docs/M6-AIRPLANE-MODE-STATE.md.
 */
internal fun airplaneModeStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val manifest = read(
        "app/src/main/AndroidManifest.xml",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/AirplaneModeState.kt",
    )

    // --- 984. M6, airplane mode state,
    // step 930 (docs/M6-AIRPLANE-MODE-STATE.md).
    check("airplane mode state: doc exists") {
        File(seed, "docs/M6-AIRPLANE-MODE-STATE.md")
            .exists()
    }
    check("airplane mode state: reads classify") {
        airplaneModeState(1) ==
            AirplaneModeState.ON &&
            airplaneModeState(0) ==
            AirplaneModeState.OFF
    }
    check("airplane mode state: unread is unknown, not off") {
        // A refused read, the absent-
        // setting sentinel and any
        // undefined value are not
        // evidence the radios are on.
        airplaneModeState(null) ==
            AirplaneModeState.UNKNOWN &&
            airplaneModeState(-1) ==
            AirplaneModeState.UNKNOWN &&
            airplaneModeState(2) ==
            AirplaneModeState.UNKNOWN &&
            airplaneModeState(null) !=
            AirplaneModeState.OFF
    }
    check("airplane mode state: warning only on") {
        !airplaneModeIsWarning(AirplaneModeState.UNKNOWN) &&
            !airplaneModeIsWarning(AirplaneModeState.OFF) &&
            airplaneModeIsWarning(AirplaneModeState.ON)
    }
    check("airplane mode state: flat word names state") {
        airplaneModeStatusWord(
            AirplaneModeState.UNKNOWN,
        ) == "unknown" &&
            airplaneModeStatusWord(
                AirplaneModeState.OFF,
            ) == "off" &&
            airplaneModeStatusWord(
                AirplaneModeState.ON,
            ) == "on"
    }
    check("airplane mode state: loop line speaks only on") {
        airplaneModeLoopLine(AirplaneModeState.UNKNOWN) ==
            "" &&
            airplaneModeLoopLine(AirplaneModeState.OFF) ==
            "" &&
            airplaneModeLoopLine(AirplaneModeState.ON) ==
            " — AIRPLANE MODE"
    }
    check("airplane mode state: initial read at create") {
        // UNKNOWN until a read lands;
        // the register stands after
        // device idle, before first
        // render.
        activity.contains(
            "private var airplaneModeStateValue: " +
                "AirplaneModeState =\n" +
                "        AirplaneModeState.UNKNOWN",
        ) &&
            activity.contains("AIRPLANE_MODE_ON") &&
            activity.substringAfter(
                "registerDeviceIdleReceiver()\n" +
                    "        // M6 step 930",
            ).let { tail ->
                tail.indexOf(
                    "registerAirplaneModeReceiver()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("airplane mode state: broadcast re-reads, destroy unregisters") {
        activity.contains(
            "ACTION_AIRPLANE_MODE_CHANGED",
        ) &&
            activity.contains(
                "unregisterAirplaneModeReceiver()",
            ) &&
            // The broadcast's extra is
            // not trusted: each one
            // re-reads the setting.
            activity.substringAfter(
                "private fun registerAirplaneModeReceiver()",
            ).substringBefore(
                "private fun unregisterAirplaneModeReceiver()",
            ).contains("applyAirplaneModeRead()")
    }
    check("airplane mode state: status lines carry airplane mode") {
        activity.contains("\"Airplane mode: \" +") &&
            activity.contains("airplaneModeStatusWord(") &&
            activity.contains("airplaneModeLoopLine(")
    }
    check("airplane mode state: no permission, nothing gated") {
        !manifest.contains("WRITE_SETTINGS") &&
            !manifest.contains("AIRPLANE") &&
            // The decision half is pure:
            // no platform import, and the
            // shell never writes the
            // setting or toggles radios.
            !model.contains("import android") &&
            !activity.contains("Settings.Global.putInt") &&
            !activity.contains("WRITE_SETTINGS")
    }
    dataSaverStateChecks(seed)
}
