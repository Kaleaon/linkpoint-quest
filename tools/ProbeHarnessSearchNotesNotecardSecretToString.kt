package app.linkpoint.quest.tools

import app.linkpoint.core.model.DirEventResult
import app.linkpoint.core.model.DirPeopleResult
import app.linkpoint.core.model.DirPlaceResult
import app.linkpoint.quest.xr.AreaSearchFormState
import app.linkpoint.quest.xr.AreaSearchHit
import app.linkpoint.quest.xr.AreaSearchQuery
import app.linkpoint.quest.xr.AreaSearchResultsState
import app.linkpoint.quest.xr.EventSearchPanelState
import app.linkpoint.quest.xr.EventSearchReply
import app.linkpoint.quest.xr.EventSearchSearch
import app.linkpoint.quest.xr.NotecardPanelState
import app.linkpoint.quest.xr.PeopleSearchPanelState
import app.linkpoint.quest.xr.PeopleSearchReply
import app.linkpoint.quest.xr.PeopleSearchRow
import app.linkpoint.quest.xr.PeopleSearchSearch
import app.linkpoint.quest.xr.PlaceSearchPanelState
import app.linkpoint.quest.xr.PlaceSearchReply
import app.linkpoint.quest.xr.PlaceSearchSearch
import app.linkpoint.quest.xr.VrAvatarNotes
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 564 (M6 step 510)
 * lives in its own file, like sections
 * 332-563. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-509 redacted the login,
 * capture, keyboard, conversation,
 * stored-log, script-dialog, friendship,
 * teleport, offer, group, classified,
 * membership, title, group-search and
 * profile types, but the people / place /
 * event / area search, avatar-notes and
 * notecard types still exposed their
 * text: the typed search text and trunk
 * results, the people row's name beside
 * its friend flag, each panel's status
 * and typed filter queries, the area
 * form's typed fields and a hit's name /
 * hover text, the wearer's private notes
 * on residents, and a notecard's title
 * and text. All now stand redacted; the
 * fields still carry the real values.
 * No check claims a search, a note or a
 * notecard was read on a headset. Docs:
 * docs/M6-SEARCH-NOTES-NOTECARD-SECRET-TOSTRING.md.
 */
