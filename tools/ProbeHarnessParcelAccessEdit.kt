package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.PARCEL_ACCESS_ALLOWED
import app.linkpoint.quest.xr.PARCEL_ACCESS_BANNED
import app.linkpoint.quest.xr.ParcelAccessKind
import app.linkpoint.quest.xr.ParcelAccessListEntry
import app.linkpoint.quest.xr.ParcelAccessPanelHit
import app.linkpoint.quest.xr.ParcelAccessPanelLayout
import app.linkpoint.quest.xr.ParcelAccessPanelState
import app.linkpoint.quest.xr.ParcelAccessRow
import app.linkpoint.quest.xr.VrParcelAccess
import app.linkpoint.quest.xr.parcelAccessFlags
import app.linkpoint.quest.xr.parcelAccessRemoval
import app.linkpoint.quest.xr.renderParcelAccessPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 410 (M6 step 356) lives in
 * its own file, like sections 332-409:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: step 355 landed the parcel access lists
 * read-only and named editing the later chunk —
 * `Messages.parcelAccessListUpdate` (Low 217) sat
 * vendored with no caller. Now a row tap arms its
 * removal, a second tap on the same row sends the
 * whole list back minus that entry (survivors'
 * time/flags intact), and a re-ask lets the grid's
 * fresh reply — never an optimistic local edit —
 * become the truth. Adding stays absent: no
 * resident picker exists on this surface.
 */
internal fun parcelAccessEditChecks() {
    val a = UUID.fromString("11111111-1111-1111-1111-111111111111")
    val b = UUID.fromString("22222222-2222-2222-2222-222222222222")
    val c = UUID.fromString("33333333-3333-3333-3333-333333333333")
    val loaded = VrParcelAccess.EMPTY.markLoading("Heliotrope", 7, "Home")
        .withReply(
            7, PARCEL_ACCESS_ALLOWED,
            listOf(
                ParcelAccessListEntry(a, time = 100, flags = 1L),
                ParcelAccessListEntry(b, time = 200, flags = 2L),
            ),
        )
        .withReply(
            7, PARCEL_ACCESS_BANNED,
            listOf(ParcelAccessListEntry(c, time = 300, flags = 4L)),
        )

    // --- 410. M6, parcel access list editing, step
    // 356 (docs/M6-PARCEL-ACCESS.md).
    check("access removal sends survivors whole, order and terms intact") {
        parcelAccessRemoval(loaded, ParcelAccessKind.ALLOWED, a) ==
            listOf(ParcelAccessListEntry(b, time = 200, flags = 2L))
    }
    check("access removal from banned leaves the allowed list out of it") {
        val remaining = parcelAccessRemoval(loaded, ParcelAccessKind.BANNED, c)
        remaining != null && remaining.isEmpty() &&
            loaded.allowed?.size == 2
    }
    check("access removal of the last entry is an empty list, not null") {
        val single = VrParcelAccess.EMPTY.markLoading("Heliotrope", 7, "Home")
            .withReply(7, PARCEL_ACCESS_ALLOWED, listOf(ParcelAccessListEntry(a)))
            .withReply(7, PARCEL_ACCESS_BANNED, emptyList())
        parcelAccessRemoval(single, ParcelAccessKind.ALLOWED, a) ==
            emptyList<ParcelAccessListEntry>()
    }
    check("access removal refuses while an ask is out") {
        val refreshing = loaded.markLoading("Heliotrope", 7, "Home")
        refreshing.loading &&
            parcelAccessRemoval(refreshing, ParcelAccessKind.ALLOWED, a) == null
    }
    check("access removal refuses an unanswered list") {
        val one = VrParcelAccess.EMPTY.markLoading("Heliotrope", 7, "Home")
            .withReply(7, PARCEL_ACCESS_ALLOWED, listOf(ParcelAccessListEntry(a)))
            .copy(pending = emptySet())
        parcelAccessRemoval(one, ParcelAccessKind.BANNED, c) == null &&
            parcelAccessRemoval(one, ParcelAccessKind.ALLOWED, a) != null
    }
    check("access removal refuses an absent resident or the wrong list") {
        parcelAccessRemoval(loaded, ParcelAccessKind.ALLOWED, c) == null &&
            parcelAccessRemoval(loaded, ParcelAccessKind.BANNED, a) == null
    }
    check("access removal refuses with no parcel named") {
        parcelAccessRemoval(
            VrParcelAccess.EMPTY, ParcelAccessKind.ALLOWED, a,
        ) == null &&
            parcelAccessRemoval(
                loaded.copy(parcelLocalId = -1), ParcelAccessKind.ALLOWED, a,
            ) == null
    }
    check("access removal does not mutate the standing lists") {
        parcelAccessRemoval(loaded, ParcelAccessKind.ALLOWED, a)
        loaded.allowed?.map { it.agentId } == listOf(a, b) &&
            loaded.banned?.map { it.agentId } == listOf(c)
    }
    check("access kind flags ride the trunk table") {
        parcelAccessFlags(ParcelAccessKind.ALLOWED) == PARCEL_ACCESS_ALLOWED &&
            parcelAccessFlags(ParcelAccessKind.BANNED) == PARCEL_ACCESS_BANNED &&
            loaded.entriesFor(ParcelAccessKind.ALLOWED) == loaded.allowed &&
            loaded.entriesFor(ParcelAccessKind.BANNED) == loaded.banned
    }
    check("access reply duplicate keeps the first entry's terms") {
        val s = VrParcelAccess.EMPTY.markLoading("Heliotrope", 7, "Home")
            .withReply(
                7, PARCEL_ACCESS_BANNED,
                listOf(
                    ParcelAccessListEntry(c, time = 300, flags = 4L),
                    ParcelAccessListEntry(c, time = 999, flags = 9L),
                ),
            )
        s.banned == listOf(ParcelAccessListEntry(c, time = 300, flags = 4L))
    }
    check("access row hits name their visible index, edges miss") {
        ParcelAccessPanelLayout.itemAt(0.5f, 0.21f) ==
            ParcelAccessPanelHit.Row(0) &&
            ParcelAccessPanelLayout.itemAt(0.5f, 0.64f) ==
            ParcelAccessPanelHit.Row(8) &&
            ParcelAccessPanelLayout.itemAt(0.02f, 0.30f) == null &&
            ParcelAccessPanelLayout.itemAt(0.5f, 0.70f) ==
            ParcelAccessPanelHit.AddBanned &&
            ParcelAccessPanelLayout.rowRect(0).contains(0.5f, 0.21f) &&
            !ParcelAccessPanelLayout.rowRect(0).contains(0.5f, 0.30f)
    }
    check("access armed row renders apart from the standing rows") {
        val standing = renderParcelAccessPanelPixels(
            ParcelAccessPanelState(access = loaded, names = mapOf(a to "Joe")),
            1024, 512,
        )
        val armed = renderParcelAccessPanelPixels(
            ParcelAccessPanelState(
                access = loaded,
                names = mapOf(a to "Joe"),
                pendingRemoval = ParcelAccessRow(ParcelAccessKind.ALLOWED, a),
            ), 1024, 512,
        )
        val again = renderParcelAccessPanelPixels(
            ParcelAccessPanelState(access = loaded, names = mapOf(a to "Joe")),
            1024, 512,
        )
        !standing.contentEquals(armed) && standing.contentEquals(again)
    }
}
