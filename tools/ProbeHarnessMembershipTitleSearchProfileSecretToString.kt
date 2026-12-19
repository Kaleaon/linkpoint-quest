package app.linkpoint.quest.tools

import app.linkpoint.core.model.AvatarClassifiedDetail
import app.linkpoint.core.model.AvatarClassifiedSummary
import app.linkpoint.core.model.AvatarPickDetail
import app.linkpoint.core.model.AvatarPickSummary
import app.linkpoint.core.model.DirGroupResult
import app.linkpoint.core.model.GroupTitleChoice
import app.linkpoint.quest.xr.GroupSearchPanelState
import app.linkpoint.quest.xr.GroupSearchReply
import app.linkpoint.quest.xr.GroupSearchRow
import app.linkpoint.quest.xr.GroupSearchSearch
import app.linkpoint.quest.xr.GroupTitlePanelState
import app.linkpoint.quest.xr.GroupTitleRow
import app.linkpoint.quest.xr.MembershipEntry
import app.linkpoint.quest.xr.MembershipPanelMode
import app.linkpoint.quest.xr.MembershipPanelState
import app.linkpoint.quest.xr.MembershipRow
import app.linkpoint.quest.xr.ProfileEntry
import app.linkpoint.quest.xr.ProfileListTab
import app.linkpoint.quest.xr.ProfilePanelState
import app.linkpoint.quest.xr.VrGroupTitles
import app.linkpoint.quest.xr.VrMembership
import app.linkpoint.quest.xr.VrProfile
import app.linkpoint.quest.xr.VrProfileLists
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 563 (M6 step 509)
 * lives in its own file, like sections
 * 332-562. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-508 redacted the login,
 * capture, keyboard, conversation,
 * stored-log, script-dialog, friendship,
 * teleport, offer, group notice / invite
 * and group / classified types, but the
 * membership / titles / group-search and
 * profile picks / classifieds types still
 * exposed their text: the membership
 * entry / row / store the groups the
 * wearer is in, the membership panel a
 * status plus pay draft, title label and
 * filter query, the title row / store /
 * panel the wearer's titles plus a status
 * and filter query, the group search its
 * typed name, the reply the trunk groups,
 * the search panel a status plus filter
 * query, the profile lists store the trunk
 * pick / ad summaries, the profile entry
 * its about / first-life text, birth date
 * and URL, the profile store the opened
 * profiles, and the profile panel a
 * status, drafts, filter query, private
 * notes, list names and open pick /
 * classified records. All now stand
 * redacted; the fields still carry the
 * real values. No check claims a group or
 * a profile was read on a headset. Docs:
 * docs/M6-MEMBERSHIP-TITLE-SEARCH-PROFILE-SECRET-TOSTRING.md.
 */