internal fun searchNotesNotecardSecretToStringChecks(seed: File) {
    // --- 564. M6, people / place / event /
    // area search, avatar-notes and
    // notecard secret toString, step 510
    // (docs/M6-SEARCH-NOTES-NOTECARD-SECRET-TOSTRING.md).
    val queryId = UUID(0L, 91L)
    val avatarId = UUID(0L, 92L)
    val peopleSearch = PeopleSearchSearch(
        queryId, "people-secret", 7L,
    )
    check("people search word hides typed name") {
        val word = peopleSearch.toString()
        !word.contains("secret") &&
            word.contains("name=<redacted>") &&
            word.contains("sentAtMs=7") &&
            peopleSearch.name == "people-secret"
    }
    val peopleReply = PeopleSearchReply(
        queryId,
        listOf(
            DirPeopleResult(
                avatarId, "first-secret",
                "last-secret", true,
            ),
        ),
    )
    check("people reply word hides trunk results") {
        val word = peopleReply.toString()
        !word.contains("secret") &&
            word.contains("results=<redacted:1>") &&
            peopleReply.results[0].firstName ==
            "first-secret"
    }
    val peopleRow = PeopleSearchRow(
        avatarId, "row-secret",
        online = true, isFriend = true,
    )
    check("people row word hides name") {
        val word = peopleRow.toString()
        !word.contains("secret") &&
            word.contains("displayName=<redacted>") &&
            word.contains("isFriend=true") &&
            peopleRow.displayName == "row-secret"
    }
    val peopleState = PeopleSearchPanelState(
        rows = listOf(peopleRow),
        status = "status-secret",
        searching = true,
        filterQuery = "filter-secret",
        matchedCount = 1, listedCount = 6,
    )
    check("people panel word hides status, query") {
        val word = peopleState.toString()
        !word.contains("secret") &&
            word.contains("rows=<redacted:1>") &&
            word.contains("status=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains("listedCount=6") &&
            peopleState.filterQuery == "filter-secret"
    }
    val placeSearch = PlaceSearchSearch(
        queryId, "place-secret", 8L, browse = true,
    )
    check("place search word hides typed text") {
        val word = placeSearch.toString()
        !word.contains("secret") &&
            word.contains("text=<redacted>") &&
            word.contains("browse=true") &&
            placeSearch.text == "place-secret"
    }
    val placeReply = PlaceSearchReply(
        queryId,
        listOf(
            DirPlaceResult(
                avatarId, "place-secret",
                false, false, 1f,
            ),
        ),
        status = 3,
    )
    check("place reply word hides trunk results") {
        val word = placeReply.toString()
        !word.contains("secret") &&
            word.contains("results=<redacted:1>") &&
            word.contains("status=3") &&
            placeReply.results[0].name == "place-secret"
    }
    val placeState = PlaceSearchPanelState(
        status = "status-secret",
        filterQuery = "filter-secret",
        detailFilterQuery = "detail-secret",
        listedCount = 5,
    )
    check("place panel word hides status, queries") {
        val word = placeState.toString()
        !word.contains("secret") &&
            word.contains("rows=<redacted:0>") &&
            word.contains("status=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains("detailFilterQuery=<redacted>") &&
            word.contains("listedCount=5") &&
            placeState.filterQuery == "filter-secret"
    }
    val eventSearch = EventSearchSearch(
        queryId, "event-secret", 9L,
    )
    check("event search word hides typed text") {
        val word = eventSearch.toString()
        !word.contains("secret") &&
            word.contains("text=<redacted>") &&
            word.contains("sentAtMs=9") &&
            eventSearch.text == "event-secret"
    }
    val eventReply = EventSearchReply(
        queryId,
        listOf(
            DirEventResult(
                avatarId, "event-secret", 4L,
                "date-secret", 10L, 0L,
            ),
        ),
        status = 2,
    )
    check("event reply word hides trunk results") {
        val word = eventReply.toString()
        !word.contains("secret") &&
            word.contains("results=<redacted:1>") &&
            word.contains("status=2") &&
            eventReply.results[0].name == "event-secret"
    }
    val eventState = EventSearchPanelState(
        status = "status-secret",
        filterQuery = "filter-secret",
        detailFilterQuery = "detail-secret",
        listedCount = 4,
    )
    check("event panel word hides status, queries") {
        val word = eventState.toString()
        !word.contains("secret") &&
            word.contains("status=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            word.contains("detailFilterQuery=<redacted>") &&
            word.contains("listedCount=4") &&
            eventState.filterQuery == "filter-secret"
    }
    val areaQuery = AreaSearchQuery(
        name = "name-secret",
        ownerName = "owner-secret",
        description = "desc-secret",
    )
    check("area query word hides typed fields") {
        val word = areaQuery.toString()
        !word.contains("secret") &&
            word.contains("name=<redacted>") &&
            word.contains("ownerName=<redacted>") &&
            word.contains("description=<redacted>") &&
            areaQuery.ownerName == "owner-secret"
    }
    val areaHit = AreaSearchHit(
        localId = 11L, fullId = avatarId,
        name = "hit-secret", kind = "prim",
        hoverText = "hover-secret",
        distanceM = 2f, hidden = true,
    )
    check("area hit word hides name, hover text") {
        val word = areaHit.toString()
        !word.contains("secret") &&
            word.contains("name=<redacted>") &&
            word.contains("hoverText=<redacted>") &&
            word.contains("hidden=true") &&
            areaHit.hoverText == "hover-secret"
    }
    val areaForm = AreaSearchFormState(
        name = "name-secret", nameCursor = 3,
        owner = "owner-secret",
        description = "desc-secret",
        status = "status-secret",
    )
    check("area form word hides typed fields") {
        val word = areaForm.toString()
        !word.contains("secret") &&
            word.contains("name=<redacted>") &&
            word.contains("owner=<redacted>") &&
            word.contains("description=<redacted>") &&
            word.contains("status=<redacted>") &&
            word.contains("nameCursor=3") &&
            areaForm.owner == "owner-secret"
    }
    val areaResults = AreaSearchResultsState(
        rows = listOf(areaHit),
        header = "header-secret",
        status = "status-secret",
        filterQuery = "filter-secret",
    )
    check("area results word hides header, query") {
        val word = areaResults.toString()
        !word.contains("secret") &&
            word.contains("rows=<redacted:1>") &&
            word.contains("header=<redacted>") &&
            word.contains("status=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            areaResults.header == "header-secret"
    }
    val notes = VrAvatarNotes(
        entries = mapOf(avatarId to "notes-secret"),
        loading = setOf(queryId),
    )
    check("avatar notes word hides entries") {
        val word = notes.toString()
        !word.contains("secret") &&
            word.contains("entries=<redacted:1>") &&
            word.contains("loading=[$queryId]") &&
            notes.entries[avatarId] == "notes-secret"
    }
    val notecard = NotecardPanelState(
        title = "title-secret",
        text = "text-secret",
        status = "status-secret",
        filterQuery = "filter-secret",
    )
    check("notecard panel word hides title, text") {
        val word = notecard.toString()
        !word.contains("secret") &&
            word.contains("title=<redacted>") &&
            word.contains("text=<redacted>") &&
            word.contains("status=<redacted>") &&
            word.contains("filterQuery=<redacted>") &&
            notecard.text == "text-secret"
    }
    check("a list of the states hides every text") {
        !listOf(
            peopleSearch, peopleReply, peopleRow,
            peopleState, placeSearch, placeReply,
            placeState, eventSearch, eventReply,
            eventState, areaQuery, areaHit,
            areaForm, areaResults, notes, notecard,
        ).toString().contains("secret")
    }
    check("all sixteen words are overridden in source") {
        val xr = "app/src/main/kotlin/app/linkpoint/" +
            "quest/xr/"
        fun overrides(file: String): Int =
            File(seed, xr + file).readText()
                .split("override fun toString").size - 1
        overrides("VrPeopleSearch.kt") == 2 &&
            overrides("VrPeopleSearchPanel.kt") == 2 &&
            overrides("VrPlaceSearch.kt") == 2 &&
            overrides("VrPlaceSearchPanel.kt") == 1 &&
            overrides("VrEventSearch.kt") == 2 &&
            overrides("VrEventSearchPanel.kt") == 1 &&
            overrides("VrAreaSearch.kt") == 2 &&
            overrides("VrAreaSearchPanel.kt") == 2 &&
            overrides("VrAvatarNotes.kt") == 1 &&
            overrides("VrNotecardPanel.kt") == 1
    }
}
