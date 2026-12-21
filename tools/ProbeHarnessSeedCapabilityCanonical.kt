package app.linkpoint.quest.tools

import app.linkpoint.quest.login.LoginRegionFacts
import app.linkpoint.quest.session.RegionFacts
import app.linkpoint.quest.xr.parseSeedCapabilityOrNull
import app.linkpoint.quest.xr.parseTeleportFinish
import java.io.File

/**
 * ProbeHarness section 641 (M6 step 587)
 * lives in its own file, like sections
 * 332-640. UNVERIFIED-ON-DEVICE.
 *
 * Survey: seed capability URLs, the
 * remainder step 586 left. The grid hands
 * the seed as an http(s) URL (login
 * `seed_capability`, TeleportFinish
 * `SeedCapability`, CrossedRegion's seed)
 * and the shell POSTs the capability list
 * to whatever string it holds, but
 * TeleportFinish read it with toString()
 * (a number/map/list became a "URL") and
 * no gate checked the string: userinfo
 * dials a host other than the one named
 * first, short/octal/bare-integer hosts
 * resolve through InetAddress aliases,
 * an out-of-range port names no endpoint.
 * Canonical http(s) seed URL or the absent
 * "" now at all three shell gates; the
 * connect/arrival stands. Safe, left:
 * trunk-core login/CrossedRegion parse
 * (vendored, SEAM — the shell gates are
 * RegionFacts.fromLogin, parseTeleportFinish
 * and the crossing construction), the caps
 * reply's per-capability URLs (the next
 * survey), media/parcel URLs (user-facing
 * content, not a bearer POST). Shell-owned,
 * no SEAM.
 * Docs: docs/M6-SEED-CAPABILITY-CANONICAL.md.
 */
internal fun seedCapabilityCanonicalChecks(seed: File) {
    // --- 641. M6, seed capability URL
    // canonical form, step 587
    // (docs/M6-SEED-CAPABILITY-CANONICAL.md).
    val agent = "aaaaaaaa-1111-2222-3333-444444444444"
    val session = "bbbbbbbb-5555-6666-7777-888888888888"
    fun facts(seedCapability: String) = LoginRegionFacts(
        simIp = "10.0.0.2",
        simPort = 9000,
        circuitCode = 1,
        seedCapability = seedCapability,
        sessionId = session,
    )
    fun finish(seedCapability: Any?) = parseTeleportFinish(
        mapOf(
            "Info" to listOf(
                mapOf<String, Any?>(
                    "SimIP" to "10.0.0.3",
                    "SimPort" to 9001,
                    "SeedCapability" to seedCapability,
                ),
            ),
        ),
        99,
    )
    val canonical = listOf(
        "https://sim.example.invalid/cap/abc",
        "https://sim1234.agni.example.invalid:12043/cap/abc",
        "http://10.0.0.2:9000/CAPS/abc/0000/",
        "http://localhost:9000/cap",
        "https://sim.example.invalid/cap/a%20b?x=1",
        "http://[::1]:9000/cap",
    )
    val aliases = listOf(
        "https://sim.example.invalid@127.0.0.1/cap",
        "https://127.1/cap",
        "https://0177.0.0.1/cap",
        "https://2130706433/cap",
        "HTTPS://sim.example.invalid/cap",
        "https://SIM.example.invalid/cap",
        "https://sim.example.invalid./cap",
        "https://sim.example.invalid:0443/cap",
        "https://sim.example.invalid:/cap",
        "https://sim.example.invalid:0/cap",
        "https://sim.example.invalid:65536/cap",
        "https://sim.example.invalid:99999/cap",
        "file:///etc/passwd",
        "ftp://sim.example.invalid/cap",
        "//sim.example.invalid/cap",
        "/cap/abc",
        "https://sim.example.invalid",
        "https://sim.example.invalid/cap#frag",
        "https://sim.example.invalid\\cap",
        " https://sim.example.invalid/cap",
        "https://sim.example.invalid/cap ",
        "https://sim.example.invalid/cap/%zz",
        "https://-sim.example.invalid/cap",
        "https://sim-.example.invalid/cap",
        "https://sim..example.invalid/cap",
        "",
        "12345",
    )
    check("seed capability canonical exact") {
        canonical.all { parseSeedCapabilityOrNull(it) == it }
    }
    check("seed capability aliases refused") {
        aliases.all { parseSeedCapabilityOrNull(it) == null }
    }
    check("teleport finish seed exact or absent") {
        finish(canonical[0])?.seedCapability == canonical[0] &&
            finish(null)?.seedCapability == ""
    }
    check("teleport finish seed aliases absent, arrival stands") {
        aliases.all {
            val f = finish(it)
            f != null && f.seedCapability == "" &&
                f.simIp == "10.0.0.3"
        }
    }
    check("teleport finish seed non-string absent") {
        listOf<Any>(12345, true, mapOf("seed" to 1), listOf("x"))
            .all {
                val f = finish(it)
                f != null && f.seedCapability == ""
            }
    }
    check("region facts seed exact") {
        canonical.all {
            RegionFacts.fromLogin(facts(it), agent)
                ?.seedCapability == it
        }
    }
    check("region facts seed aliases absent, connect stands") {
        aliases.all {
            val built = RegionFacts.fromLogin(facts(it), agent)
            built != null && built.seedCapability == "" &&
                built.simIp == "10.0.0.2"
        }
    }
    check("seed capability sources exact or absent") {
        fun read(path: String) = File(seed, path).readText()
        val base = "app/src/main/kotlin/app/linkpoint/quest/"
        val queue = read(base + "xr/VrEventQueue.kt")
        val connect = read(base + "session/RegionConnect.kt")
        "fun parseSeedCapabilityOrNull(" in queue &&
            "as? String" in queue &&
            "parseSeedCapabilityOrNull" in connect &&
            "region.seedCapability" in connect &&
            "m.seedCap" in connect
    }
}
