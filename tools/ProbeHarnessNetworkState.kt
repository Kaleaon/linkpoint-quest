package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NETWORK_OFFLINE_LOGIN_MESSAGE
import app.linkpoint.quest.network.NetworkAvailability
import app.linkpoint.quest.network.networkAvailability
import app.linkpoint.quest.network.networkLoginAllowed
import app.linkpoint.quest.network.networkLoopLine
import app.linkpoint.quest.network.networkStatusWord
import java.io.File

/**
 * ProbeHarness section 977 (M6 step 923)
 * lives in its own file, like sections
 * 332-976. UNVERIFIED-ON-DEVICE.
 *
 * Survey: nothing read
 * ConnectivityManager and the manifest
 * deliberately left
 * ACCESS_NETWORK_STATE undeclared
 * until a consumer existed — Wi-Fi
 * off or a captive portal gave no
 * word of it, login hung to the HTTP
 * timeout, and a mid-session drop
 * froze the world silently. Fix: pure
 * four-state decision (UNKNOWN /
 * OFFLINE / UNVALIDATED / ONLINE),
 * default-network callback on the
 * main looper, known-offline login
 * refused at once, unvalidated never
 * gated (LAN OpenSim), circuit never
 * torn down on a drop. Shell-owned,
 * no SEAM, no wire. Docs:
 * docs/M6-NETWORK-STATE.md.
 */
internal fun networkStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val manifest = read(
        "app/src/main/AndroidManifest.xml",
    )

    // --- 977. M6, network state,
    // step 923 (docs/M6-NETWORK-STATE.md).
    check("network state: doc exists") {
        File(seed, "docs/M6-NETWORK-STATE.md")
            .exists()
    }
    check("network state: four states stay distinct") {
        networkAvailability(
            hasDefaultNetwork = false,
            validated = false,
        ) == NetworkAvailability.OFFLINE &&
            // A stale validated word never
            // resurrects a lost network.
            networkAvailability(
                hasDefaultNetwork = false,
                validated = true,
            ) == NetworkAvailability.OFFLINE &&
            networkAvailability(
                hasDefaultNetwork = true,
                validated = false,
            ) == NetworkAvailability.UNVALIDATED &&
            networkAvailability(
                hasDefaultNetwork = true,
                validated = true,
            ) == NetworkAvailability.ONLINE
    }
    check("network state: only known offline gates login") {
        !networkLoginAllowed(
            NetworkAvailability.OFFLINE,
        ) &&
            // LAN OpenSim: unvalidated
            // still attempts.
            networkLoginAllowed(
                NetworkAvailability.UNVALIDATED,
            ) &&
            // Read never landed: attempt,
            // never refuse on a guess.
            networkLoginAllowed(
                NetworkAvailability.UNKNOWN,
            ) &&
            networkLoginAllowed(
                NetworkAvailability.ONLINE,
            ) &&
            NETWORK_OFFLINE_LOGIN_MESSAGE
                .contains("No network")
    }
    check("network state: status words name every state") {
        networkStatusWord(
            NetworkAvailability.UNKNOWN,
        ) == "unknown" &&
            networkStatusWord(
                NetworkAvailability.OFFLINE,
            ) == "offline" &&
            networkStatusWord(
                NetworkAvailability.UNVALIDATED,
            ).contains("unvalidated") &&
            networkStatusWord(
                NetworkAvailability.ONLINE,
            ) == "online"
    }
    check("network state: loop line only when it explains a freeze") {
        networkLoopLine(
            NetworkAvailability.OFFLINE,
        ) == " — NO NETWORK" &&
            networkLoopLine(
                NetworkAvailability.UNVALIDATED,
            ) == " — NETWORK UNVALIDATED" &&
            networkLoopLine(
                NetworkAvailability.ONLINE,
            ) == "" &&
            networkLoopLine(
                NetworkAvailability.UNKNOWN,
            ) == ""
    }
    check("network state: permission declared once") {
        manifest.split(
            "android:name=\"android.permission." +
                "ACCESS_NETWORK_STATE\"",
        ).size - 1 == 1 &&
            manifest.contains(
                "docs/M6-NETWORK-STATE.md",
            )
    }
    check("network state: callback on main looper, read at create") {
        activity.contains(
            "registerDefaultNetworkCallback(",
        ) &&
            activity.contains(
                "Handler(Looper.getMainLooper())",
            ) &&
            // Steps 925-956's battery,
            // thermal and power-save
            // registers, the storage read,
            // the device-idle,
            // airplane-mode and data-saver
            // registers and the
            // background-restricted and
            // app-standby-bucket reads and
            // the interactive, keyguard,
            // DND, ringer-mode, Wi-Fi and
            // microphone-mute
            // registers, the audio-mode
            // read, the Bluetooth SCO
            // register, the
            // speakerphone register,
            // the Bluetooth A2DP read,
            // the stream-mute read,
            // the metered-network read,
            // the VPN read, the
            // captive-portal read, the
            // network-suspended read,
            // the network-congested read,
            // the network-restricted read,
            // the network-trusted read
            // and the network-foreground
            // read stand between the
            // network
            // register and the first
            // render.
            activity.contains(
                "registerNetworkCallback()\n",
            ) &&
            activity.contains(
                "applyNetworkTemporarilyNotMeteredRead()\n" +
                    "        renderStatus()",
            ) &&
            activity.contains(
                "NET_CAPABILITY_VALIDATED",
            ) &&
            activity.contains("cm.activeNetwork")
    }
    check("network state: refused registration leaves unknown") {
        activity.contains(
            "private var networkState: " +
                "NetworkAvailability =\n" +
                "        NetworkAvailability.UNKNOWN",
        ) &&
            activity.contains(
                "} catch (t: Throwable) {\n" +
                    "            networkCallback = null",
            ) &&
            activity.contains(
                "unregisterNetworkCallback()",
            )
    }
    check("network state: lost re-reads, never assumes offline") {
        activity.contains(
            "override fun onLost(network: Network) {",
        ) &&
            activity.contains(
                "applyNetworkState(readNetworkState())",
            ) &&
            activity.contains(
                "override fun onUnavailable() {",
            ) &&
            activity.contains(
                "override fun onCapabilitiesChanged(",
            )
    }
    check("network state: login gate clears secrets, circuit untouched") {
        activity.contains(
            "if (!networkLoginAllowed(networkState)) {",
        ) &&
            activity.contains(
                "NETWORK_OFFLINE_LOGIN_MESSAGE",
            ) &&
            // The gate stands inside
            // onLoginClicked, before its
            // login thread starts, and the
            // secrets clear on the refusal.
            activity.substringAfter(
                "private fun onLoginClicked() {",
            ).let { login ->
                login.indexOf(
                    "networkLoginAllowed(networkState)",
                ) in 0 until
                    login.indexOf("Thread {") &&
                    login.contains(
                        "passwordField.setText(\"\")",
                    )
            }
    }
    check("network state: status lines carry the state") {
        activity.contains(
            "\"Network: \" +",
        ) &&
            activity.contains(
                "networkStatusWord(networkState)",
            ) &&
            activity.contains(
                "networkLoopLine(networkState) +",
            )
    }
    volumeStreamChecks(seed)
}
