package app.linkpoint.quest.tools

import app.linkpoint.quest.login.LoginRegionFacts
import app.linkpoint.quest.session.DisplayNames
import app.linkpoint.quest.session.GroupMemberData
import app.linkpoint.quest.session.RegionFacts
import app.linkpoint.quest.session.ViewerSession
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 639 (M6 step 585)
 * lives in its own file, like sections
 * 332-638. UNVERIFIED-ON-DEVICE.
 *
 * Survey: the shell UUID parses step 584
 * left — the session's agent id and the
 * region connect's session / agent ids
 * (login reply), plus the capability
 * replies' string ids (GetDisplayNames
 * agent id, GroupMemberData group id and
 * member keys). The grid sends ids in the
 * canonical 36-char lowercase form, but
 * these six sites read them with
 * UUID.fromString, which accepts short
 * components ("1-1-1-1-1"), uppercase,
 * and a first component wider than eight
 * digits, which it truncates
 * ("123456789-..." reads as
 * "23456789-..."), so a malformed reply
 * aliased an agent, a session, a resident
 * or a group the grid never named. Exact
 * or absent now: parseLoginUuidOrNull
 * (step 584) at the login sites, shared
 * parseCapsUuidOrNull at the caps sites,
 * null routing to each parser's existing
 * absent path. Safe, left: trunk-core
 * login/model/LLSD UUID parses (vendored,
 * SEAM), stored UUIDs (577), login
 * inventory/buddy UUIDs (584).
 * Shell-owned, no SEAM.
 * Docs: docs/M6-SESSION-CAPS-UUID-CANONICAL.md.
 */
internal fun sessionCapsUuidCanonicalChecks(
    seed: File,
) {
    // --- 639. M6, session/caps UUID
    // canonical form, step 585
    // (docs/M6-SESSION-CAPS-UUID-CANONICAL.md).
    val agent = "aaaaaaaa-1111-2222-3333-444444444444"
    val session = "bbbbbbbb-5555-6666-7777-888888888888"
    val group = "cccccccc-9999-aaaa-bbbb-cccccccccccc"
    fun facts(sessionId: String) = LoginRegionFacts(
        simIp = "127.0.0.1",
        simPort = 9000,
        circuitCode = 1,
        seedCapability = "https://example.invalid/cap",
        sessionId = sessionId,
    )
    check("session agent uuid exact") {
        ViewerSession("First Last", agent).agentUuid ==
            UUID.fromString(agent) &&
            ViewerSession(
                "First Last",
                "00000000-0000-0000-0000-000000000000",
            ).agentUuid == UUID(0, 0)
    }
    check("session agent uuid aliases refused") {
        listOf(
            "1-1-1-1-1",
            agent.uppercase(),
            "9aaaaaaaa-1111-2222-3333-444444444444",
            " $agent",
            "$agent ",
            "not-a-uuid",
        ).all {
            ViewerSession("First Last", it).agentUuid == null
        }
    }
    check("region facts uuids exact") {
        val built = RegionFacts.fromLogin(facts(session), agent)
        built != null &&
            built.sessionId == UUID.fromString(session) &&
            built.agentId == UUID.fromString(agent)
    }
    check("region facts uuid aliases refused") {
        RegionFacts.fromLogin(facts("1-1-1-1-1"), agent) == null &&
            RegionFacts.fromLogin(
                facts(session.uppercase()),
                agent,
            ) == null &&
            RegionFacts.fromLogin(
                facts("9bbbbbbbb-5555-6666-7777-888888888888"),
                agent,
            ) == null &&
            RegionFacts.fromLogin(facts(session), "1-1-1-1-1") == null &&
            RegionFacts.fromLogin(
                facts(session),
                agent.uppercase(),
            ) == null
    }
    check("display names uuid exact beside alias") {
        val names = DisplayNames.parseReply(
            mapOf(
                "agents" to listOf(
                    mapOf(
                        "id" to agent,
                        "display_name" to "Canonical",
                    ),
                    mapOf(
                        "id" to UUID.fromString(session),
                        "display_name" to "Parsed",
                    ),
                    mapOf(
                        "id" to agent.uppercase(),
                        "display_name" to "Alias",
                    ),
                    mapOf(
                        "id" to "1-1-1-1-1",
                        "display_name" to "Short",
                    ),
                ),
            ),
        )
        names == mapOf(
            UUID.fromString(agent) to "Canonical",
            UUID.fromString(session) to "Parsed",
        )
    }
    check("group member uuids exact") {
        val result = GroupMemberData.parseReply(
            mapOf(
                "group_id" to group,
                "members" to mapOf(
                    agent to mapOf<String, Any?>(),
                ),
            ),
        )
        result != null &&
            result.groupId == UUID.fromString(group) &&
            result.members.map { it.id } ==
            listOf(UUID.fromString(agent)) &&
            result.memberCount == 1
    }
    check("group member uuid aliases refused") {
        GroupMemberData.parseReply(
            mapOf(
                "group_id" to group.uppercase(),
                "members" to mapOf<String, Any?>(),
            ),
        ) == null &&
            GroupMemberData.parseReply(
                mapOf(
                    "group_id" to "1-1-1-1-1",
                    "members" to mapOf<String, Any?>(),
                ),
            ) == null &&
            GroupMemberData.parseReply(
                mapOf(
                    "group_id" to group,
                    "members" to mapOf(
                        agent to mapOf<String, Any?>(),
                        agent.uppercase() to mapOf<String, Any?>(),
                        "9aaaaaaaa-1111-2222-3333-444444444444" to
                            mapOf<String, Any?>(),
                    ),
                ),
            )?.members?.map { it.id } ==
            listOf(UUID.fromString(agent))
    }
    check("session caps uuid sources exact or absent") {
        fun read(path: String) = File(seed, path).readText()
        val base = "app/src/main/kotlin/app/linkpoint/quest/"
        val helper = read(base + "xr/VrChatLogStore.kt")
        val loginParsers = listOf(
            "session/ViewerSession.kt",
            "session/RegionConnect.kt",
        ).map { read(base + it) }
        val capsParsers = listOf(
            "session/DisplayNames.kt",
            "session/GroupMemberData.kt",
        ).map { read(base + it) }
        "fun parseCapsUuidOrNull(" in helper &&
            loginParsers.all {
                "parseLoginUuidOrNull(" in it &&
                    "UUID.fromString" !in it
            } &&
            capsParsers.all {
                "parseCapsUuidOrNull(" in it &&
                    "UUID.fromString" !in it
            }
    }
}
