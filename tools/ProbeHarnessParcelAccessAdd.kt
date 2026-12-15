package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.FRIEND_ADD_SEARCH_TIMEOUT_MS
import app.linkpoint.quest.xr.PARCEL_ACCESS_ALLOWED
import app.linkpoint.quest.xr.PARCEL_ACCESS_BANNED
import app.linkpoint.quest.xr.PARCEL_ACCESS_LIST_MAX
import app.linkpoint.quest.xr.ParcelAccessAddSearch
import app.linkpoint.quest.xr.ParcelAccessKind
import app.linkpoint.quest.xr.ParcelAccessListEntry
import app.linkpoint.quest.xr.ParcelAccessPanelHit
import app.linkpoint.quest.xr.ParcelAccessPanelLayout
import app.linkpoint.quest.xr.ParcelAccessPanelState
import app.linkpoint.quest.xr.VrParcelAccess
import app.linkpoint.quest.xr.parcelAccessAddRefusal
import app.linkpoint.quest.xr.parcelAccessAddSentLine
import app.linkpoint.quest.xr.parcelAccessAddTimedOut
import app.linkpoint.quest.xr.parcelAccessAddition
import app.linkpoint.quest.xr.renderParcelAccessPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 416 (M6 step 362) lives in
 * its own file, like sections 332-415:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: step 356 left the parcel access lists
 * removal-only — no resident picker on this
 * surface to name who to add. Now ADD ALLOWED /
 * ADD BANNED arm the friend-add name resolution
 * (cache, else people-directory exact match) and
 * the resolved id rides the whole-list update
 * plus the new entry, send-first, the re-asked
 * reply the truth.
 */
