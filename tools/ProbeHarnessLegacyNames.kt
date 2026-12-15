package app.linkpoint.quest.tools

import app.linkpoint.quest.session.DisplayNameCache
import app.linkpoint.quest.session.ZERO_UUID
import app.linkpoint.quest.session.legacyFullName
import app.linkpoint.quest.session.legacyNameChunks
import app.linkpoint.quest.xr.GroupSession
import app.linkpoint.quest.xr.VrGroupLog
import java.util.UUID

/**
 * ProbeHarness section 425 (M6 step 371) lives
 * in its own file, like sections 332-424.
 * UNVERIFIED-ON-DEVICE.
 *
 * The gap: Messages.uuidNameRequest (Low 235)
 * and uuidGroupNameRequest (Low 237) sat
 * vendored with their reply decodes and no
 * caller, so a region without GetDisplayNames
 * plated every resident "Resident" forever and
 * a group session the wearer's list never
 * carried read "Group chat" forever. Now the
 * capability lookup's unresolved ids fall back
 * to the legacy UDP ask, and unnamed group
 * sessions ask their group name the same way.
 */
internal fun legacyNamesChecks() {
    val a = UUID.randomUUID()
    val b = UUID.randomUUID()
    val g = UUID.randomUUID()

    // --- 425. M6, legacy names, step 371
    // (docs/M6-LEGACY-NAMES.md).
    check("legacy full name is First Last trimmed, single token itself, blank pair blank") {
        legacyFullName(" Joe ", " Graham ") == "Joe Graham" &&
            legacyFullName("kalaeon", "") == "kalaeon" &&
            legacyFullName("", "Resident") == "Resident" &&
            legacyFullName(" ", "").isEmpty()
    }
    check("chunks cap at 255, order kept, empty stays empty") {
        val ids = (1..600).map { UUID(0, it.toLong()) }
        val chunks = legacyNameChunks(ids)
        chunks.map { it.size } == listOf(255, 255, 90) &&
            chunks.flatten() == ids &&
            legacyNameChunks(emptyList()).isEmpty()
    }
    check("markLegacyRequested asks unnamed once, never zero, never twice") {
        val cache = DisplayNameCache()
        cache.markLegacyRequested(setOf(a, ZERO_UUID)) == listOf(a) &&
            cache.markLegacyRequested(setOf(a, b)) == listOf(b) &&
            cache.markLegacyRequested(setOf(a, b)).isEmpty()
    }
    check("mergeLegacyNames fills asked ids, blank pair names nothing") {
        val cache = DisplayNameCache()
        cache.markLegacyRequested(setOf(a, b))
        val held = cache.mergeLegacyNames(
            listOf(Triple(a, "Joe", "Graham"), Triple(b, "", "")),
        )
        held == mapOf(a to "Joe Graham") && cache.names == held
    }
    check("mergeLegacyNames ignores unasked ids and never overwrites a held name") {
        val cache = DisplayNameCache()
        cache.markLegacyRequested(setOf(a))
        cache.mergeLegacyNames(listOf(Triple(a, "Joe", "Graham")))
        val held = cache.mergeLegacyNames(
            listOf(Triple(a, "Other", "Name"), Triple(b, "Never", "Asked")),
        )
        held == mapOf(a to "Joe Graham")
    }
    check("a named id is never legacy-asked") {
        val cache = DisplayNameCache()
        cache.markLegacyRequested(setOf(a))
        cache.mergeLegacyNames(listOf(Triple(a, "Joe", "Graham")))
        cache.markLegacyRequested(setOf(a)).isEmpty()
    }
    check("group mark and merge follow the same discipline") {
        val cache = DisplayNameCache()
        cache.markGroupRequested(setOf(g, ZERO_UUID)) == listOf(g) &&
            cache.markGroupRequested(setOf(g)).isEmpty() &&
            cache.mergeGroupNames(listOf(g to "  Linkpoint Fans  ", b to "Unasked")) ==
            mapOf(g to "Linkpoint Fans") &&
            cache.mergeGroupNames(listOf(g to "Renamed")) == mapOf(g to "Linkpoint Fans")
    }
    check("clear forgets legacy and group state for the next region") {
        val cache = DisplayNameCache()
        cache.markLegacyRequested(setOf(a))
        cache.mergeLegacyNames(listOf(Triple(a, "Joe", "Graham")))
        cache.markGroupRequested(setOf(g))
        cache.mergeGroupNames(listOf(g to "Fans"))
        cache.clear()
        cache.names.isEmpty() && cache.groupNames.isEmpty() &&
            cache.markLegacyRequested(setOf(a)) == listOf(a) &&
            cache.markGroupRequested(setOf(g)) == listOf(g)
    }
    check("applyGroupNames names by group id, blank names nothing") {
        val sessionId = UUID.randomUUID()
        val log = VrGroupLog(mapOf(sessionId to GroupSession(sessionId, g)))
        log.unnamedGroupIds() == setOf(g) &&
            log.applyGroupNames(mapOf(g to "")).unnamedGroupIds() == setOf(g) &&
            log.applyGroupNames(mapOf(g to "Fans"))
                .session(sessionId)?.displayName() == "Fans" &&
            log.applyGroupNames(mapOf(g to "Fans")).unnamedGroupIds().isEmpty()
    }
    check("applyGroupNames renames on grid truth and leaves unnamed groups out") {
        val s1 = UUID.randomUUID()
        val s2 = UUID.randomUUID()
        val other = UUID.randomUUID()
        val log = VrGroupLog(
            mapOf(
                s1 to GroupSession(s1, g, groupName = "Standing"),
                s2 to GroupSession(s2, other),
            ),
        )
        val named = log.applyGroupNames(mapOf(other to "Others", g to "New"))
        named.session(s1)?.displayName() == "New" &&
            named.session(s2)?.displayName() == "Others"
    }
}
