package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 914 (M6 step 860)
 * lives in its own file, like sections
 * 332-913. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 859's candidate in part
 * false, in part understated. The five
 * directory search replies (people /
 * group / event / place / classifieds)
 * are already judged by their random
 * query id against a pending search a
 * fresh login clears, so an old reply
 * matches nothing the new login starts.
 * The real set: the info replies
 * (classified / parcel / event) matched
 * only an in-flight id, so one could
 * consume a same-id ask the new login
 * had just started (the classified
 * reply also cleared its profile fetch
 * and status); teleport lure / request
 * judged nothing and appended to logs
 * a fresh login emptied, mute-checked
 * against the new login's mutes; and
 * the covenant / parcel-access replies
 * replaced the emptied record / lists
 * (the parcel one on a same-local-id
 * parcel), cleared the new ask's clock
 * and status, and asked for names
 * through the NEW connect. All inside
 * the old connect's up-to-5 s logout
 * window, old circuit still collecting.
 * Fix: the same connectCallbackLandingStands
 * judge as steps 856-859, at callback entry
 * before any side effect; a stale callback
 * drops whole. Shell-owned, no SEAM.
 * Docs: docs/M6-REPLY-LANDING.md.
 */
internal fun replyLandingChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    fun segment(from: String, to: String): String {
        val start = activity.indexOf(from)
        val end = activity.indexOf(to, start)
        return if (start >= 0 && end > start) {
            activity.substring(start, end)
        } else {
            ""
        }
    }
    val classifiedInfo = segment(
        "onClassifiedInfo = classifiedInfoFeed@",
        "onParcelInfo = parcelInfoFeed@",
    )
    val parcelInfo = segment(
        "onParcelInfo = parcelInfoFeed@",
        "onEventInfo = eventInfoFeed@",
    )
    val eventInfo = segment(
        "onEventInfo = eventInfoFeed@",
        "onTeleportLure = lureFeed@",
    )
    val lure = segment(
        "onTeleportLure = lureFeed@",
        "onTeleportRequest = teleportRequestFeed@",
    )
    val request = segment(
        "onTeleportRequest = teleportRequestFeed@",
        "onGroupInvite = groupInviteFeed@",
    )
    val covenant = segment(
        "onEstateCovenant = covenantFeed@",
        "onParcelAccessList = parcelAccessFeed@",
    )
    val parcelAccess = segment(
        "onParcelAccessList = parcelAccessFeed@",
        "onGroupProfile =",
    )
    val feeds = listOf(
        classifiedInfo, parcelInfo, eventInfo,
        lure, request, covenant, parcelAccess,
    )
    val searches = listOf(
        segment(
            "onPeopleSearchResults = {",
            "onGroupSearchResults = {",
        ),
        segment(
            "onGroupSearchResults = {",
            "onEventSearchResults = {",
        ),
        segment(
            "onEventSearchResults = {",
            "onPlaceSearchResults = {",
        ),
        segment(
            "onPlaceSearchResults = {",
            "onClassifiedSearchResults = {",
        ),
        segment(
            "onClassifiedSearchResults = {",
            "onClassifiedInfo = classifiedInfoFeed@",
        ),
    )
    fun judgeBefore(seg: String, effect: String): Boolean {
        val judge = seg.indexOf(
            "connectCallbackLandingStands(",
        )
        val at = seg.indexOf(effect)
        return judge >= 0 && at > judge
    }

    // --- 914. M6, reply landing, step 860
    // (docs/M6-REPLY-LANDING.md).
    check("reply landing: all seven callbacks present") {
        feeds.all { it.isNotEmpty() }
    }
    check("reply landing: all seven judged at entry") {
        feeds.all { seg ->
            seg.contains(
                "connectCallbackLandingStands(",
            ) && seg.contains("loginGeneration,") &&
                seg.contains("loginInventoryGeneration,") &&
                seg.contains("result.agentId,")
        }
    }
    check("reply landing: entry judge before effect") {
        listOf(
            classifiedInfo to "classifiedDetailReply = reply.detail",
            parcelInfo to "placeParcelInfoReply = reply",
            eventInfo to "eventInfoReply = reply",
            lure to "lureLog = lureLog.appendIncoming",
            request to
                "teleportRequestLog = teleportRequestLog.appendIncoming",
            covenant to
                "estateCovenant = estateCovenant.withInfo",
            parcelAccess to
                "parcelAccess = parcelAccess.withReply",
        ).all { (seg, effect) -> judgeBefore(seg, effect) }
    }
    check("reply landing: judge before in-flight match") {
        judgeBefore(classifiedInfo, "classifiedDetailAnswers(") &&
            judgeBefore(parcelInfo, "val pending = placeTeleportFetch") &&
            judgeBefore(eventInfo, "val pending = eventTeleportFetch") &&
            judgeBefore(classifiedInfo, "profileClassifiedFetch = null") &&
            judgeBefore(
                classifiedInfo,
                "profileClassifiedDetail =",
            )
    }
    check("reply landing: stale entry drops whole") {
        classifiedInfo.contains("return@classifiedInfoFeed") &&
            parcelInfo.contains("return@parcelInfoFeed") &&
            eventInfo.contains("return@eventInfoFeed") &&
            lure.contains("return@lureFeed") &&
            request.contains("return@teleportRequestFeed") &&
            covenant.contains("return@covenantFeed") &&
            parcelAccess.contains("return@parcelAccessFeed")
    }
    check("reply landing: judge before name asks") {
        judgeBefore(covenant, "launchResolveDisplayNames(") &&
            judgeBefore(parcelAccess, "launchResolveDisplayNames(") &&
            judgeBefore(covenant, "regionConnect?.displayNames") &&
            judgeBefore(parcelAccess, "regionConnect?.displayNames")
    }
    check("reply landing: judge before clock + status") {
        judgeBefore(covenant, "covenantRequestedAtMs = 0") &&
            judgeBefore(parcelAccess, "parcelAccessRequestedAtMs = 0") &&
            judgeBefore(covenant, "recordStatusAfterLanding(") &&
            judgeBefore(parcelAccess, "recordStatusAfterLanding(")
    }
    check("reply landing: judge before mute + UI post") {
        judgeBefore(lure, "mutedObjects.isResidentMuted") &&
            judgeBefore(request, "mutedObjects.isResidentMuted") &&
            judgeBefore(classifiedInfo, "runOnUiThread {") &&
            judgeBefore(covenant, "runOnUiThread {") &&
            judgeBefore(parcelAccess, "runOnUiThread {")
    }
    check("reply landing: searches stand queryId-judged") {
        searches.all { seg ->
            seg.isNotEmpty() &&
                seg.contains("reply.queryId ==") &&
                !seg.contains("connectCallbackLandingStands(")
        }
    }
    check("reply landing: one judge, predicate stands") {
        feeds.all { seg ->
            seg.split("connectCallbackLandingStands(")
                .size == 2
        } && activity.contains(
            "import app.linkpoint.quest.xr." +
                "connectCallbackLandingStands",
        ) && File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/" +
                "xr/VrLoginPrefill.kt",
        ).readText().let { prefill ->
            prefill.contains(
                "fun connectCallbackLandingStands(",
            ) && prefill.contains("M6-REPLY-LANDING")
        }
    }
}
