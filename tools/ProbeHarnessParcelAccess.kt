package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.PARCEL_ACCESS_ALLOWED
import app.linkpoint.quest.xr.PARCEL_ACCESS_BANNED
import app.linkpoint.quest.xr.ParcelAccessKind
import app.linkpoint.quest.xr.ParcelAccessListEntry
import app.linkpoint.quest.xr.ParcelAccessPanelHit
import app.linkpoint.quest.xr.ParcelAccessPanelLayout
import app.linkpoint.quest.xr.ParcelAccessPanelState
import app.linkpoint.quest.xr.TeleportPanelItem
import app.linkpoint.quest.xr.TeleportPanelLayout
import app.linkpoint.quest.xr.VrParcelAccess
import app.linkpoint.quest.xr.listedParcelAccessRows
import app.linkpoint.quest.xr.parcelAccessCountsLine
import app.linkpoint.quest.xr.parcelAccessPageCount
import app.linkpoint.quest.xr.parcelAccessPageRows
import app.linkpoint.quest.xr.parcelAccessParcelLine
import app.linkpoint.quest.xr.parcelAccessRowLine
import app.linkpoint.quest.xr.renderParcelAccessPanelPixels
import java.util.UUID

/**
 * ProbeHarness section 409 (M6 step 355) lives in
 * its own file, like sections 332-408:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: Messages.parcelAccessListRequest (Low
 * 215) and the ParcelAccessListReply (Low 216)
 * decode sat vendored with no caller and no
 * dispatch arm — the flat viewer asks for both
 * lists when its parcel tools open, this shell
 * could not read who may enter or who is banned
 * from the parcel it stood in. Now the teleport
 * HISTORY band thirds for ACCESS, opening asks
 * for both lists at once, and the view shows the
 * parcel, the counts and the rows paged nine at a
 * time with REFRESH re-asking.
 */
