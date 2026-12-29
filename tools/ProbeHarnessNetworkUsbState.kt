package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkUsbState
import app.linkpoint.quest.network.networkUsbIsNoted
import app.linkpoint.quest.network.networkUsbLoopLine
import app.linkpoint.quest.network.networkUsbState
import app.linkpoint.quest.network.networkUsbStatusWord
import java.io.File

/**
 * ProbeHarness section 1016 (M6 step 962)
 * lives in its own file, like sections
 * 332-1015. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-961 claimed
 * memory trim through network
 * ethernet; the public
 * capability words are
 * exhausted (carrier/telephony
 * words and NOT_ROAMING passed
 * over), and of the transport
 * words TRANSPORT_VPN (946) and
 * TRANSPORT_ETHERNET (961) were
 * claimed. TRANSPORT_WIFI is
 * deliberately passed over:
 * Wi-Fi presence is the normal
 * Quest state, so noting it
 * in-world would always speak.
 * Whether the active network
 * rides USB was still
 * unclaimed — nothing read
 * TRANSPORT_USB (the only USB
 * mentions were export docs),
 * so a USB-tethered or
 * USB-gadget Quest had no word,
 * distinct from ethernet (961,
 * wired adapter/dock), the
 * Wi-Fi radio state (938, radio
 * enabled or not), connectivity,
 * VPN / network not-VPN,
 * network local network (960),
 * network prioritize
 * bandwidth (959), network
 * prioritize latency (958),
 * network Wi-Fi P2P (957),
 * network internet, network
 * trusted, network foreground,
 * captive portal and data
 * saver. Honest shape: absence
 * is the normal Wi-Fi state and
 * proves nothing wrong, so it
 * never warns; only presence
 * speaks in-world, as a
 * positive note.
 * Fix: read at create, re-read
 * on resume (no receiver — the
 * family's only broadcast,
 * CONNECTIVITY_ACTION, is
 * deprecated and not a USB
 * signal), flat status always
 * names it, in-world line notes
 * only a present USB transport,
 * unknown never alarms and is
 * not USB, nothing gated, no
 * network-changing ask, reading
 * rides step 923's declared
 * ACCESS_NETWORK_STATE, no
 * manifest change.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-USB-STATE.md.
 */
internal fun networkUsbStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkUsbState.kt",
    )

    // --- 1016. M6, network USB
    // state, step 962
    // (docs/M6-NETWORK-USB-STATE.md).
    check("network usb: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-USB-STATE.md",
        ).exists()
    }
    check("network usb: reads classify") {
        networkUsbState(true) ==
            NetworkUsbState.USB &&
            networkUsbState(false) ==
            NetworkUsbState.NOT_USB
    }
    check("network usb: unread is unknown") {
        networkUsbState(null) ==
            NetworkUsbState.UNKNOWN &&
            networkUsbState(null) !=
            NetworkUsbState.USB
    }
    check("network usb: noted only present") {
        !networkUsbIsNoted(
            NetworkUsbState.UNKNOWN,
        ) &&
            !networkUsbIsNoted(
                NetworkUsbState.NOT_USB,
            ) &&
            networkUsbIsNoted(
                NetworkUsbState.USB,
            )
    }
    check("network usb: flat word") {
        networkUsbStatusWord(
            NetworkUsbState.UNKNOWN,
        ) == "unknown" &&
            networkUsbStatusWord(
                NetworkUsbState.USB,
            ) == "usb" &&
            networkUsbStatusWord(
                NetworkUsbState.NOT_USB,
            ) == "not usb"
    }
    check("network usb: loop line") {
        networkUsbLoopLine(
            NetworkUsbState.UNKNOWN,
        ) == "" &&
            networkUsbLoopLine(
                NetworkUsbState.NOT_USB,
            ) == "" &&
            networkUsbLoopLine(
                NetworkUsbState.USB,
            ) == " — NETWORK USB"
    }
    check("network usb: initial read") {
        // UNKNOWN until a read lands;
        // the read stands after
        // the network-ethernet
        // read, before
        // first render.
        activity.contains(
            "NetworkUsbState =\n" +
                "        NetworkUsbState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkEthernetRead()\n" +
                    "        // M6 step 962",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkUsbRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network usb: resume, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyNetworkUsbRead()") &&
            !activity.contains(
                "networkUsbReceiver",
            )
    }
    check("network usb: status lines") {
        activity.contains(
            "\"Network usb: \" +",
        ) &&
            activity.contains(
                "networkUsbStatusWord(",
            ) &&
            activity.contains(
                "networkUsbLoopLine(",
            )
    }
    check("network usb: pure, ungated") {
        !model.contains("import android") &&
            !activity.contains(
                "CONNECTIVITY_ACTION",
            ) &&
            activity.contains(
                "TRANSPORT_USB",
            )
    }
    check("network usb: absence no fault") {
        // Absence is the ordinary
        // Wi-Fi state: it must not speak
        // in-world and must not be
        // worded as a fault verdict.
        networkUsbLoopLine(
            networkUsbState(false),
        ) == "" &&
            networkUsbStatusWord(
                networkUsbState(false),
            ) != "fault" &&
            !networkUsbIsNoted(
                networkUsbState(false),
            )
    }
    check("network usb: own words") {
        networkUsbLoopLine(
            NetworkUsbState.USB,
        ) != networkUsbLoopLine(
            NetworkUsbState.NOT_USB,
        ) &&
            networkUsbLoopLine(
                NetworkUsbState.USB,
            ) != " — NETWORK FAULT" &&
            networkUsbStatusWord(
                NetworkUsbState.USB,
            ) != networkUsbStatusWord(
                NetworkUsbState.UNKNOWN,
            )
    }
    networkBluetoothStateChecks(seed)
}
