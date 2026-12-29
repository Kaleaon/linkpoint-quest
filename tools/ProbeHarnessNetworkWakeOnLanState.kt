package app.linkpoint.quest.tools

import app.linkpoint.quest.network.NetworkWakeOnLanState
import app.linkpoint.quest.network.networkWakeOnLanIsNoted
import app.linkpoint.quest.network.networkWakeOnLanLoopLine
import app.linkpoint.quest.network.networkWakeOnLanState
import app.linkpoint.quest.network.networkWakeOnLanStatusWord
import java.io.File

/**
 * ProbeHarness section 1032 (M6 step 978)
 * lives in its own file, like sections
 * 332-1031. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 968-977 read
 * LinkProperties field by
 * field; wake-on-LAN support
 * was still unread — nothing
 * read isWakeOnLanSupported.
 * Honest shape: only the
 * boolean is read, guarded to
 * API 30+ (minSdk 29 reads
 * unknown); supported and
 * unsupported are both
 * ordinary and silent; unread
 * is unknown, never
 * unsupported.
 * Fix: read at create, re-read
 * on resume (no receiver),
 * flat status always names
 * it, nothing gated, reading
 * rides step 923's
 * ACCESS_NETWORK_STATE.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-NETWORK-WAKE-ON-LAN-STATE.md.
 */
internal fun networkWakeOnLanStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/network/NetworkWakeOnLanState.kt",
    )

    // --- 1032. M6, network wake-on-LAN
    // state, step 978
    // (docs/M6-NETWORK-WAKE-ON-LAN-STATE.md).
    check("network wake on lan: doc exists") {
        File(
            seed,
            "docs/M6-NETWORK-WAKE-ON-LAN-STATE.md",
        ).exists()
    }
    check("network wake on lan: reads classify") {
        networkWakeOnLanState(true) ==
            NetworkWakeOnLanState.SUPPORTED &&
            networkWakeOnLanState(false) ==
            NetworkWakeOnLanState.UNSUPPORTED
    }
    check("network wake on lan: unread unknown") {
        networkWakeOnLanState(null) ==
            NetworkWakeOnLanState.UNKNOWN &&
            networkWakeOnLanState(null) !=
            NetworkWakeOnLanState.UNSUPPORTED
    }
    check("network wake on lan: noted never") {
        !networkWakeOnLanIsNoted(
            NetworkWakeOnLanState.UNKNOWN,
        ) &&
            !networkWakeOnLanIsNoted(
                NetworkWakeOnLanState.SUPPORTED,
            ) &&
            !networkWakeOnLanIsNoted(
                NetworkWakeOnLanState.UNSUPPORTED,
            )
    }
    check("network wake on lan: flat word") {
        networkWakeOnLanStatusWord(
            NetworkWakeOnLanState.UNKNOWN,
        ) == "unknown" &&
            networkWakeOnLanStatusWord(
                NetworkWakeOnLanState.SUPPORTED,
            ) == "wake supported" &&
            networkWakeOnLanStatusWord(
                NetworkWakeOnLanState.UNSUPPORTED,
            ) == "wake unsupported"
    }
    check("network wake on lan: loop line") {
        networkWakeOnLanLoopLine(
            NetworkWakeOnLanState.UNKNOWN,
        ) == "" &&
            networkWakeOnLanLoopLine(
                NetworkWakeOnLanState.SUPPORTED,
            ) == "" &&
            networkWakeOnLanLoopLine(
                NetworkWakeOnLanState.UNSUPPORTED,
            ) == ""
    }
    check("network wake on lan: initial read") {
        activity.contains(
            "NetworkWakeOnLanState =\n" +
                "        NetworkWakeOnLanState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyNetworkDomainsRead()\n" +
                    "        // M6 step 978",
            ).let { tail ->
                tail.indexOf(
                    "applyNetworkWakeOnLanRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("network wake on lan: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyNetworkWakeOnLanRead()",
        ) &&
            !activity.contains(
                "networkWakeOnLanReceiver",
            )
    }
    check("network wake on lan: status lines") {
        activity.contains(
            "\"Network wake on lan: \" +",
        ) &&
            activity.contains(
                "networkWakeOnLanStatusWord(",
            ) &&
            activity.contains(
                "networkWakeOnLanLoopLine(",
            )
    }
    check("network wake on lan: pure, api guard") {
        !model.contains("import android") &&
            activity.contains(
                "props.isWakeOnLanSupported",
            ) &&
            activity.contains(
                "Build.VERSION.SDK_INT >= 30",
            )
    }
    check("network wake on lan: unsupported no fault") {
        networkWakeOnLanLoopLine(
            networkWakeOnLanState(false),
        ) == "" &&
            networkWakeOnLanStatusWord(
                networkWakeOnLanState(false),
            ) != "fault" &&
            !networkWakeOnLanIsNoted(
                networkWakeOnLanState(false),
            )
    }
    check("network wake on lan: own words") {
        networkWakeOnLanStatusWord(
            NetworkWakeOnLanState.SUPPORTED,
        ) != networkWakeOnLanStatusWord(
            NetworkWakeOnLanState.UNSUPPORTED,
        ) &&
            networkWakeOnLanLoopLine(
                NetworkWakeOnLanState.SUPPORTED,
            ) != " — NETWORK FAULT" &&
            networkWakeOnLanStatusWord(
                NetworkWakeOnLanState.SUPPORTED,
            ) != networkWakeOnLanStatusWord(
                NetworkWakeOnLanState.UNKNOWN,
            )
    }
    networkDefaultActiveStateChecks(seed)
}
