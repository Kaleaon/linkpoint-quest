package app.linkpoint.quest.tools

import app.linkpoint.quest.login.LoginRegionFacts
import app.linkpoint.quest.session.RegionFacts
import app.linkpoint.quest.xr.parseDottedIpv4OrNull
import app.linkpoint.quest.xr.parseTeleportFinish
import java.io.File

/**
 * ProbeHarness section 640 (M6 step 586)
 * lives in its own file, like sections
 * 332-639. UNVERIFIED-ON-DEVICE.
 *
 * Survey: simulator destinations. The grid
 * names a simulator by dotted IPv4 (login
 * `sim_ip`, TeleportFinish string `SimIP`;
 * its binary form is four bytes), but the
 * string stood unchecked at both shell
 * gates and the login port with it, while
 * the dial resolves whatever it is handed
 * (hostnames, "127.1", octal
 * "0177.0.0.1", a bare integer). Canonical
 * dotted IPv4 or refused now, login port
 * a real UDP port. Safe, left: trunk-core
 * login parse (vendored, SEAM — the shell
 * gate is RegionFacts.fromLogin),
 * CrossedRegion ip (trunk binary decode),
 * seed capability URLs (capability route).
 * Shell-owned, no SEAM.
 * Docs: docs/M6-SIM-IP-CANONICAL.md.
 */
internal fun simIpCanonicalChecks(seed: File) {
    // --- 640. M6, simulator IP canonical
    // form, step 586
    // (docs/M6-SIM-IP-CANONICAL.md).
    val agent = "aaaaaaaa-1111-2222-3333-444444444444"
    val session = "bbbbbbbb-5555-6666-7777-888888888888"
    fun facts(simIp: String, simPort: Int = 9000) =
        LoginRegionFacts(
            simIp = simIp,
            simPort = simPort,
            circuitCode = 1,
            seedCapability = "https://example.invalid/cap",
            sessionId = session,
        )
    fun finish(simIp: Any) = parseTeleportFinish(
        mapOf(
            "Info" to listOf(
                mapOf<String, Any?>(
                    "SimIP" to simIp,
                    "SimPort" to 9001,
                ),
            ),
        ),
        99,
    )
    val aliases = listOf(
        "localhost",
        "sim.example.invalid",
        "127.1",
        "0177.0.0.1",
        "2130706433",
        "999.0.0.1",
        "256.0.0.1",
        "1.2.3",
        "1.2.3.4.5",
        "1.2.3.-4",
        "1.2.3.+4",
        " 10.0.0.2",
        "10.0.0.2 ",
        "10.0.0.02",
        "10..0.2",
        "",
        "١٠.0.0.2",
    )
    check("dotted ipv4 canonical exact") {
        listOf(
            "0.0.0.0",
            "10.0.0.2",
            "127.0.0.1",
            "255.255.255.255",
        ).all { parseDottedIpv4OrNull(it) == it }
    }
    check("dotted ipv4 aliases refused") {
        aliases.all { parseDottedIpv4OrNull(it) == null }
    }
    check("teleport finish string simip exact") {
        finish("10.0.0.3")?.simIp == "10.0.0.3" &&
            finish(byteArrayOf(10, 0, 0, 2))?.simIp ==
            "10.0.0.2"
    }
    check("teleport finish simip aliases refused") {
        aliases.all { finish(it) == null }
    }
    check("region facts destination exact") {
        val built = RegionFacts.fromLogin(
            facts("10.0.0.2", 65535),
            agent,
        )
        built != null && built.simIp == "10.0.0.2" &&
            built.simPort == 65535 &&
            RegionFacts.fromLogin(facts("0.0.0.0", 1), agent) !=
            null
    }
    check("region facts simip aliases refused") {
        aliases.all {
            RegionFacts.fromLogin(facts(it), agent) == null
        }
    }
    check("region facts port refused") {
        listOf(0, -1, 65536, Int.MAX_VALUE).all {
            RegionFacts.fromLogin(
                facts("10.0.0.2", it),
                agent,
            ) == null
        }
    }
    check("sim ip sources exact or refused") {
        fun read(path: String) = File(seed, path).readText()
        val base = "app/src/main/kotlin/app/linkpoint/quest/"
        val queue = read(base + "xr/VrEventQueue.kt")
        val connect = read(base + "session/RegionConnect.kt")
        "fun parseDottedIpv4OrNull(" in queue &&
            "parseDottedIpv4OrNull(raw)" in queue &&
            "parseDottedIpv4OrNull(region.simIp)" in connect &&
            "region.simPort !in 1..65535" in connect
    }
}
