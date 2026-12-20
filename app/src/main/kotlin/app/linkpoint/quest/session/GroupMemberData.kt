package app.linkpoint.quest.session

import app.linkpoint.core.llsd.Llsd
import app.linkpoint.core.llsd.LlsdDate
import app.linkpoint.core.llsd.asLlsdList
import app.linkpoint.core.llsd.asLlsdMap
import app.linkpoint.core.model.GroupMember
import app.linkpoint.core.net.Http
import app.linkpoint.quest.xr.parseCapsUuidOrNull
import app.linkpoint.quest.xr.wireIntOrNull
import app.linkpoint.quest.xr.wireLongOrNull
import kotlinx.coroutines.CancellationException
import java.util.UUID

/**
 * M6 parity, step 68 — the GroupMemberData capability path
 * (docs/M6-GROUP-MEMBER-DATA.md).
 *
 * The base's `ViewerSession.requestGroupMembers` prefers this
 * path: when the region offers the GroupMemberData capability,
 * the member list comes back over one LLSD POST instead of the
 * UDP GroupMembersRequest / GroupMembersReply pair (M6, step
 * 66 — docs/M6-GROUP-MEMBERS.md), and the UDP pair is only
 * the fallback for a region that offers no capability. The
 * shell had no capability path, so a group over 255 members
 * read as a partial list — the reply's member-count block is
 * a u8. This step adds the path the base already owns: the
 * request body and the reply shape are linkpoint-base's
 * `GroupCapsProtocol` (`memberDataRequestBody` /
 * `parseMemberDataResponse`), ported field-for-field, and the
 * fetch is the [DisplayNames] idiom (a POST over the region's
 * capability URL, null on any failure, never throwing except
 * on cancellation).
 *
 * Two deliberate divergences from the base's parse, both
 * documented in the step doc:
 * - The base's parse returns a Pair and drops the reply's
 *   `member_count`; the shell keeps it, because the member
 *   list's title names the grid's total ("MEMBERS (12 OF
 *   300)") and a caps reply that listed fewer than its
 *   total must still read as partial. When the reply
 *   carries no `member_count`, the count is the listed
 *   size — the caps answer is whole by construction, so
 *   the two agree.
 * - The base reads `last_login` with a bare `.toString()`,
 *   which prints "LlsdDate(iso=…)" for a real LLSD `<date>`
 *   element. The shell reads the date's `iso` instead, so
 *   a member's last login reaches the view as the date the
 *   grid sent, never as a parser type name.
 *
 * The caps reply carries no live online flag: its members
 * report `last_login`, a date, where the UDP reply reports
 * "Online" / "Offline". The `GroupMember.onlineStatus`
 * field carries whichever the path gave it — the row
 * ([GroupMemberRow]) reads a date as a last-seen, never
 * as offline, so a caps-path member online right now is
 * never shown offline for having logged in this morning.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * One GroupMemberData answer: the group, its members, and
 * the grid's reported total — the reply's `member_count`
 * when it carries one, else the listed size.
 */
data class GroupMemberDataResult(
    val groupId: UUID,
    val members: List<GroupMember>,
    val memberCount: Int,
) {
    // The members whole (ids, titles, online /
    // last-login words, powers) never ride a
    // toString (M6 step 519).
    override fun toString(): String =
        "GroupMemberDataResult(groupId=$groupId, " +
            "members=<redacted:${members.size}>, " +
            "memberCount=$memberCount)"
}

object GroupMemberData {
    /**
     * The request body for [groupId]: an LLSD map with the
     * group id alone — the base's `memberDataRequestBody`,
     * field-for-field. The id rides as an LLSD `<uuid>`,
     * never a string.
     */
    fun requestBody(groupId: UUID): String =
        Llsd.toXml(mapOf("group_id" to groupId))

    /**
     * The last-login value of one member entry: an LLSD
     * `<date>` reads as its ISO text, a plain string as
     * itself, anything else (or nothing) as "". The base's
     * bare `.toString()` would print the parser's type
     * name for a real date element — this reads the date.
     */
    fun lastLoginOf(raw: Any?): String = when (raw) {
        is LlsdDate -> raw.iso
        is String -> raw
        else -> ""
    }

    /**
     * A GroupMemberData reply, parsed the base's way: the
     * group id is required; the titles array resolves each
     * member's title index (out of range reads as ""); a
     * member without its own powers entry carries the
     * reply's `defaults.default_powers` (0 when the reply
     * gives none); `owner` is "Y" for an owner; the
     * `member_count` stands beside the list. Never throws:
     * a non-map root or a missing / unparseable group id
     * yields null; a missing `members` map yields the group
     * with an empty list (the base's rule); a member with
     * an unparseable id or a non-map entry is skipped, so a
     * malformed reply yields fewer members, never a crash.
     */
    fun parseReply(parsed: Any?): GroupMemberDataResult? {
        val m = parsed.asLlsdMap() ?: return null
        val groupId = when (val raw = m["group_id"]) {
            is UUID -> raw
            is String -> parseCapsUuidOrNull(raw) ?: return null
            else -> return null
        }
        val titles = m["titles"].asLlsdList().orEmpty().map { it?.toString() ?: "" }
        // M6 step 566: powers read through
        // wireLongOrNull — Number.toLong()
        // saturated a real past the Long range
        // to every power bit set, dropped
        // fractions, read NaN as 0. Malformed
        // takes the absent default.
        val defaultPowers = m["defaults"].asLlsdMap()?.get("default_powers").wireLongOrNull() ?: 0L
        val memberCountFromReply = m["member_count"].wireIntOrNull()
        val membersMap = m["members"].asLlsdMap()
            ?: return GroupMemberDataResult(groupId, emptyList(), memberCountFromReply ?: 0)
        val members = membersMap.mapNotNull { (key, value) ->
            val id = parseCapsUuidOrNull(key) ?: return@mapNotNull null
            val mm = value.asLlsdMap() ?: return@mapNotNull null
            GroupMember(
                id = id,
                contribution = mm["donated_square_meters"].wireIntOrNull() ?: 0,
                onlineStatus = lastLoginOf(mm["last_login"]),
                powers = mm["powers"].wireLongOrNull() ?: defaultPowers,
                title = titles.getOrNull(mm["title"].wireIntOrNull() ?: -1) ?: "",
                isOwner = mm["owner"]?.toString() == "Y",
            )
        }
        return GroupMemberDataResult(groupId, members, memberCountFromReply ?: members.size)
    }

    /**
     * Fetch one group's member list over the region's
     * GroupMemberData capability URL — the base's 60 s
     * timeout, `application/llsd+xml` both ways. Returns
     * null when the URL is blank, the request fails, the
     * region answers non-2xx, or the reply does not parse.
     * Never throws except on cancellation — a failed fetch
     * is a null, and the caller retries it on the next
     * open (the display-names idiom).
     */
    suspend fun fetch(http: Http, url: String, groupId: UUID): GroupMemberDataResult? {
        if (url.isBlank()) return null
        return try {
            val r = http.post(
                url,
                requestBody(groupId).toByteArray(Charsets.UTF_8),
                "application/llsd+xml",
                mapOf("Accept" to "application/llsd+xml"),
                60_000,
            )
            if (!r.ok) return null
            parseReply(Llsd.parseXml(r.body))
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }
}
