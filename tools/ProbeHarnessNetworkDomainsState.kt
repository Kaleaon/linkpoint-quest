package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkDomainsState
import app.linkpoint.quest.network.networkDomainsIsNoted
import app.linkpoint.quest.network.networkDomainsLoopLine
import app.linkpoint.quest.network.networkDomainsState
import app.linkpoint.quest.network.networkDomainsStatusWord
import java.io.File

/**
 * ProbeHarness section 1031 (M6 step 977)
 * lives in its own file, like sections
 * 332-1030. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 968-976 read
 * LinkProperties field by
 * field; the search domains
 * were still unread — nothing
 * read domains. Honest
 * shape: only presence is
 * read, never the domains
 * string; present and absent
 * are both ordinary and
 * silent; unread is unknown,
 * never absent.
 * Fix: read at create, re-read
 * on resume (no receiver),
 * flat status always names
 * it, nothing gated, reading
 * rides step 923's
 * ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-DOMAINS-STATE.md.
 */
internal fun networkDomainsStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkDomainsState.kt",
    )

    // --- 1031. M6, network domains
    // state, step 977
    // (docs/M6-NETWORK-DOMAINS-STATE.md).
    check("network domains: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-DOMAINS-STATE.md",
        ).exists()
    }
    check("network domains: reads classify") {
        networkDomainsState(true) ==
            NetworkDomainsState.PRESENT &&
            networkDomainsState(false) ==
            NetworkDomainsState.ABSENT
    }
    check("network domains: unread unknown") {
        networkDomainsState(null) ==
            NetworkDomainsState.UNKNOWN &&
            networkDomainsState(null) !=
            NetworkDomainsState.ABSENT
    }
    check("network domains: noted never") {
        !networkDomainsIsNoted(
            NetworkDomainsState.UNKNOWN,
        ) &&
            !networkDomainsIsNoted(
                NetworkDomainsState.PRESENT,
            ) &&
            !networkDomainsIsNoted(
                NetworkDomainsState.ABSENT,
            )
    }
    check("network domains: flat word") {
        networkDomainsStatusWord(
            NetworkDomainsState.UNKNOWN,
        ) == "unknown" &&
            networkDomainsStatusWord(
                NetworkDomainsState.PRESENT,
            ) == "domains present" &&
            networkDomainsStatusWord(
                NetworkDomainsState.ABSENT,
            ) == "no domains"
    }
    check("network domains: loop line") {
        networkDomainsLoopLine(
            NetworkDomainsState.UNKNOWN,
        ) == "" &&
            networkDomainsLoopLine(
                NetworkDomainsState.PRESENT,
            ) == "" &&
            networkDomainsLoopLine(
                NetworkDomainsState.ABSENT,
            ) == ""
    }
    check("network domains: initial read") {
        activity.contains(
            "NetworkDomainsState =\n" +
                "        NetworkDomainsState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkInterfaceNameRead()\n" +
                    "        // M6 step 977",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkDomainsRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network domains: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyNetworkDomainsRead()",
        ) &&
            !activity.contains(
                "networkDomainsReceiver",
            )
    }
    check("network domains: status lines") {
        activity.contains(
            "\"Network domains: \" +",
        ) &&
            activity.contains(
                "networkDomainsStatusWord(",
            ) &&
            activity.contains(
                "networkDomainsLoopLine(",
            )
    }
    check("network domains: pure, presence only") {
        !model.contains("import android") &&
            activity.contains(
                "props.domains != null",
            ) &&
            !activity.contains(
                "domains.isNotBlank",
            ) &&
            !activity.contains(
                "domains.length",
            )
    }
    check("network domains: absent no fault") {
        networkDomainsLoopLine(
            networkDomainsState(false),
        ) == "" &&
            networkDomainsStatusWord(
                networkDomainsState(false),
            ) != "fault" &&
            !networkDomainsIsNoted(
                networkDomainsState(false),
            )
    }
    check("network domains: own words") {
        networkDomainsStatusWord(
            NetworkDomainsState.PRESENT,
        ) != networkDomainsStatusWord(
            NetworkDomainsState.ABSENT,
        ) &&
            networkDomainsLoopLine(
                NetworkDomainsState.PRESENT,
            ) != " — NETWORK FAULT" &&
            networkDomainsStatusWord(
                NetworkDomainsState.PRESENT,
            ) != networkDomainsStatusWord(
                NetworkDomainsState.UNKNOWN,
            )
    }
    networkWakeOnLanStateChecks(seed)
}