internal fun parcelAccessAddChecks() {
    val a = UUID.randomUUID()
    val b = UUID.randomUUID()
    val c = UUID.randomUUID()
    val loaded = VrParcelAccess.EMPTY.markLoading("Heliotrope", 7, "Home")
        .withReply(
            7, PARCEL_ACCESS_ALLOWED,
            listOf(ParcelAccessListEntry(a, time = 300, flags = 4L)),
        )
        .withReply(
            7, PARCEL_ACCESS_BANNED,
            listOf(ParcelAccessListEntry(b, time = 60, flags = 1L)),
        )

    // --- 416. M6, parcel access adding, step 362
    // (docs/M6-PARCEL-ACCESS.md).
    check("addition appends the new entry, survivors keep time/flags") {
        parcelAccessAddition(loaded, ParcelAccessKind.ALLOWED, c) ==
            listOf(
                ParcelAccessListEntry(a, time = 300, flags = 4L),
                ParcelAccessListEntry(c),
            ) &&
            parcelAccessAddRefusal(loaded, ParcelAccessKind.ALLOWED, c) ==
            null
    }
    check("addition to banned leaves allowed untouched") {
        parcelAccessAddition(loaded, ParcelAccessKind.BANNED, c) ==
            listOf(
                ParcelAccessListEntry(b, time = 60, flags = 1L),
                ParcelAccessListEntry(c),
            ) &&
            loaded.allowed == listOf(ParcelAccessListEntry(a, 300, 4L))
    }
    check("already listed refuses by list name, no duplicate sent") {
        parcelAccessAddRefusal(loaded, ParcelAccessKind.ALLOWED, a) ==
            "ALREADY ON ALLOWED LIST" &&
            parcelAccessAddition(loaded, ParcelAccessKind.ALLOWED, a) ==
            null &&
            parcelAccessAddRefusal(loaded, ParcelAccessKind.BANNED, b) ==
            "ALREADY ON BANNED LIST"
    }
    check("listed on the other list does not block this one") {
        parcelAccessAddition(loaded, ParcelAccessKind.BANNED, a) != null &&
            parcelAccessAddition(loaded, ParcelAccessKind.ALLOWED, b) != null
    }
    check("unanswered list refuses, never replaced by one entry") {
        val half = VrParcelAccess.EMPTY.markLoading("Heliotrope", 7, "Home")
            .withReply(7, PARCEL_ACCESS_ALLOWED, emptyList())
        // Banned still out: the ask-out refusal wins
        // for both lists while pending stands.
        parcelAccessAddRefusal(half, ParcelAccessKind.BANNED, c) ==
            "ASK STILL OUT - WAIT" &&
            parcelAccessAddition(half, ParcelAccessKind.BANNED, c) == null
    }
    check("answered-empty list takes its first entry") {
        val empty = VrParcelAccess.EMPTY.markLoading("Heliotrope", 7, "Home")
            .withReply(7, PARCEL_ACCESS_ALLOWED, emptyList())
            .withReply(7, PARCEL_ACCESS_BANNED, emptyList())
        parcelAccessAddition(empty, ParcelAccessKind.BANNED, c) ==
            listOf(ParcelAccessListEntry(c))
    }
    check("no parcel named refuses NO PARCEL YET, zero id NO PERSON ID") {
        parcelAccessAddRefusal(
            VrParcelAccess.EMPTY, ParcelAccessKind.ALLOWED, c,
        ) == "NO PARCEL YET" &&
            parcelAccessAddRefusal(
                loaded, ParcelAccessKind.ALLOWED, UUID(0, 0),
            ) == "NO PERSON ID" &&
            parcelAccessAddition(
                loaded, ParcelAccessKind.ALLOWED, UUID(0, 0),
            ) == null
    }
    check("full list refuses at the wire cap, one under still adds") {
        val full = VrParcelAccess.EMPTY.markLoading("Heliotrope", 7, "Home")
            .withReply(
                7, PARCEL_ACCESS_ALLOWED,
                (1..PARCEL_ACCESS_LIST_MAX).map {
                    ParcelAccessListEntry(UUID.randomUUID())
                },
            )
            .withReply(7, PARCEL_ACCESS_BANNED, emptyList())
        val oneUnder = VrParcelAccess.EMPTY.markLoading("Heliotrope", 7, "Home")
            .withReply(
                7, PARCEL_ACCESS_ALLOWED,
                (1 until PARCEL_ACCESS_LIST_MAX).map {
                    ParcelAccessListEntry(UUID.randomUUID())
                },
            )
            .withReply(7, PARCEL_ACCESS_BANNED, emptyList())
        PARCEL_ACCESS_LIST_MAX == 255 &&
            parcelAccessAddRefusal(full, ParcelAccessKind.ALLOWED, c) ==
            "LIST FULL (255)" &&
            parcelAccessAddition(oneUnder, ParcelAccessKind.ALLOWED, c)
                ?.size == PARCEL_ACCESS_LIST_MAX
    }
    check("band thirds hit add allowed, add banned, refresh; gaps miss") {
        val aa = ParcelAccessPanelLayout.addAllowedButton
        val ab = ParcelAccessPanelLayout.addBannedButton
        val rf = ParcelAccessPanelLayout.refreshButton
        ParcelAccessPanelLayout.itemAt(aa.x + aa.w / 2, aa.y + aa.h / 2) ==
            ParcelAccessPanelHit.AddAllowed &&
            ParcelAccessPanelLayout.itemAt(ab.x + ab.w / 2, ab.y + ab.h / 2) ==
            ParcelAccessPanelHit.AddBanned &&
            ParcelAccessPanelLayout.itemAt(rf.x + rf.w / 2, rf.y + rf.h / 2) ==
            ParcelAccessPanelHit.Refresh &&
            aa.y == ab.y && ab.y == rf.y && aa.h == rf.h &&
            ParcelAccessPanelLayout.itemAt(
                (aa.x + aa.w + ab.x) / 2, aa.y + aa.h / 2,
            ) == null &&
            ParcelAccessPanelLayout.itemAt(
                (ab.x + ab.w + rf.x) / 2, aa.y + aa.h / 2,
            ) == null
    }
    check("footer quarters after the return split") {
        ParcelAccessPanelLayout.prevButton.x == 0.0469f &&
            ParcelAccessPanelLayout.returnButton.x == 0.2788f &&
            ParcelAccessPanelLayout.backButton.x == 0.5107f &&
            ParcelAccessPanelLayout.nextButton.x == 0.7422f &&
            ParcelAccessPanelLayout.backButton.y == 0.7656f
    }
    check("armed and searching renders apart from standing") {
        val standing = renderParcelAccessPanelPixels(
            ParcelAccessPanelState(access = loaded), 1024, 512,
        )
        val armed = renderParcelAccessPanelPixels(
            ParcelAccessPanelState(
                access = loaded,
                addArmedKind = ParcelAccessKind.BANNED,
            ),
            1024, 512,
        )
        val searching = renderParcelAccessPanelPixels(
            ParcelAccessPanelState(
                access = loaded,
                addArmedKind = ParcelAccessKind.BANNED,
                addSearching = true,
            ),
            1024, 512,
        )
        standing.size == 1024 * 512 * 4 &&
            !standing.contentEquals(armed) &&
            !armed.contentEquals(searching)
    }
    check("search carries kind and parcel, ages out at fifteen seconds") {
        val search = ParcelAccessAddSearch(
            UUID.randomUUID(), ParcelAccessKind.BANNED,
            "Heliotrope", 7, "Joe Resident", 1_000L,
        )
        search.kind == ParcelAccessKind.BANNED &&
            search.parcelLocalId == 7 &&
            !parcelAccessAddTimedOut(
                search, 1_000L + FRIEND_ADD_SEARCH_TIMEOUT_MS - 1,
            ) &&
            parcelAccessAddTimedOut(
                search, 1_000L + FRIEND_ADD_SEARCH_TIMEOUT_MS,
            ) &&
            !parcelAccessAddTimedOut(null, Long.MAX_VALUE) &&
            parcelAccessAddSentLine("Joe Resident", ParcelAccessKind.BANNED) ==
            "ADD SENT: Joe Resident TO BANNED"
    }
}
