package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkPrivateDnsState
import app.linkpoint.quest.network.networkPrivateDnsIsNoted
import app.linkpoint.quest.network.networkPrivateDnsLoopLine
import app.linkpoint.quest.network.networkPrivateDnsState
import app.linkpoint.quest.network.networkPrivateDnsStatusWord
import java.io.File

/**
 * ProbeHarness section 1024 (M6 step 970)
 * lives in its own file, like sections
 * 332-1023. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 969 claimed the
 * DNS server count; whether
 * private DNS is active was
 * still unread — nothing called
 * isPrivateDnsActive. Honest
 * shape: only the boolean is
 * read, never the server name;
 * active is a positive note;
 * inactive is ordinary and
 * silent; unread is unknown,
 * never inactive. Fix: read at
 * create, re-read on resume
 * (no receiver), flat status
 * always names it, nothing
 * gated, reading rides step
 * 923's ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-PRIVATE-DNS-STATE.md.
 */
internal fun networkPrivateDnsStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkPrivateDnsState.kt",
    )

    // --- 1024. M6, network private
    // dns state, step 970
    // (docs/M6-NETWORK-PRIVATE-DNS-STATE.md).
    check("network private dns: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-PRIVATE-DNS-STATE.md",
        ).exists()
    }
    check("network private dns: reads classify") {
        networkPrivateDnsState(true) ==
            NetworkPrivateDnsState.ACTIVE &&
            networkPrivateDnsState(false) ==
            NetworkPrivateDnsState.NOT_ACTIVE
    }
    check("network private dns: unread unknown") {
        networkPrivateDnsState(null) ==
            NetworkPrivateDnsState.UNKNOWN &&
            networkPrivateDnsState(null) !=
            NetworkPrivateDnsState.NOT_ACTIVE
    }
    check("network private dns: noted active") {
        !networkPrivateDnsIsNoted(
            NetworkPrivateDnsState.UNKNOWN,
        ) &&
            !networkPrivateDnsIsNoted(
                NetworkPrivateDnsState.NOT_ACTIVE,
            ) &&
            networkPrivateDnsIsNoted(
                NetworkPrivateDnsState.ACTIVE,
            )
    }
    check("network private dns: flat word") {
        networkPrivateDnsStatusWord(
            NetworkPrivateDnsState.UNKNOWN,
        ) == "unknown" &&
            networkPrivateDnsStatusWord(
                NetworkPrivateDnsState.ACTIVE,
            ) == "private dns active" &&
            networkPrivateDnsStatusWord(
                NetworkPrivateDnsState.NOT_ACTIVE,
            ) == "private dns off"
    }
    check("network private dns: loop line") {
        networkPrivateDnsLoopLine(
            NetworkPrivateDnsState.UNKNOWN,
        ) == "" &&
            networkPrivateDnsLoopLine(
                NetworkPrivateDnsState.NOT_ACTIVE,
            ) == "" &&
            networkPrivateDnsLoopLine(
                NetworkPrivateDnsState.ACTIVE,
            ) == " — NETWORK PRIVATE DNS"
    }
    check("network private dns: initial read") {
        activity.contains(
            "NetworkPrivateDnsState =\n" +
                "        NetworkPrivateDnsState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkDnsRead()\n" +
                    "        // M6 step 970",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkPrivateDnsRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network private dns: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyNetworkPrivateDnsRead()",
        ) &&
            !activity.contains(
                "networkPrivateDnsReceiver",
            )
    }
    check("network private dns: status lines") {
        activity.contains(
            "\"Network private dns: \" +",
        ) &&
            activity.contains(
                "networkPrivateDnsStatusWord(",
            ) &&
            activity.contains(
                "networkPrivateDnsLoopLine(",
            )
    }
    check("network private dns: pure, bool only") {
        !model.contains("import android") &&
            activity.contains(
                "isPrivateDnsActive",
            ) &&
            !activity.contains(
                "privateDnsServerName",
            )
    }
    check("network private dns: off no fault") {
        networkPrivateDnsLoopLine(
            networkPrivateDnsState(false),
        ) == "" &&
            networkPrivateDnsStatusWord(
                networkPrivateDnsState(false),
            ) != "fault" &&
            !networkPrivateDnsIsNoted(
                networkPrivateDnsState(false),
            )
    }
    check("network private dns: own words") {
        networkPrivateDnsLoopLine(
            NetworkPrivateDnsState.ACTIVE,
        ) != networkPrivateDnsLoopLine(
            NetworkPrivateDnsState.NOT_ACTIVE,
        ) &&
            networkPrivateDnsLoopLine(
                NetworkPrivateDnsState.ACTIVE,
            ) != " — NETWORK FAULT" &&
            networkPrivateDnsStatusWord(
                NetworkPrivateDnsState.ACTIVE,
            ) != networkPrivateDnsStatusWord(
                NetworkPrivateDnsState.UNKNOWN,
            )
    }
    networkHttpProxyStateChecks(seed)
}
