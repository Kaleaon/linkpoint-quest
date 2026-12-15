package app.linkpoint.quest.tools

import app.linkpoint.core.model.AvatarPickDetail
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Msg
import app.linkpoint.core.net.Outgoing
import app.linkpoint.core.net.Received
import app.linkpoint.core.net.WireReader
import app.linkpoint.core.net.WireWriter
import app.linkpoint.quest.session.RegionCircuit
import app.linkpoint.quest.session.RegionConnect
import app.linkpoint.quest.session.RegionConnectResult
import app.linkpoint.quest.session.RegionFacts
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.xr.PICK_DETAIL_TIMEOUT_MS
import app.linkpoint.quest.xr.PickDetailFetch
import app.linkpoint.quest.xr.ProfileEntry
import app.linkpoint.quest.xr.ProfileListTab
import app.linkpoint.quest.xr.ProfilePanelHit
import app.linkpoint.quest.xr.ProfilePanelLayout
import app.linkpoint.quest.xr.ProfilePanelState
import app.linkpoint.quest.xr.pickDetailAnswers
import app.linkpoint.quest.xr.pickDetailBlockText
import app.linkpoint.quest.xr.pickDetailPositionText
import app.linkpoint.quest.xr.pickDetailTimedOut
import app.linkpoint.quest.xr.profileAboutLabel
import app.linkpoint.quest.xr.profileListEntryAtLine
import app.linkpoint.quest.xr.renderProfilePanelPixels
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.runBlocking

/**
 * ProbeHarness section 435 (M6 step 381) lives in
 * its own file, like sections 332-434:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: step 380's picks list was read-only — a
 * pick's name stood numbered and tapping it did
 * nothing. PickInfoReply (Low 184) and the
 * AvatarPickDetail model sat vendored and
 * undispatched, and the request builder is
 * base-only. Now a tap on a numbered pick line asks
 * over the base's GenericMessage shape and the
 * detail stands in the ABOUT block. Docs:
 * docs/M6-PICK-DETAIL.md.
 */
private class PickDetailFakeCircuit : RegionCircuit {
    val sent = java.util.concurrent.CopyOnWriteArrayList<Outgoing>()
    private val _messages = MutableSharedFlow<Received>(extraBufferCapacity = 64)
    override val messages: SharedFlow<Received> = _messages
    private val _lost = MutableSharedFlow<Int>(extraBufferCapacity = 16)
    override val lost: SharedFlow<Int> = _lost
    @Volatile override var lastReceivedAt: Long = System.currentTimeMillis()
    @Volatile var closed = false

    override fun start() {}

    override fun send(msg: Outgoing) {
        sent += msg
        when (msg.id) {
            Msg.UseCircuitCode -> emit(
                Msg.RegionHandshake,
                WireWriter().u32(0L).u8(0).str1("Test Region")
                    .uuid(UUID.fromString("33333333-3333-3333-3333-333333333333"))
                    .bool(false).f32(20f).toByteArray(),
            )
            Msg.CompleteAgentMovement -> emit(
                Msg.AgentMovementComplete,
                WireWriter()
                    .uuid(UUID.fromString("11111111-1111-1111-1111-111111111111"))
                    .uuid(UUID.fromString("22222222-2222-2222-2222-222222222222"))
                    .vec3(128f, 128f, 30f).vec3(1f, 0f, 0f)
                    .u64(987654321L).toByteArray(),
            )
            else -> {}
        }
    }

    fun emit(id: Int, body: ByteArray) {
        lastReceivedAt = System.currentTimeMillis()
        _messages.tryEmit(Received(id, body))
    }

    override fun close() {
        closed = true
    }
}

