package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkNat64State
import app.linkpoint.quest.network.networkNat64IsNoted
import app.linkpoint.quest.network.networkNat64LoopLine
import app.linkpoint.quest.network.networkNat64State
import app.linkpoint.quest.network.networkNat64StatusWord
import java.io.File

/**
 * ProbeHarness section 1028 (M6 step 974)
 * lives in its own file, like sections
 * 332-1027. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 968-973 read
 * LinkProperties field by
 * field; the NAT64 prefix was
 * still unread — nothing called
 * getNat64Prefix. Honest
 * shape: only presence is
 * read, never the prefix;
 * present earns a positive
 * note; absent is ordinary and
 * silent; unread is unknown,
 * never absent. Fix: read at
 * create, re-read on resume
 * (no receiver), flat status
 * always names it, nothing
 * gated, reading rides step
 * 923's ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-NAT64-STATE.md.
 */
internal fun networkNat64StateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkNat64State.kt",
    )

    // --- 1028. M6, network NAT64
    // state, step 974
    // (docs/M6-NETWORK-NAT64-STATE.md).
    check("network nat64: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-NAT64-STATE.md",
        ).exists()
    }
    check("network nat64: reads classify") {
        networkNat64State(true) ==
            NetworkNat64State.PRESENT &&
            networkNat64State(false) ==
            NetworkNat64State.ABSENT
    }
    check("network nat64: unread unknown") {
        networkNat64State(null) ==
            NetworkNat64State.UNKNOWN &&
            networkNat64State(null) !=
            NetworkNat64State.ABSENT
    }
    check("network nat64: noted present") {
        !networkNat64IsNoted(
            NetworkNat64State.UNKNOWN,
        ) &&
            networkNat64IsNoted(
                NetworkNat64State.PRESENT,
            ) &&
            !networkNat64IsNoted(
                NetworkNat64State.ABSENT,
            )
    }
    check("network nat64: flat word") {
        networkNat64StatusWord(
            NetworkNat64State.UNKNOWN,
        ) == "unknown" &&
            networkNat64StatusWord(
                NetworkNat64State.PRESENT,
            ) == "nat64 prefix present" &&
            networkNat64StatusWord(
                NetworkNat64State.ABSENT,
            ) == "no nat64 prefix"
    }
    check("network nat64: loop line") {
        networkNat64LoopLine(
            NetworkNat64State.UNKNOWN,
        ) == "" &&
            networkNat64LoopLine(
                NetworkNat64State.PRESENT,
            ) == " — NETWORK NAT64" &&
            networkNat64LoopLine(
                NetworkNat64State.ABSENT,
            ) == ""
    }
    check("network nat64: initial read") {
        activity.contains(
            "NetworkNat64State =\n" +
                "        NetworkNat64State.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkLinkAddressRead()\n" +
                    "        // M6 step 974",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkNat64Read()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network nat64: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyNetworkNat64Read()",
        ) &&
            !activity.contains(
                "networkNat64Receiver",
            )
    }
    check("network nat64: status lines") {
        activity.contains(
            "\"Network nat64: \" +",
        ) &&
            activity.contains(
                "networkNat64StatusWord(",
            ) &&
            activity.contains(
                "networkNat64LoopLine(",
            )
    }
    check("network nat64: pure, presence only") {
        !model.contains("import android") &&
            activity.contains(
                "props.nat64Prefix != null",
            ) &&
            !activity.contains(
                "nat64Prefix.address",
            ) &&
            !activity.contains(
                "nat64Prefix.prefixLength",
            )
    }
    check("network nat64: absent no fault") {
        networkNat64LoopLine(
            networkNat64State(false),
        ) == "" &&
            networkNat64StatusWord(
                networkNat64State(false),
            ) != "fault" &&
            !networkNat64IsNoted(
                networkNat64State(false),
            )
    }
    check("network nat64: own words") {
        networkNat64LoopLine(
            NetworkNat64State.PRESENT,
        ) != networkNat64LoopLine(
            NetworkNat64State.ABSENT,
        ) &&
            networkNat64LoopLine(
                NetworkNat64State.PRESENT,
            ) != " — NETWORK FAULT" &&
            networkNat64StatusWord(
                NetworkNat64State.PRESENT,
            ) != networkNat64StatusWord(
                NetworkNat64State.UNKNOWN,
            )
    }
    networkDhcpServerStateChecks(seed)
}
