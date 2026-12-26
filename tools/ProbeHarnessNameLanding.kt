package app.linkpoint.quest.tools

import app.linkpoint.core.net.Http
import app.linkpoint.core.net.HttpResponse
import app.linkpoint.quest.session.DisplayNameCache
import java.io.File
import java.util.UUID
import kotlinx.coroutines.runBlocking

/**
 * ProbeHarness section 906 (M6 step 852)
 * lives in its own file, like sections
 * 332-905. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 851's candidate — the other
 * scope-launched landings judging only state.
 * Presence display-name resolve verified
 * real: the GetDisplayNames fetch blocks in
 * HTTP while a crossing re-enter closes the
 * circuit and clears the per-region cache,
 * then the merge re-stood the old region's
 * names in the new region's cache (blocking
 * re-resolve), and the legacy fallback judged
 * only CONNECTED, so it legacy-marked the old
 * region's presence ids on the new region —
 * an unanswered mark plates "Resident" for
 * good where no GetDisplayNames is offered.
 * Group-name marks surveyed safe: mark+send
 * are synchronous on the standing circuit and
 * the reply merge only fills ids still marked,
 * which clear() resets. The group-members
 * caps fetch verified the fresh-login twin:
 * its activity landing judged nothing, so a
 * fetch blocked across a re-login re-stood
 * the old login's list, un-marked the new
 * login's ask, or wrote COULD NOT LOAD over
 * its status. Fix: resolveDisplayNames
 * captures the circuit epoch (step 851) and
 * judges the merge and the legacy mark
 * through circuitLandingStands; the members
 * landing drops whole when the connect is no
 * longer the activity's. Shell-owned, no
 * SEAM. Docs: docs/M6-NAME-LANDING.md.
 */
private class NameLandingHttp(
    var next: HttpResponse,
) : Http {
    var calls = 0
    override suspend fun get(
        url: String,
        headers: Map<String, String>,
        timeoutMs: Int,
    ): HttpResponse = throw UnsupportedOperationException(
        "NameLandingHttp only speaks POST",
    )

    override suspend fun post(
        url: String,
        body: ByteArray,
        contentType: String,
        headers: Map<String, String>,
        timeoutMs: Int,
    ): HttpResponse {
        calls++
        return next
    }
}

internal fun nameLandingChecks(seed: File) {
    val connect = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "session/RegionConnect.kt",
    ).readText()
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    val id = UUID.fromString(
        "66666666-6666-6666-6666-666666666666",
    )
    val reply = """<?xml version="1.0" encoding="UTF-8"?><llsd><map><key>agents</key><array><map><key>id</key><uuid>66666666-6666-6666-6666-666666666666</uuid><key>display_name</key><string>Test Resident</string></map></array></map></llsd>"""
    val url = "https://example.invalid/GetDisplayNames"

    // --- 906. M6, name landing, step 852
    // (docs/M6-NAME-LANDING.md).
    check("name landing: standing lookup merges as before") {
        val http = NameLandingHttp(
            HttpResponse(200, reply.toByteArray(Charsets.UTF_8)),
        )
        val cache = DisplayNameCache()
        val held = runBlocking {
            cache.lookup(http, url, setOf(id)) { true }
        }
        held == mapOf(id to "Test Resident") &&
            cache.names == held && http.calls == 1
    }
    check("name landing: stale lookup drops the merge whole") {
        val http = NameLandingHttp(
            HttpResponse(200, reply.toByteArray(Charsets.UTF_8)),
        )
        val cache = DisplayNameCache()
        val held = runBlocking {
            cache.lookup(http, url, setOf(id)) { false }
        }
        held.isEmpty() && cache.names.isEmpty() &&
            http.calls == 1
    }
    check("name landing: stale drop leaves the id re-askable after clear") {
        val http = NameLandingHttp(
            HttpResponse(200, reply.toByteArray(Charsets.UTF_8)),
        )
        val cache = DisplayNameCache()
        runBlocking { cache.lookup(http, url, setOf(id)) { false } }
        cache.clear()
        val held = runBlocking {
            cache.lookup(http, url, setOf(id)) { true }
        }
        held == mapOf(id to "Test Resident") && http.calls == 2
    }
    check("name landing: default stands keeps old callers merging") {
        val http = NameLandingHttp(
            HttpResponse(200, reply.toByteArray(Charsets.UTF_8)),
        )
        val cache = DisplayNameCache()
        runBlocking { cache.lookup(http, url, setOf(id)) } ==
            mapOf(id to "Test Resident")
    }
    check("name landing: group reply after clear merges nothing") {
        val cache = DisplayNameCache()
        cache.markGroupRequested(setOf(id))
        cache.clear()
        cache.mergeGroupNames(
            listOf(id to "Old Region Group"),
        ).isEmpty() && cache.groupNames.isEmpty()
    }
    check("name landing: legacy reply after clear merges nothing") {
        val cache = DisplayNameCache()
        cache.markLegacyRequested(setOf(id))
        cache.clear()
        cache.mergeLegacyNames(
            listOf(Triple(id, "Joe", "Graham")),
        ).isEmpty() && cache.names.isEmpty()
    }
    check("name landing: resolve captures epoch, judges merge") {
        val start = connect.indexOf(
            "suspend fun resolveDisplayNames(",
        )
        val capture = connect.indexOf(
            "val epoch = circuitEpoch", start,
        )
        val judge = connect.indexOf(
            "circuitLandingStands(", start,
        )
        val legacy = connect.indexOf(
            "markLegacyRequested", start,
        )
        start >= 0 && capture in (start + 1) until judge &&
            judge < legacy
    }
    check("name landing: legacy mark judged on epoch too") {
        val start = connect.indexOf(
            "suspend fun resolveDisplayNames(",
        )
        val first = connect.indexOf(
            "circuitLandingStands(", start,
        )
        val second = connect.indexOf(
            "circuitLandingStands(", first + 1,
        )
        val legacy = connect.indexOf(
            "markLegacyRequested", start,
        )
        first >= 0 && second in (first + 1) until legacy
    }
    check("name landing: group-name ask stays synchronous mark+send") {
        val start = connect.indexOf("fun requestGroupNames(")
        val mark = connect.indexOf(
            "markGroupRequested", start,
        )
        val send = connect.indexOf("uuidGroupNameRequest", start)
        start >= 0 && mark in (start + 1) until send
    }
    check("name landing: members landing judged before its writes") {
        val start = activity.indexOf(
            "rc.fetchGroupMembersViaCaps(groupId)",
        )
        val judge = activity.indexOf(
            "if (regionConnect !== rc) return@launch", start,
        )
        val landed = activity.indexOf(
            "groupMembers.withMembers", start,
        )
        val failed = activity.indexOf(
            "membersStatus = \"COULD NOT LOAD\"", start,
        )
        start >= 0 && judge in (start + 1) until landed &&
            failed > landed
    }
}
