package app.linkpoint.quest.tools

import app.linkpoint.core.model.DirClassifiedResult
import app.linkpoint.core.model.GroupMember
import app.linkpoint.core.model.GroupRole
import app.linkpoint.quest.xr.ClassifiedDetailPanelState
import app.linkpoint.quest.xr.ClassifiedEditDraft
import app.linkpoint.quest.xr.ClassifiedSearchPanelState
import app.linkpoint.quest.xr.ClassifiedSearchReply
import app.linkpoint.quest.xr.ClassifiedSearchRow
import app.linkpoint.quest.xr.ClassifiedSearchSearch
import app.linkpoint.quest.xr.GroupMemberRow
import app.linkpoint.quest.xr.GroupMembersPanelMode
import app.linkpoint.quest.xr.GroupMembersPanelState
import app.linkpoint.quest.xr.GroupRoleRow
import app.linkpoint.quest.xr.GroupRolesPanelMode
import app.linkpoint.quest.xr.GroupRolesPanelState
import app.linkpoint.quest.xr.VrGroupMembers
import app.linkpoint.quest.xr.VrGroupProfiles
import app.linkpoint.quest.xr.VrGroupRoles
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 562 (M6 step 508)
 * lives in its own file, like sections
 * 332-561. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-507 redacted the login,
 * capture, keyboard, conversation,
 * stored-log, script-dialog, friendship,
 * teleport, offer and group notice /
 * invite types, but the group profile /
 * members / roles and classified types
 * still exposed their text: the profile
 * cache its group names, the member row
 * its title and last login, the role row
 * its description, both stores the trunk
 * rows, both panel states a status plus
 * typed filter queries (the roles panel
 * its unsent create name), the classified
 * search its typed text, the reply the
 * trunk ads, the search panel a status
 * plus filter query, the detail panel
 * the ad's lines, and the edit draft its
 * unsent name and description. All now
 * stand redacted; the fields still carry
 * the real values. No check claims a
 * group or an ad was read on a headset.
 * Docs:
 * docs/M6-GROUP-CLASSIFIED-SECRET-TOSTRING.md.
 */
