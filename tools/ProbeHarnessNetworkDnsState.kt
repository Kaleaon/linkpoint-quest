package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkDnsState
import app.linkpoint.quest.network.networkDnsIsWarning
import app.linkpoint.quest.network.networkDnsLoopLine
import app.linkpoint.quest.network.networkDnsState
import app.linkpoint.quest.network.networkDnsStatusWord
import java.io.File

/**
 * ProbeHarness section 1023 (M6 step 969)
 * lives in its own file, like sections
 * 332-1022. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 968 claimed the
 * link MTU off LinkProperties;
 * its DNS server list was still
 * unread — nothing called
 * getDnsServers. An empty list
 * names a login failure the
 * estimates miss. Honest shape:
 * only the count is read, never
 * an address; ordinary is silent;
 * only empty speaks in-world;
 * unread is unknown, never
 * no-DNS. Fix: read at create,
 * re-read on resume (no
 * receiver), flat status always
 * names it, nothing gated,
 * reading rides step 923's
 * ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-DNS-STATE.md.
 */
internal fun networkDnsStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkDnsState.kt",
    )

    // --- 1023. M6, network dns
    // state, step 969
    // (docs/M6-NETWORK-DNS-STATE.md).
    check("network dns: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-DNS-STATE.md",
        ).exists()
    }
    check("network dns: reads classify") {
        networkDnsState(0) ==
            NetworkDnsState.NO_DNS &&
            networkDnsState(1) ==
            NetworkDnsState.HAS_DNS &&
            networkDnsState(4) ==
            NetworkDnsState.HAS_DNS
    }
    check("network dns: unread is unknown") {
        networkDnsState(null) ==
            NetworkDnsState.UNKNOWN &&
            networkDnsState(-1) ==
            NetworkDnsState.UNKNOWN &&
            networkDnsState(null) !=
            NetworkDnsState.NO_DNS
    }
    check("network dns: warns only empty") {
        !networkDnsIsWarning(
            NetworkDnsState.UNKNOWN,
        ) &&
            !networkDnsIsWarning(
                NetworkDnsState.HAS_DNS,
            ) &&
            networkDnsIsWarning(
                NetworkDnsState.NO_DNS,
            )
    }
    check("network dns: flat word") {
        networkDnsStatusWord(
            NetworkDnsState.UNKNOWN,
        ) == "unknown" &&
            networkDnsStatusWord(
                NetworkDnsState.NO_DNS,
            ) == "no dns" &&
            networkDnsStatusWord(
                NetworkDnsState.HAS_DNS,
            ) == "dns ok"
    }
    check("network dns: loop line") {
        networkDnsLoopLine(
            NetworkDnsState.UNKNOWN,
        ) == "" &&
            networkDnsLoopLine(
                NetworkDnsState.HAS_DNS,
            ) == "" &&
            networkDnsLoopLine(
                NetworkDnsState.NO_DNS,
            ) == " — NETWORK NO DNS"
    }
    check("network dns: initial read") {
        activity.contains(
            "NetworkDnsState =\n" +
                "        NetworkDnsState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkMtuRead()\n" +
                    "        // M6 step 969",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkDnsRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network dns: resume, no receiver") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains("applyNetworkDnsRead()") &&
            !activity.contains(
                "networkDnsReceiver",
            )
    }
    check("network dns: status lines") {
        activity.contains(
            "\"Network dns: \" +",
        ) &&
            activity.contains(
                "networkDnsStatusWord(",
            ) &&
            activity.contains(
                "networkDnsLoopLine(",
            )
    }
    check("network dns: pure, count only") {
        !model.contains("import android") &&
            activity.contains(
                "dnsServers?.size",
            ) &&
            !activity.contains(
                "dnsServers[",
            )
    }
    check("network dns: adequate no fault") {
        networkDnsLoopLine(
            networkDnsState(2),
        ) == "" &&
            networkDnsStatusWord(
                networkDnsState(2),
            ) != "fault" &&
            !networkDnsIsWarning(
                networkDnsState(2),
            )
    }
    check("network dns: own words") {
        networkDnsLoopLine(
            NetworkDnsState.NO_DNS,
        ) != networkDnsLoopLine(
            NetworkDnsState.HAS_DNS,
        ) &&
            networkDnsLoopLine(
                NetworkDnsState.NO_DNS,
            ) != " — NETWORK FAULT" &&
            networkDnsStatusWord(
                NetworkDnsState.NO_DNS,
            ) != networkDnsStatusWord(
                NetworkDnsState.UNKNOWN,
            )
    }
    networkPrivateDnsStateChecks(seed)
}