internal fun membershipTitleSearchProfileSecretToStringChecks(seed: File) {
    // --- 563. M6, membership / titles /
    // group-search and profile picks /
    // classifieds secret toString, step 509
    // (docs/M6-MEMBERSHIP-TITLE-SEARCH-PROFILE-SECRET-TOSTRING.md).
    val groupId = UUID(0L, 81L)
    val roleId = UUID(0L, 82L)
    val avatarId = UUID(0L, 83L)
    val entry = MembershipEntry(
        id = groupId,
        name = "membership-secret",
        acceptNotices = false,
        listInProfile = false,
    )
    check("membership entry word hides group name") {
        val word = entry.toString()
        !word.contains("secret") &&
            word.contains("name=<redacted>") &&
            word.contains("listInProfile=false") &&
            entry.name == "membership-secret"
    }
    val membership = VrMembership(
        entries = mapOf(groupId to entry),
    )
    check("membership store word hides entries") {
        val word = membership.toString()
        !word.contains("secret") &&
            word.contains("entries=<redacted:1>") &&
            membership.count == 1
    }
    val row = MembershipRow(
        id = groupId,
        displayName = "row-secret",
        isActive = true,
    )
    check("membership row word hides group name") {
        val word = row.toString()
        !word.contains("secret") &&
            word.contains("displayName=<redacted>") &&
            word.contains("isActive=true") &&
            row.displayName == "row-secret"
    }
    val membershipState = MembershipPanelState(
        mode = MembershipPanelMode.DETAIL,
        rows = listOf(row),
        row = row,
        status = "status-secret",
        payDraft = "pay-secret",
        titleLabel = "TITLE: title-secret",
        filterQuery = "filter-secret",
        listedCount = 1,
        totalCount = 4,
    )
    check("membership panel word hides typed text") {
        val word = membershipState.toString()
        !word.contains("secret") &&
            word.contains("rows=<redacted:1>") &&
            word.contains("status=<redacted>") &&
            word.contains("payDraft=<redacted>") &&
            word.contains("titleLabel=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains("totalCount=4") &&
            membershipState.filterQuery == "filter-secret"
    }
    val titleRow = GroupTitleRow(
        title = "title-secret",
        roleId = roleId,
        selected = true,
    )
    check("title row word hides title") {
        val word = titleRow.toString()
        !word.contains("secret") &&
            word.contains("title=<redacted>") &&
            word.contains("selected=true") &&
            titleRow.title == "title-secret"
    }
    val titles = VrGroupTitles(
        titles = mapOf(
            groupId to listOf(
                GroupTitleChoice("title-secret", roleId, true),
            ),
        ),
    )
    check("titles store word hides trunk choices") {
        val word = titles.toString()
        !word.contains("secret") &&
            word.contains("titles=<redacted:1>") &&
            titles.selectedTitle(groupId) == "title-secret"
    }
    val titleState = GroupTitlePanelState(
        groupName = "Group",
        rows = listOf(titleRow),
        status = "status-secret",
        hasList = true,
        filterQuery = "filter-secret",
        listedCount = 3,
        matchedCount = 1,
    )
    check("title panel word hides status, query") {
        val word = titleState.toString()
        !word.contains("secret") &&
            word.contains("rows=<redacted:1>") &&
            word.contains("status=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains("listedCount=3") &&
            titleState.filterQuery == "filter-secret"
    }
    val search = GroupSearchSearch(
        queryId = groupId,
        name = "search-secret",
        sentAtMs = 7L,
    )
    check("group search word hides typed name") {
        val word = search.toString()
        !word.contains("secret") &&
            word.contains("name=<redacted>") &&
            word.contains("sentAtMs=7") &&
            search.name == "search-secret"
    }
    val reply = GroupSearchReply(
        queryId = groupId,
        results = listOf(
            DirGroupResult(groupId, "group-secret", 9, 1f),
        ),
    )
    check("group reply word hides trunk groups") {
        val word = reply.toString()
        !word.contains("secret") &&
            word.contains("results=<redacted:1>") &&
            reply.results[0].groupName == "group-secret"
    }
    val searchState = GroupSearchPanelState(
        rows = listOf(
            GroupSearchRow(groupId, "Group", 9),
        ),
        status = "FILTER: filter-secret",
        searching = true,
        filterQuery = "filter-secret",
        matchedCount = 1,
        listedCount = 6,
    )
    check("group search panel hides status, query") {
        val word = searchState.toString()
        !word.contains("secret") &&
            word.contains("rows=<redacted:1>") &&
            word.contains("status=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains("listedCount=6") &&
            searchState.filterQuery == "filter-secret"
    }
    val lists = VrProfileLists(
        picks = mapOf(
            avatarId to listOf(
                AvatarPickSummary(groupId, "pick-secret"),
            ),
        ),
        classifieds = mapOf(
            avatarId to listOf(
                AvatarClassifiedSummary(roleId, "ad-secret"),
            ),
        ),
        picksLoading = setOf(avatarId),
    )
    check("profile lists word hides trunk summaries") {
        val word = lists.toString()
        !word.contains("secret") &&
            word.contains("picks=<redacted:1>") &&
            word.contains("classifieds=<redacted:1>") &&
            word.contains("picksLoading=[$avatarId]") &&
            lists.picksFor(avatarId)?.get(0)?.name ==
            "pick-secret"
    }
    val profile = ProfileEntry(
        avatarId = avatarId,
        aboutText = "about-secret",
        bornOn = "born-secret",
        partnerId = UUID(0L, 0L),
        profileUrl = "url-secret",
        imageId = groupId,
        flAboutText = "fl-secret",
        flags = 3L,
    )
    check("profile entry word hides own text") {
        val word = profile.toString()
        !word.contains("secret") &&
            word.contains("aboutText=<redacted>") &&
            word.contains("bornOn=<redacted>") &&
            word.contains("profileUrl=<redacted>") &&
            word.contains("flAboutText=<redacted>") &&
            word.contains("flags=3") &&
            profile.aboutText == "about-secret"
    }
    val profiles = VrProfile(
        entries = mapOf(avatarId to profile),
        loading = setOf(groupId),
    )
    check("profile store word hides entries") {
        val word = profiles.toString()
        !word.contains("secret") &&
            word.contains("entries=<redacted:1>") &&
            word.contains("loading=[$groupId]") &&
            profiles.entryFor(avatarId) == profile
    }
    val panel = ProfilePanelState(
        displayName = "Pyn",
        entry = profile,
        status = "status-secret",
        payDraft = "pay-secret",
        aboutDraft = "about-draft-secret",
        urlDraft = "url-draft-secret",
        firstLifeDraft = "fl-draft-secret",
        aboutFilterQuery = "filter-secret",
        showNotes = true,
        notesText = "notes-secret",
        listTab = ProfileListTab.PICKS,
        picksNames = listOf("pick-secret"),
        classifiedsNames = listOf("ad-secret"),
        pickDetailOpen = true,
        pickDetail = AvatarPickDetail(
            groupId, avatarId, false, roleId,
            "pick-secret", "pick-desc-secret",
            UUID(0L, 0L), "user-secret",
            "orig-secret", "sim-secret",
            1.0, 2.0, 3.0, 0, true,
        ),
        classifiedDetailOpen = true,
        classifiedDetail = AvatarClassifiedDetail(
            roleId, avatarId, 1L, 2L, 0,
            "ad-secret", "ad-desc-secret",
            groupId, 0L, UUID(0L, 0L),
            "sim-secret", 1.0, 2.0, 3.0,
            "parcel-secret", 0, 50,
        ),
    )
    check("profile panel word hides drafts, notes") {
        val word = panel.toString()
        !word.contains("secret") &&
            word.contains("status=<redacted>") &&
            word.contains("payDraft=<redacted>") &&
            word.contains("aboutDraft=<redacted>") &&
            word.contains("urlDraft=<redacted>") &&
            word.contains("firstLifeDraft=<redacted>") &&
            word.contains("aboutFilterQuery=<redacted>") &&
            word.contains("notesText=<redacted>") &&
            panel.notesText == "notes-secret"
    }
    check("profile panel word hides list records") {
        val word = panel.toString()
        word.contains("picksNames=<redacted:1>") &&
            word.contains("classifiedsNames=<redacted:1>") &&
            word.contains("pickDetail=<redacted>") &&
            word.contains("classifiedDetail=<redacted>") &&
            word.contains("displayName=Pyn") &&
            panel.picksNames?.get(0) == "pick-secret"
    }
    check("a list of the states hides every text") {
        !listOf(
            entry, membership, row, membershipState,
            titleRow, titles, titleState, search,
            reply, searchState, lists, profile,
            profiles, panel,
        ).toString().contains("secret")
    }
    check("all fourteen words are overridden in source") {
        val xr = "app/src/main/kotlin/app/linkpoint/" +
            "quest/xr/"
        fun overrides(file: String): Int =
            File(seed, xr + file).readText()
                .split("override fun toString").size - 1
        overrides("VrGroupMembership.kt") == 2 &&
            overrides("VrGroupMembershipPanel.kt") == 2 &&
            overrides("VrGroupTitles.kt") == 2 &&
            overrides("VrGroupTitlePanel.kt") == 1 &&
            overrides("VrGroupSearch.kt") == 2 &&
            overrides("VrGroupSearchPanel.kt") == 1 &&
            overrides("VrProfileLists.kt") == 1 &&
            overrides("VrProfile.kt") == 2 &&
            overrides("VrProfilePanel.kt") == 1
    }
}