internal fun groupClassifiedSecretToStringChecks(seed: File) {
    // --- 562. M6, group profile / members /
    // roles and classified secret toString,
    // step 508
    // (docs/M6-GROUP-CLASSIFIED-SECRET-TOSTRING.md).
    val groupId = UUID(0L, 71L)
    val memberId = UUID(0L, 72L)
    val roleId = UUID(0L, 73L)
    val adId = UUID(0L, 74L)
    val profiles = VrGroupProfiles(
        names = mapOf(groupId to "profile-secret"),
        requested = setOf(memberId),
    )
    check("profile cache word hides group names") {
        val word = profiles.toString()
        !word.contains("secret") &&
            word.contains("names=<redacted:1>") &&
            word.contains("requested=[$memberId]")
    }
    check("profile cache fields still carry values") {
        profiles.nameFor(groupId) == "profile-secret" &&
            !profiles.needsRequest(groupId)
    }
    val member = GroupMemberRow(
        id = memberId,
        displayName = "Pyn",
        online = false,
        title = "member-title-secret",
        isOwner = true,
        contribution = 512,
        lastLogin = "login-secret",
    )
    check("member row word hides title and login") {
        val word = member.toString()
        !word.contains("secret") &&
            word.contains("displayName=<redacted>") &&
            word.contains("title=<redacted>") &&
            word.contains("lastLogin=<redacted>") &&
            word.contains("contribution=512")
    }
    check("member row fields still carry values") {
        member.title == "member-title-secret" &&
            member.statusMark() == "last seen login-secret"
    }
    val members = VrGroupMembers(
        members = mapOf(
            groupId to listOf(
                GroupMember(
                    memberId, 512, "status-secret",
                    7L, "member-title-secret", true,
                ),
            ),
        ),
        counts = mapOf(groupId to 9),
    )
    check("members store word hides trunk rows") {
        val word = members.toString()
        !word.contains("secret") &&
            word.contains("members=<redacted:1>") &&
            word.contains("counts={$groupId=9}") &&
            members.memberCount(groupId) == 9
    }
    val role = GroupRoleRow(
        id = roleId,
        name = "Officers",
        title = "Officer",
        description = "role-desc-secret",
        memberCount = 3,
        powers = 7L,
    )
    check("role row word hides description") {
        val word = role.toString()
        !word.contains("secret") &&
            word.contains("name=<redacted>") &&
            word.contains("description=<redacted>") &&
            word.contains("memberCount=3")
    }
    check("role row fields still carry values") {
        role.description == "role-desc-secret" &&
            role.rowLine() == "Officers - Officer (3)"
    }
    val roles = VrGroupRoles(
        roles = mapOf(
            groupId to listOf(
                GroupRole(
                    roleId, "Officers", "Officer",
                    "role-desc-secret", 7L, 3,
                ),
            ),
        ),
        counts = mapOf(groupId to 4),
    )
    check("roles store word hides trunk rows") {
        val word = roles.toString()
        !word.contains("secret") &&
            word.contains("roles=<redacted:1>") &&
            word.contains("counts={$groupId=4}") &&
            roles.roleCount(groupId) == 4
    }
    val membersState = GroupMembersPanelState(
        mode = GroupMembersPanelMode.MEMBER,
        members = listOf(member),
        member = member,
        groupName = "Furries",
        listedCount = 1,
        totalCount = 9,
        hasList = true,
        status = "FILTER: member-filter-secret",
        filterQuery = "member-filter-secret",
        matchedCount = 1,
        roles = listOf(role),
        rolesForName = "Pyn",
        rolesFilterQuery = "roles-filter-secret",
        detailFilterQuery = "detail-filter-secret",
        detailPage = 2,
    )
    check("members panel word hides status, queries") {
        val word = membersState.toString()
        !word.contains("secret") &&
            word.contains("members=<redacted:1>") &&
            word.contains("roles=<redacted:1>") &&
            word.contains("status=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains("rolesFilterQuery=<redacted>") &&
            word.contains("detailFilterQuery=<redacted>") &&
            word.contains("totalCount=9") &&
            word.contains("detailPage=2")
    }
    check("members panel fields still carry values") {
        membersState.filterQuery ==
            "member-filter-secret" &&
            membersState.member === member
    }
    val rolesState = GroupRolesPanelState(
        mode = GroupRolesPanelMode.CREATE,
        roles = listOf(role),
        role = role,
        groupName = "Furries",
        listedCount = 1,
        totalCount = 4,
        hasList = true,
        status = "FILTER: roles-filter-secret",
        createName = "create-draft-secret",
        createCursor = 5,
        createLit = true,
        filterQuery = "roles-filter-secret",
        matchedCount = 1,
        descriptionFilterQuery = "desc-filter-secret",
        descriptionPage = 1,
    )
    check("roles panel word hides status, draft, queries") {
        val word = rolesState.toString()
        !word.contains("secret") &&
            word.contains("roles=<redacted:1>") &&
            word.contains("status=<redacted>") &&
            word.contains("createName=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains(
                "descriptionFilterQuery=<redacted>",
            ) &&
            word.contains("createCursor=5") &&
            word.contains("descriptionPage=1")
    }
    check("roles panel fields still carry values") {
        rolesState.createName == "create-draft-secret" &&
            rolesState.role === role
    }
    val search = ClassifiedSearchSearch(
        queryId = UUID(0L, 75L),
        text = "search-text-secret",
        sentAtMs = 99L,
    )
    check("classified search word hides typed text") {
        val word = search.toString()
        !word.contains("secret") &&
            word.contains("text=<redacted>") &&
            word.contains("sentAtMs=99") &&
            search.text == "search-text-secret"
    }
    val reply = ClassifiedSearchReply(
        queryId = UUID(0L, 75L),
        results = listOf(
            DirClassifiedResult(
                adId, "ad-name-secret", 10L, 20L, 50,
            ),
        ),
    )
    check("classified reply word hides trunk ads") {
        val word = reply.toString()
        !word.contains("secret") &&
            word.contains("results=<redacted:1>") &&
            reply.results[0].name == "ad-name-secret"
    }
    val searchState = ClassifiedSearchPanelState(
        rows = listOf(
            ClassifiedSearchRow(adId, "Sofa", 50, 20L),
        ),
        status = "FILTER: ad-filter-secret",
        searching = true,
        filterQuery = "ad-filter-secret",
        matchedCount = 1,
        listedCount = 6,
    )
    check("classified panel word hides status, query") {
        val word = searchState.toString()
        !word.contains("secret") &&
            word.contains("rows=<redacted:1>") &&
            word.contains("status=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains("listedCount=6") &&
            searchState.filterQuery == "ad-filter-secret"
    }
    val detailState = ClassifiedDetailPanelState(
        lines = listOf(
            "NAME: Sofa", "ad-desc-secret",
        ),
        page = 1,
        pageCount = 2,
        status = "ad-status-secret",
        deleteAvailable = true,
        editDraftStanding = true,
    )
    check("classified detail word hides lines, status") {
        val word = detailState.toString()
        !word.contains("secret") &&
            word.contains("lines=<redacted:2>") &&
            word.contains("status=<redacted>") &&
            word.contains("pageCount=2") &&
            detailState.lines[1] == "ad-desc-secret"
    }
    val draft = ClassifiedEditDraft(
        classifiedId = adId,
        name = "draft-name-secret",
        description = "draft-desc-secret",
    )
    check("classified draft word hides unsent text") {
        val word = draft.toString()
        !word.contains("secret") &&
            word.contains("name=<redacted>") &&
            word.contains("description=<redacted>") &&
            draft.name == "draft-name-secret" &&
            draft.description == "draft-desc-secret"
    }
    check("a list of the states hides every text") {
        !listOf(
            profiles, member, members, role, roles,
            membersState, rolesState, search, reply,
            searchState, detailState, draft,
        ).toString().contains("secret")
    }
    check("all twelve words are overridden in source") {
        val xr = "app/src/main/kotlin/app/linkpoint/" +
            "quest/xr/"
        fun overrides(file: String): Int =
            File(seed, xr + file).readText()
                .split("override fun toString").size - 1
        overrides("VrGroupProfile.kt") == 1 &&
            overrides("VrGroupMembers.kt") == 2 &&
            overrides("VrGroupMembersPanel.kt") == 1 &&
            overrides("VrGroupRoles.kt") == 2 &&
            overrides("VrGroupRolesPanel.kt") == 1 &&
            overrides("VrClassifiedSearch.kt") == 2 &&
            overrides("VrClassifiedSearchPanel.kt") == 1 &&
            overrides("VrClassifiedDetailPanel.kt") == 1 &&
            overrides("VrClassifiedEdit.kt") == 1
    }
}
