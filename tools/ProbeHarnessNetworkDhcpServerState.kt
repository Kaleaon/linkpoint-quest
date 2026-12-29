package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkDhcpServerState
import app.linkpoint.quest.network.networkDhcpServerIsNoted
import app.linkpoint.quest.network.networkDhcpServerLoopLine
import app.linkpoint.quest.network.networkDhcpServerState
import app.linkpoint.quest.network.networkDhcpServerStatusWord
import java.io.File

/**
 * ProbeHarness section 1029 (M6 step 975)
 * lives in its own file, like sections
 * 332-1028. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 968-974 read
 * LinkProperties field by
 * field; the DHCP server was
 * still unread — nothing read
 * dhcpServerAddress. Honest
 * shape: only presence is
 * read, never the address;
 * present and absent are both
 * ordinary and silent; unread
 * is unknown, never absent.
 * Fix: read at create, re-read
 * on resume (no receiver),
 * flat status always names
 * it, nothing gated, reading
 * rides step 923's
 * ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-DHCP-SERVER-STATE.md.
 */
internal fun networkDhcpServerStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkDhcpServerState.kt",
    )

    // --- 1029. M6, network DHCP
    // server state, step 975
    // (docs/M6-NETWORK-DHCP-SERVER-STATE.md).
    check("network dhcp server: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-DHCP-SERVER-STATE.md",
        ).exists()
    }
    check("network dhcp server: reads classify") {
        networkDhcpServerState(true) ==
            NetworkDhcpServerState.PRESENT &&
            networkDhcpServerState(false) ==
            NetworkDhcpServerState.ABSENT
    }
    check("network dhcp server: unread unknown") {
        networkDhcpServerState(null) ==
            NetworkDhcpServerState.UNKNOWN &&
            networkDhcpServerState(null) !=
            NetworkDhcpServerState.ABSENT
    }
    check("network dhcp server: noted never") {
        !networkDhcpServerIsNoted(
            NetworkDhcpServerState.UNKNOWN,
        ) &&
            !networkDhcpServerIsNoted(
                NetworkDhcpServerState.PRESENT,
            ) &&
            !networkDhcpServerIsNoted(
                NetworkDhcpServerState.ABSENT,
            )
    }
    check("network dhcp server: flat word") {
        networkDhcpServerStatusWord(
            NetworkDhcpServerState.UNKNOWN,
        ) == "unknown" &&
            networkDhcpServerStatusWord(
                NetworkDhcpServerState.PRESENT,
            ) == "dhcp server present" &&
            networkDhcpServerStatusWord(
                NetworkDhcpServerState.ABSENT,
            ) == "no dhcp server"
    }
    check("network dhcp server: loop line") {
        networkDhcpServerLoopLine(
            NetworkDhcpServerState.UNKNOWN,
        ) == "" &&
            networkDhcpServerLoopLine(
                NetworkDhcpServerState.PRESENT,
            ) == "" &&
            networkDhcpServerLoopLine(
                NetworkDhcpServerState.ABSENT,
            ) == ""
    }
    check("network dhcp server: initial read") {
        activity.contains(
            "NetworkDhcpServerState =\n" +
                "        NetworkDhcpServerState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkNat64Read()\n" +
                    "        // M6 step 975",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkDhcpServerRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network dhcp server: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyNetworkDhcpServerRead()",
        ) &&
            !activity.contains(
                "networkDhcpServerReceiver",
            )
    }
    check("network dhcp server: status lines") {
        activity.contains(
            "\"Network dhcp server: \" +",
        ) &&
            activity.contains(
                "networkDhcpServerStatusWord(",
            ) &&
            activity.contains(
                "networkDhcpServerLoopLine(",
            )
    }
    check("network dhcp server: pure, presence only") {
        !model.contains("import android") &&
            activity.contains(
                "props.dhcpServerAddress != null",
            ) &&
            !activity.contains(
                "dhcpServerAddress.hostAddress",
            ) &&
            !activity.contains(
                "dhcpServerAddress.address",
            )
    }
    check("network dhcp server: absent no fault") {
        networkDhcpServerLoopLine(
            networkDhcpServerState(false),
        ) == "" &&
            networkDhcpServerStatusWord(
                networkDhcpServerState(false),
            ) != "fault" &&
            !networkDhcpServerIsNoted(
                networkDhcpServerState(false),
            )
    }
    check("network dhcp server: own words") {
        networkDhcpServerStatusWord(
            NetworkDhcpServerState.PRESENT,
        ) != networkDhcpServerStatusWord(
            NetworkDhcpServerState.ABSENT,
        ) &&
            networkDhcpServerLoopLine(
                NetworkDhcpServerState.PRESENT,
            ) != " — NETWORK FAULT" &&
            networkDhcpServerStatusWord(
                NetworkDhcpServerState.PRESENT,
            ) != networkDhcpServerStatusWord(
                NetworkDhcpServerState.UNKNOWN,
            )
    }
    networkInterfaceNameStateChecks(seed)
}
