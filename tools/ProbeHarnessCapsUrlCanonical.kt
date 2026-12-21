package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.canonicalCapabilities
import java.io.File

/**
 * ProbeHarness section 642 (M6 step 588)
 * lives in its own file, like sections
 * 332-641. UNVERIFIED-ON-DEVICE.
 *
 * Survey: the caps reply's
 * per-capability URLs, the remainder
 * step 587 left. The seed POST answers
 * with bearer URLs the shell GETs/POSTs
 * as-is (EventQueueGet, ExtEnvironment,
 * mesh/texture/material, inventory,
 * display names, group members, object
 * media, group invite, chat session),
 * unchecked: userinfo dials another
 * host, short/octal/bare-integer hosts
 * resolve through InetAddress aliases,
 * an out-of-range port names no
 * endpoint. canonicalCapabilities now
 * filters the map once where it lands
 * (RegionConnect's store + the
 * environment seed variant), a refused
 * URL reading absent to every consumer;
 * canonical entries bit-for-bit. Safe,
 * left: trunk Caps.fetch parse
 * (vendored), media/parcel URLs
 * (user-facing content). Shell-owned,
 * no SEAM. Docs:
 * docs/M6-CAPS-URL-CANONICAL.md.
 */
internal fun capsUrlCanonicalChecks(seed: File) {
    // --- 642. M6, caps URL canonical
    // form, step 588
    // (docs/M6-CAPS-URL-CANONICAL.md).
    val good = mapOf(
        "EventQueueGet" to
            "https://sim1234.agni.example.invalid:12043/cap/abc",
        "GetTexture" to
            "http://10.0.0.2:9000/CAPS/abc/0000/",
        "ExtEnvironment" to
            "https://sim.example.invalid/cap/a%20b?x=1",
    )
    val bad = mapOf(
        "EventQueueGet" to
            "https://sim.example.invalid@127.0.0.1/cap",
        "GetMesh2" to "https://127.1/cap",
        "GetTexture" to "https://0177.0.0.1/cap",
        "ViewerAsset" to "https://2130706433/cap",
        "FetchInventoryDescendents2" to
            "HTTPS://sim.example.invalid/cap",
        "GetDisplayNames" to
            "https://SIM.example.invalid/cap",
        "GroupMemberData" to
            "https://sim.example.invalid:0443/cap",
        "ObjectMedia" to
            "https://sim.example.invalid:65536/cap",
        "ObjectMediaNavigate" to
            "https://sim.example.invalid/cap#frag",
        "AcceptGroupInvite" to "file:///etc/passwd",
        "DeclineGroupInvite" to "/cap/abc",
        "ChatSessionRequest" to "",
        "ExtEnvironment" to "12345",
    )
    check("caps canonical kept bit-for-bit") {
        canonicalCapabilities(good) == good
    }
    check("caps aliases all absent") {
        canonicalCapabilities(bad).isEmpty()
    }
    check("caps mixed keeps only canonical") {
        canonicalCapabilities(
            good + ("GetMesh2" to bad.getValue("GetMesh2")),
        ) == good &&
            canonicalCapabilities(good + bad).isEmpty()
    }
    check("caps empty stays empty") {
        canonicalCapabilities(emptyMap()).isEmpty()
    }
    check("caps order preserved") {
        canonicalCapabilities(good).keys.toList() ==
            good.keys.toList()
    }
    check("caps refused reads absent, not blank") {
        val kept = canonicalCapabilities(bad)
        kept["EventQueueGet"] == null &&
            kept["ExtEnvironment"] == null
    }
    check("caps query and uppercase path kept") {
        val caps = mapOf(
            "GetMesh" to
                "http://localhost:9000/CAPS/AbC/?a=b%20c",
        )
        canonicalCapabilities(caps) == caps
    }
    check("caps sources filter where map lands") {
        fun read(path: String) = File(seed, path).readText()
        val base = "app/src/main/kotlin/app/linkpoint/quest/"
        val queue = read(base + "xr/VrEventQueue.kt")
        val connect = read(base + "session/RegionConnect.kt")
        val env = read(base + "session/EnvironmentFetch.kt")
        "fun canonicalCapabilities(" in queue &&
            "canonicalCapabilities(try {" in connect &&
            "capabilities = caps" in connect &&
            "canonicalCapabilities(Caps.fetch" in env
    }
}
