package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkInterfaceNameState
import app.linkpoint.quest.network.networkInterfaceNameIsNoted
import app.linkpoint.quest.network.networkInterfaceNameLoopLine
import app.linkpoint.quest.network.networkInterfaceNameState
import app.linkpoint.quest.network.networkInterfaceNameStatusWord
import java.io.File

/**
 * ProbeHarness section 1030 (M6 step 976)
 * lives in its own file, like sections
 * 332-1029. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 968-975 read
 * LinkProperties field by
 * field; the interface name
 * was still unread — nothing
 * read interfaceName. Honest
 * shape: only presence is
 * read, never the name;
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
 * Docs: docs/M6-NETWORK-INTERFACE-NAME-STATE.md.
 */
internal fun networkInterfaceNameStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkInterfaceNameState.kt",
    )

    // --- 1030. M6, network interface
    // name state, step 976
    // (docs/M6-NETWORK-INTERFACE-NAME-STATE.md).
    check("network interface name: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-INTERFACE-NAME-STATE.md",
        ).exists()
    }
    check("network interface name: reads classify") {
        networkInterfaceNameState(true) ==
            NetworkInterfaceNameState.PRESENT &&
            networkInterfaceNameState(false) ==
            NetworkInterfaceNameState.ABSENT
    }
    check("network interface name: unread unknown") {
        networkInterfaceNameState(null) ==
            NetworkInterfaceNameState.UNKNOWN &&
            networkInterfaceNameState(null) !=
            NetworkInterfaceNameState.ABSENT
    }
    check("network interface name: noted never") {
        !networkInterfaceNameIsNoted(
            NetworkInterfaceNameState.UNKNOWN,
        ) &&
            !networkInterfaceNameIsNoted(
                NetworkInterfaceNameState.PRESENT,
            ) &&
            !networkInterfaceNameIsNoted(
                NetworkInterfaceNameState.ABSENT,
            )
    }
    check("network interface name: flat word") {
        networkInterfaceNameStatusWord(
            NetworkInterfaceNameState.UNKNOWN,
        ) == "unknown" &&
            networkInterfaceNameStatusWord(
                NetworkInterfaceNameState.PRESENT,
            ) == "interface present" &&
            networkInterfaceNameStatusWord(
                NetworkInterfaceNameState.ABSENT,
            ) == "no interface"
    }
    check("network interface name: loop line") {
        networkInterfaceNameLoopLine(
            NetworkInterfaceNameState.UNKNOWN,
        ) == "" &&
            networkInterfaceNameLoopLine(
                NetworkInterfaceNameState.PRESENT,
            ) == "" &&
            networkInterfaceNameLoopLine(
                NetworkInterfaceNameState.ABSENT,
            ) == ""
    }
    check("network interface name: initial read") {
        activity.contains(
            "NetworkInterfaceNameState =\n" +
                "        NetworkInterfaceNameState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkDhcpServerRead()\n" +
                    "        // M6 step 976",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkInterfaceNameRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network interface name: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyNetworkInterfaceNameRead()",
        ) &&
            !activity.contains(
                "networkInterfaceNameReceiver",
            )
    }
    check("network interface name: status lines") {
        activity.contains(
            "\"Network interface: \" +",
        ) &&
            activity.contains(
                "networkInterfaceNameStatusWord(",
            ) &&
            activity.contains(
                "networkInterfaceNameLoopLine(",
            )
    }
    check("network interface name: pure, presence only") {
        !model.contains("import android") &&
            activity.contains(
                "props.interfaceName != null",
            ) &&
            !activity.contains(
                "interfaceName.isNotBlank",
            ) &&
            !activity.contains(
                "interfaceName.length",
            )
    }
    check("network interface name: absent no fault") {
        networkInterfaceNameLoopLine(
            networkInterfaceNameState(false),
        ) == "" &&
            networkInterfaceNameStatusWord(
                networkInterfaceNameState(false),
            ) != "fault" &&
            !networkInterfaceNameIsNoted(
                networkInterfaceNameState(false),
            )
    }
    check("network interface name: own words") {
        networkInterfaceNameStatusWord(
            NetworkInterfaceNameState.PRESENT,
        ) != networkInterfaceNameStatusWord(
            NetworkInterfaceNameState.ABSENT,
        ) &&
            networkInterfaceNameLoopLine(
                NetworkInterfaceNameState.PRESENT,
            ) != " — NETWORK FAULT" &&
            networkInterfaceNameStatusWord(
                NetworkInterfaceNameState.PRESENT,
            ) != networkInterfaceNameStatusWord(
                NetworkInterfaceNameState.UNKNOWN,
            )
    }
    networkDomainsStateChecks(seed)
}