internal fun pickDetailChecks() {
    fun id(n: Int): UUID = UUID.fromString(
        "00000000-0000-4000-8000-%012d".format(n),
    )
    val peer = id(411)
    val pick = id(412)
    val otherPick = id(413)
    val entry = ProfileEntry(
        avatarId = peer, aboutText = "about", bornOn = "",
        partnerId = UUID(0, 0), profileUrl = "", imageId = UUID(0, 0),
    )
    val detail = AvatarPickDetail(
        pickId = pick, creatorId = peer, topPick = true,
        parcelId = id(414), name = "Home", description = "Where I live",
        snapshotId = id(415), userName = "Peer Resident",
        originalName = "Peer", simName = "Test Region",
        posGlobalX = 1000.4, posGlobalY = 2000.6, posGlobalZ = 30.0,
        sortOrder = 0, enabled = true,
    )
    fun facts() = RegionFacts(
        "127.0.0.1", 9000, 12345, "http://127.0.0.1:9000/seed",
        UUID.fromString("22222222-2222-2222-2222-222222222222"),
        UUID.fromString("11111111-1111-1111-1111-111111111111"),
    )
    fun session() = ViewerSession(
        "Test Resident", "11111111-2222-3333-4444-555555555555",
    )

    // --- 435. M6, profile pick detail, step 381
    // (docs/M6-PICK-DETAIL.md).
    check("a reply answers only the ask in flight, by pick id") {
        val fetch = PickDetailFetch(pick, peer, 1000L)
        pickDetailAnswers(fetch, detail) &&
            !pickDetailAnswers(fetch, detail.copy(pickId = otherPick)) &&
            !pickDetailAnswers(null, detail)
    }
    check("the ask times out at the family's 15 s; no ask never does") {
        val fetch = PickDetailFetch(pick, peer, 1000L)
        !pickDetailTimedOut(fetch, 1000L + PICK_DETAIL_TIMEOUT_MS - 1) &&
            pickDetailTimedOut(fetch, 1000L + PICK_DETAIL_TIMEOUT_MS) &&
            !pickDetailTimedOut(null, Long.MAX_VALUE / 2)
    }
    check("the block text carries the reply's fields as sent") {
        pickDetailBlockText(detail, false, false) ==
            "NAME: Home\nCREATOR: Peer Resident (Peer)\n" +
            "REGION: Test Region\nPOSITION: 1000, 2001, 30\n" +
            "TOP PICK: YES  ENABLED: YES\n\nDESCRIPTION:\nWhere I live"
    }
    check("blank fields read dash, flags read as sent, no invented place") {
        val blank = detail.copy(
            name = "", userName = "", originalName = "", simName = " ",
            description = "", topPick = false, enabled = false,
            posGlobalX = Double.NaN,
        )
        pickDetailBlockText(blank, false, false) ==
            "NAME: -\nCREATOR: -\nREGION: -\nPOSITION: -, 2001, 30\n" +
            "TOP PICK: NO  ENABLED: NO\n\nDESCRIPTION:\n-" &&
            pickDetailPositionText(detail) == "1000, 2001, 30"
    }
    check("the block text: standing detail wins, then loading, failed") {
        pickDetailBlockText(detail, true, true).startsWith("NAME: Home") &&
            pickDetailBlockText(null, true, false) == "LOADING..." &&
            pickDetailBlockText(null, false, true) == "COULD NOT LOAD" &&
            pickDetailBlockText(null, false, false) == ""
    }
    check("a tapped line maps to its entry over wrap and paging") {
        val names = listOf("Home", "Workshop", "Garden", "Studio", "Dock")
        // Four lines a page: page 0 lines 0..3 are
        // entries 0..3, page 1 line 0 is entry 4, and
        // a line past the drawn lines opens nothing.
        profileListEntryAtLine(names, "", 0, 0, 77) == 0 &&
            profileListEntryAtLine(names, "", 0, 3, 77) == 3 &&
            profileListEntryAtLine(names, "", 1, 0, 77) == 4 &&
            profileListEntryAtLine(names, "", 1, 1, 77) == null &&
            profileListEntryAtLine(names, "", 0, 4, 77) == null &&
            profileListEntryAtLine(names, "", 0, -1, 77) == null &&
            profileListEntryAtLine(emptyList(), "", 0, 0, 77) == null
    }
    check("a wrapped continuation line still opens its own pick") {
        // At 10 chars "1. A very long pick name" wraps
        // over three lines, all entry 0; "2. Dock"
        // follows on line 3.
        val names = listOf("A very long pick name", "Dock")
        profileListEntryAtLine(names, "", 0, 0, 10) == 0 &&
            profileListEntryAtLine(names, "", 0, 1, 10) == 0 &&
            profileListEntryAtLine(names, "", 0, 2, 10) == 0 &&
            profileListEntryAtLine(names, "", 0, 3, 10) == 1
    }
    check("a filtered page opens the pick whose line survived") {
        val names = listOf("Home", "Workshop", "Garden", "Studio")
        // "o" keeps Home / Workshop / Studio lines;
        // line 2 of the filtered page is Studio.
        profileListEntryAtLine(names, "o", 0, 0, 77) == 0 &&
            profileListEntryAtLine(names, "o", 0, 1, 77) == 1 &&
            profileListEntryAtLine(names, "o", 0, 2, 77) == 3 &&
            profileListEntryAtLine(names, "zzz", 0, 0, 77) == null
    }
    check("the label reads PICK over the picks list it opened from") {
        profileAboutLabel(
            false, "", 3, 3, 0, 1, showPicks = true, showPickDetail = true,
        ) == "PICK:" &&
            profileAboutLabel(false, "", 3, 3, 0, 1, showPicks = true) ==
            "PICKS:"
    }
    check("list lines hit only while a list shows and no detail stands") {
        val area = ProfilePanelLayout.aboutArea
        val cx = area.x + area.w / 2
        fun lineY(line: Int) = area.y + area.h * (line + 0.5f) / 4
        ProfilePanelLayout.hitAt(cx, lineY(0), listTabShowing = true) ==
            ProfilePanelHit.ListRow(0) &&
            ProfilePanelLayout.hitAt(cx, lineY(3), listTabShowing = true) ==
            ProfilePanelHit.ListRow(3) &&
            ProfilePanelLayout.hitAt(cx, lineY(0)) == null &&
            ProfilePanelLayout.hitAt(
                cx, lineY(0), listTabShowing = true, pickDetailShowing = true,
            ) == null
    }
    check("the detail band halves into BACK TO PICKS and REFRESH") {
        val bandY = ProfilePanelLayout.editAboutButton.y +
            ProfilePanelLayout.editAboutButton.h / 2
        val leftX = ProfilePanelLayout.editAboutButton.x +
            ProfilePanelLayout.editAboutButton.w / 2
        val rightX = ProfilePanelLayout.editUrlButton.x +
            ProfilePanelLayout.editUrlButton.w / 2
        ProfilePanelLayout.hitAt(
            leftX, bandY, listTabShowing = true, pickDetailShowing = true,
        ) == ProfilePanelHit.PickBack &&
            ProfilePanelLayout.hitAt(
                rightX, bandY, listTabShowing = true, pickDetailShowing = true,
            ) == ProfilePanelHit.Refresh &&
            ProfilePanelLayout.hitAt(leftX, bandY, listTabShowing = true) ==
            ProfilePanelHit.Refresh
    }
    check("the ask is a reliable GenericMessage, creator then pick") {
        val agent = UUID.fromString("11111111-1111-1111-1111-111111111111")
        val sessionId = UUID.fromString("22222222-2222-2222-2222-222222222222")
        val out = Messages.genericMessage(
            agent, sessionId, "pickinforequest",
            listOf(peer.toString(), pick.toString()),
        )
        val r = WireReader(out.body)
        val readAgent = r.uuid(); val readSession = r.uuid(); r.uuid()
        val method = r.str1(); r.uuid()
        val count = r.u8(); val first = r.str1(); val second = r.str1()
        out.id == Msg.GenericMessage && out.reliable &&
            readAgent == agent && readSession == sessionId &&
            method == "pickinforequest" && count == 2 &&
            first == peer.toString() && second == pick.toString()
    }
    check("PickInfoReply parses whole") {
        val agent = UUID.fromString("11111111-1111-1111-1111-111111111111")
        val body = WireWriter().uuid(agent).uuid(pick).uuid(peer)
            .bool(true).uuid(id(414)).str1("Home").str2("Where I live")
            .uuid(id(415)).str1("Peer Resident").str1("Peer")
            .str1("Test Region").vec3d(1000.4, 2000.6, 30.0)
            .s32(0).bool(true).toByteArray()
        val parsed = Messages.parse(Msg.PickInfoReply, body)
        parsed is Incoming.PickInfoReply && parsed.detail == detail
    }
    check("the detail renders over the picks list; the list renders whole") {
        val list = renderProfilePanelPixels(
            ProfilePanelState(
                displayName = "Peer", entry = entry,
                listTab = ProfileListTab.PICKS,
                picksNames = listOf("Home", "Workshop"),
            ), 1024, 512,
        )
        val open = renderProfilePanelPixels(
            ProfilePanelState(
                displayName = "Peer", entry = entry,
                listTab = ProfileListTab.PICKS,
                picksNames = listOf("Home", "Workshop"),
                pickDetailOpen = true, pickDetail = detail,
            ), 1024, 512,
        )
        val loading = renderProfilePanelPixels(
            ProfilePanelState(
                displayName = "Peer", entry = entry,
                listTab = ProfileListTab.PICKS,
                picksNames = listOf("Home", "Workshop"),
                pickDetailOpen = true, pickDetailLoading = true,
            ), 1024, 512,
        )
        list.size == 1024 * 512 * 4 &&
            !list.contentEquals(open) && !open.contentEquals(loading) &&
            !list.contentEquals(loading)
    }
    check("requestPickInfo sends; the reply dispatches") {
        val created = mutableListOf<PickDetailFakeCircuit>()
        val replies =
            java.util.concurrent.CopyOnWriteArrayList<Incoming.PickInfoReply>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc = RegionConnect(
            session(), scope,
            { _, _, _ -> PickDetailFakeCircuit().also { created += it } },
            onPickInfo = { replies += it },
        )
        val result = runBlocking { rc.connect(facts()) }
        val asked = rc.requestPickInfo(peer, pick)
        val agent = UUID.fromString("11111111-1111-1111-1111-111111111111")
        created[0].emit(
            Msg.PickInfoReply,
            WireWriter().uuid(agent).uuid(pick).uuid(peer)
                .bool(true).uuid(id(414)).str1("Home").str2("Where I live")
                .uuid(id(415)).str1("Peer Resident").str1("Peer")
                .str1("Test Region").vec3d(1000.4, 2000.6, 30.0)
                .s32(0).bool(true).toByteArray(),
        )
        var waited = 0
        while (replies.isEmpty() && waited < 200) {
            Thread.sleep(10); waited++
        }
        val generic = created[0].sent.filter { it.id == Msg.GenericMessage }
        val method = generic.singleOrNull()?.let {
            val r = WireReader(it.body)
            r.uuid(); r.uuid(); r.uuid(); r.str1()
        }
        val ok = result is RegionConnectResult.Connected && asked &&
            generic.size == 1 && generic.all { it.reliable } &&
            method == "pickinforequest" &&
            replies.size == 1 && replies[0].detail == detail
        rc.disconnect(); scope.cancel()
        // Before connect: nothing sent, false returned.
        val scope2 = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc2 = RegionConnect(session(), scope2, { _, _, _ ->
            PickDetailFakeCircuit()
        })
        val ok2 = !rc2.requestPickInfo(peer, pick)
        scope2.cancel()
        ok && ok2
    }
}