internal fun parcelAccessChecks() {
    val a = UUID.fromString("11111111-1111-1111-1111-111111111111")
    val b = UUID.fromString("22222222-2222-2222-2222-222222222222")
    val c = UUID.fromString("33333333-3333-3333-3333-333333333333")
    // Step 356: replies carry whole entries now.
    fun entry(id: UUID) = ParcelAccessListEntry(id)

    // --- 409. M6, the parcel access lists, step 355
    // (docs/M6-PARCEL-ACCESS.md).
    check("access starts empty, ask marks both lists pending for its parcel") {
        val s = VrParcelAccess.EMPTY.markLoading("Heliotrope", 7, "Home")
        VrParcelAccess.EMPTY.allowed == null &&
            s.loading && !s.failed && !s.answered &&
            s.pending == setOf(PARCEL_ACCESS_ALLOWED, PARCEL_ACCESS_BANNED) &&
            s.regionName == "Heliotrope" && s.parcelLocalId == 7 &&
            s.parcelName == "Home"
    }
    check("access replies land list by list, loading until both answered") {
        val one = VrParcelAccess.EMPTY.markLoading("Heliotrope", 7, "Home")
            .withReply(7, PARCEL_ACCESS_ALLOWED, listOf(entry(a), entry(b)))
        val both = one.withReply(7, PARCEL_ACCESS_BANNED, listOf(entry(c)))
        one.allowed?.map { it.agentId } == listOf(a, b) && one.banned == null && one.loading &&
            one.answered &&
            both.banned?.map { it.agentId } == listOf(c) && !both.loading && !both.failed
    }
    check("access reply drops duplicates and the zero id, keeps grid order") {
        val s = VrParcelAccess.EMPTY.markLoading("Heliotrope", 7, "Home")
            .withReply(7, PARCEL_ACCESS_ALLOWED, listOf(entry(b), entry(a), entry(b), entry(UUID(0, 0))))
        s.allowed?.map { it.agentId } == listOf(b, a)
    }
    check("access reply for another parcel or unknown flags is ignored whole") {
        val s = VrParcelAccess.EMPTY.markLoading("Heliotrope", 7, "Home")
            .withReply(8, PARCEL_ACCESS_ALLOWED, listOf(entry(a)))
            .withReply(7, 4L, listOf(entry(a)))
        s.allowed == null && s.banned == null && s.loading
    }
    check("access re-ask on the same parcel keeps lists, elsewhere drops them") {
        val loaded = VrParcelAccess.EMPTY.markLoading("Heliotrope", 7, "Home")
            .withReply(7, PARCEL_ACCESS_ALLOWED, listOf(entry(a)))
            .withReply(7, PARCEL_ACCESS_BANNED, emptyList())
        val same = loaded.markLoading("Heliotrope", 7, "")
        val moved = loaded.markLoading("Heliotrope", 9, "Next")
        val teleported = loaded.markLoading("Elsewhere", 7, "Home")
        same.allowed?.map { it.agentId } == listOf(a) && same.loading && same.parcelName == "Home" &&
            moved.allowed == null && moved.banned == null &&
            moved.parcelLocalId == 9 && moved.parcelName == "Next" &&
            teleported.allowed == null && teleported.regionName == "Elsewhere"
    }
    check("access failed ask keeps lists, clears pending, names the failure") {
        val s = VrParcelAccess.EMPTY.markLoading("Heliotrope", 7, "Home")
            .withReply(7, PARCEL_ACCESS_ALLOWED, listOf(entry(a)))
            .markLoading("Heliotrope", 7, "Home").markFailed()
        s.allowed?.map { it.agentId } == listOf(a) && s.failed && !s.loading
    }
    check("access rows list allowed then banned, each naming its list") {
        val s = VrParcelAccess.EMPTY.markLoading("Heliotrope", 7, "Home")
            .withReply(7, PARCEL_ACCESS_BANNED, listOf(entry(c)))
            .withReply(7, PARCEL_ACCESS_ALLOWED, listOf(entry(a), entry(b)))
        val rows = listedParcelAccessRows(s)
        rows.map { it.agentId } == listOf(a, b, c) &&
            rows[0].kind == ParcelAccessKind.ALLOWED &&
            rows[2].kind == ParcelAccessKind.BANNED &&
            parcelAccessRowLine(rows[0], "Joe Resident") == "ALLOWED: Joe Resident" &&
            parcelAccessRowLine(rows[2], "") == "BANNED: Resident"
    }
    check("access lines name the parcel and counts, unanswered reads question mark") {
        val one = VrParcelAccess.EMPTY.markLoading("Heliotrope", 7, "")
            .withReply(7, PARCEL_ACCESS_ALLOWED, listOf(entry(a), entry(b)))
        parcelAccessParcelLine("Home") == "PARCEL: Home" &&
            parcelAccessParcelLine("") == "PARCEL: -" &&
            parcelAccessCountsLine(one) == "ALLOWED 2  BANNED ?" &&
            parcelAccessCountsLine(
                one.withReply(7, PARCEL_ACCESS_BANNED, emptyList()),
            ) == "ALLOWED 2  BANNED 0"
    }
    check("access paging runs nine a page and clamps past either end") {
        val ids = (1..20).map { UUID(it.toLong(), it.toLong()) }
        val s = VrParcelAccess.EMPTY.markLoading("Heliotrope", 7, "Home")
            .withReply(7, PARCEL_ACCESS_ALLOWED, ids.map { entry(it) })
            .withReply(7, PARCEL_ACCESS_BANNED, emptyList())
        val rows = listedParcelAccessRows(s)
        parcelAccessPageCount(0) == 1 && parcelAccessPageCount(9) == 1 &&
            parcelAccessPageCount(20) == 3 &&
            parcelAccessPageRows(rows, 0).size == 9 &&
            parcelAccessPageRows(rows, 2).size == 2 &&
            parcelAccessPageRows(rows, 99) == parcelAccessPageRows(rows, 2) &&
            parcelAccessPageRows(rows, -1) == parcelAccessPageRows(rows, 0)
    }
    check("access panel hits refresh, prev, next and back, gaps miss") {
        ParcelAccessPanelLayout.itemAt(0.5f, 0.70f) ==
            ParcelAccessPanelHit.AddBanned &&
            ParcelAccessPanelLayout.itemAt(0.15f, 0.80f) ==
            ParcelAccessPanelHit.Prev &&
            ParcelAccessPanelLayout.itemAt(0.38f, 0.80f) ==
            ParcelAccessPanelHit.ReturnOthers &&
            ParcelAccessPanelLayout.itemAt(0.61f, 0.80f) ==
            ParcelAccessPanelHit.Back &&
            ParcelAccessPanelLayout.itemAt(0.85f, 0.80f) ==
            ParcelAccessPanelHit.Next &&
            ParcelAccessPanelLayout.itemAt(0.5f, 0.30f) ==
            ParcelAccessPanelHit.Row(1) &&
            ParcelAccessPanelLayout.itemAt(0.5f, 0.19f) == null &&
            ParcelAccessPanelLayout.itemAt(Float.NaN, 0.70f) == null
    }
    check("access teleport band thirds: history, covenant, access") {
        TeleportPanelLayout.itemAt(0.19f, 0.70f) == TeleportPanelItem.HISTORY &&
            TeleportPanelLayout.itemAt(0.50f, 0.70f) == TeleportPanelItem.COVENANT &&
            TeleportPanelLayout.itemAt(0.81f, 0.70f) == TeleportPanelItem.ACCESS &&
            TeleportPanelLayout.itemAt(0.34f, 0.70f) == null &&
            TeleportPanelLayout.itemAt(0.66f, 0.70f) == null
    }
    check("access render draws rows, loading differs from loaded and empty") {
        val loaded = renderParcelAccessPanelPixels(
            ParcelAccessPanelState(
                access = VrParcelAccess.EMPTY.markLoading("Heliotrope", 7, "Home")
                    .withReply(7, PARCEL_ACCESS_ALLOWED, listOf(entry(a)))
                    .withReply(7, PARCEL_ACCESS_BANNED, listOf(entry(c))),
                names = mapOf(a to "Joe Resident"),
            ), 1024, 512,
        )
        val loading = renderParcelAccessPanelPixels(
            ParcelAccessPanelState(
                access = VrParcelAccess.EMPTY.markLoading("Heliotrope", 7, "Home"),
            ), 1024, 512,
        )
        val empty = renderParcelAccessPanelPixels(
            ParcelAccessPanelState(
                access = VrParcelAccess.EMPTY.markLoading("Heliotrope", 7, "Home")
                    .withReply(7, PARCEL_ACCESS_ALLOWED, emptyList())
                    .withReply(7, PARCEL_ACCESS_BANNED, emptyList()),
            ), 1024, 512,
        )
        loaded.size == 1024 * 512 * 4 &&
            !loaded.contentEquals(loading) &&
            !empty.contentEquals(loading) &&
            !loaded.contentEquals(empty)
    }
}
