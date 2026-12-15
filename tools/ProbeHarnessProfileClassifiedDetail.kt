package app.linkpoint.quest.tools

import app.linkpoint.core.model.AvatarClassifiedDetail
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
import app.linkpoint.quest.xr.CLASSIFIED_DETAIL_TIMEOUT_MS
import app.linkpoint.quest.xr.ClassifiedDetailFetch
import app.linkpoint.quest.xr.ProfileEntry
import app.linkpoint.quest.xr.ProfileListTab
import app.linkpoint.quest.xr.ProfilePanelHit
import app.linkpoint.quest.xr.ProfilePanelLayout
import app.linkpoint.quest.xr.ProfilePanelState
import app.linkpoint.quest.xr.classifiedDetailAnswers
import app.linkpoint.quest.xr.classifiedDetailLines
import app.linkpoint.quest.xr.classifiedDetailTimedOut
import app.linkpoint.quest.xr.profileAboutLabel
import app.linkpoint.quest.xr.profileClassifiedDetailBlockText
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
 * ProbeHarness section 436 (M6 step 382) lives in
 * its own file, like sections 332-435:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: step 380's classifieds list was
 * read-only — a classified's name stood numbered
 * and tapping it did nothing; the standing
 * classified detail (step 359) was tied to the
 * classifieds search view. Now a tap on a numbered
 * classified line asks over the standing request
 * path (ClassifiedInfoRequest Low 43) and the
 * detail stands in the ABOUT block, the pick
 * detail's mirror. Docs:
 * docs/M6-PROFILE-CLASSIFIED-DETAIL.md.
 */
private class ProfileClassifiedFakeCircuit : RegionCircuit {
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

internal fun profileClassifiedDetailChecks() {
    fun id(n: Int): UUID = UUID.fromString(
        "00000000-0000-4000-8000-%012d".format(n),
    )
    val peer = id(421)
    val classified = id(422)
    val otherClassified = id(423)
    val entry = ProfileEntry(
        avatarId = peer, aboutText = "about", bornOn = "",
        partnerId = UUID(0, 0), profileUrl = "", imageId = UUID(0, 0),
    )
    val detail = AvatarClassifiedDetail(
        classifiedId = classified, creatorId = peer,
        creationDate = 1_700_000_000L, // 2023-11-14 UTC
        expirationDate = 1_798_761_600L, // 2027-01-01 UTC
        category = 3, name = "Sofa for sale",
        description = "A comfy sofa.", parcelId = id(424),
        parentEstate = 7L, snapshotId = id(425), simName = "Haven",
        posGlobalX = 256_128.4, posGlobalY = 256_064.6,
        posGlobalZ = 22.0, parcelName = "Corner Lot", flags = 5,
        priceForListing = 50,
    )
    fun facts() = RegionFacts(
        "127.0.0.1", 9000, 12345, "http://127.0.0.1:9000/seed",
        UUID.fromString("22222222-2222-2222-2222-222222222222"),
        UUID.fromString("11111111-1111-1111-1111-111111111111"),
    )
    fun session() = ViewerSession(
        "Test Resident", "11111111-2222-3333-4444-555555555555",
    )

    // --- 436. M6, profile classified detail, step
    // 382 (docs/M6-PROFILE-CLASSIFIED-DETAIL.md).
    check("a reply answers only the ask in flight, by classified id") {
        val fetch = ClassifiedDetailFetch(classified, 1000L)
        classifiedDetailAnswers(fetch, detail) &&
            !classifiedDetailAnswers(
                fetch, detail.copy(classifiedId = otherClassified),
            ) &&
            !classifiedDetailAnswers(null, detail)
    }
    check("the ask times out at the family's 15 s; no ask never does") {
        val fetch = ClassifiedDetailFetch(classified, 1000L)
        !classifiedDetailTimedOut(
            fetch, 1000L + CLASSIFIED_DETAIL_TIMEOUT_MS - 1,
        ) &&
            classifiedDetailTimedOut(
                fetch, 1000L + CLASSIFIED_DETAIL_TIMEOUT_MS,
            ) &&
            !classifiedDetailTimedOut(null, Long.MAX_VALUE / 2)
    }
    check("the block text is the standing detail lines whole") {
        profileClassifiedDetailBlockText(detail, "Peer Resident", false, false) ==
            classifiedDetailLines(detail, "Peer Resident")
                .joinToString("\n") &&
            profileClassifiedDetailBlockText(
                detail, "Peer Resident", false, false,
            ).startsWith(
                "NAME: Sofa for sale\nCREATOR: Peer Resident\n" +
                    "CATEGORY: 3\nPRICE: L\$50\n",
            )
    }
    check("an unresolved creator reads dash, never invented") {
        profileClassifiedDetailBlockText(detail, "", false, false)
            .contains("\nCREATOR: -\n") &&
            profileClassifiedDetailBlockText(
                detail.copy(name = " ", description = "", simName = ""),
                "", false, false,
            ).let {
                it.startsWith("NAME: UNNAMED\n") &&
                    it.contains("\nREGION: -\n") && it.endsWith("\n-")
            }
    }
    check("the block text: standing detail wins, then loading, failed") {
        profileClassifiedDetailBlockText(detail, "Peer", true, true)
            .startsWith("NAME: Sofa for sale") &&
            profileClassifiedDetailBlockText(null, "", true, false) ==
            "LOADING..." &&
            profileClassifiedDetailBlockText(null, "", false, true) ==
            "COULD NOT LOAD" &&
            profileClassifiedDetailBlockText(null, "", false, false) == ""
    }
    check("a tapped line maps to its entry over wrap and paging") {
        val names = listOf("Sofa", "Lamp", "Rug", "Table", "Chair")
        profileListEntryAtLine(names, "", 0, 0, 77) == 0 &&
            profileListEntryAtLine(names, "", 0, 3, 77) == 3 &&
            profileListEntryAtLine(names, "", 1, 0, 77) == 4 &&
            profileListEntryAtLine(names, "", 1, 1, 77) == null &&
            profileListEntryAtLine(names, "", 0, 4, 77) == null &&
            profileListEntryAtLine(names, "", 0, -1, 77) == null &&
            profileListEntryAtLine(emptyList(), "", 0, 0, 77) == null
    }
    check("a wrapped continuation line opens its own classified") {
        val names = listOf("A very long sale name", "Sofa")
        profileListEntryAtLine(names, "", 0, 0, 10) == 0 &&
            profileListEntryAtLine(names, "", 0, 1, 10) == 0 &&
            profileListEntryAtLine(names, "", 0, 2, 10) == 0 &&
            profileListEntryAtLine(names, "", 0, 3, 10) == 1
    }
    check("a filtered page opens the classified whose line survived") {
        val names = listOf("Sofa", "Lamp", "Rug", "Table")
        // "a" keeps Sofa / Lamp / Table lines; line 2
        // of the filtered page is Table.
        profileListEntryAtLine(names, "a", 0, 0, 77) == 0 &&
            profileListEntryAtLine(names, "a", 0, 1, 77) == 1 &&
            profileListEntryAtLine(names, "a", 0, 2, 77) == 3 &&
            profileListEntryAtLine(names, "zzz", 0, 0, 77) == null
    }
    check("the label reads CLASSIFIED over the list it opened from") {
        profileAboutLabel(
            false, "", 3, 3, 0, 1,
            showClassifieds = true, showClassifiedDetail = true,
        ) == "CLASSIFIED:" &&
            profileAboutLabel(
                false, "", 3, 3, 0, 1, showClassifieds = true,
            ) == "CLASSIFIEDS:"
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
                cx, lineY(0), listTabShowing = true,
                classifiedDetailShowing = true,
            ) == null
    }
    check("the detail band quarters into BACK/TELEPORT/SNAPSHOT/REFRESH") {
        // Step 384 quartered the halves step 382
        // drew (BACK label shortened, destination
        // unchanged); the full quarter/gap pins live
        // in section 438.
        fun centre(rect: app.linkpoint.quest.xr.PanelRect) =
            (rect.x + rect.w / 2) to (rect.y + rect.h / 2)
        val (backX, bandY) = centre(ProfilePanelLayout.classifiedBackButton)
        val (teleportX, _) = centre(ProfilePanelLayout.classifiedTeleportButton)
        val (snapshotX, _) = centre(ProfilePanelLayout.classifiedSnapshotButton)
        val (refreshX, _) = centre(ProfilePanelLayout.classifiedRefreshButton)
        ProfilePanelLayout.hitAt(
            backX, bandY, listTabShowing = true,
            classifiedDetailShowing = true,
        ) == ProfilePanelHit.ClassifiedBack &&
            ProfilePanelLayout.hitAt(
                teleportX, bandY, listTabShowing = true,
                classifiedDetailShowing = true,
            ) == ProfilePanelHit.ClassifiedTeleport &&
            ProfilePanelLayout.hitAt(
                snapshotX, bandY, listTabShowing = true,
                classifiedDetailShowing = true,
            ) == ProfilePanelHit.ClassifiedSnapshot &&
            ProfilePanelLayout.hitAt(
                refreshX, bandY, listTabShowing = true,
                classifiedDetailShowing = true,
            ) == ProfilePanelHit.Refresh &&
            ProfilePanelLayout.hitAt(backX, bandY, listTabShowing = true) ==
            ProfilePanelHit.Refresh
    }
    check("the ask is a reliable ClassifiedInfoRequest for the id") {
        val agent = UUID.fromString("11111111-1111-1111-1111-111111111111")
        val sessionId = UUID.fromString("22222222-2222-2222-2222-222222222222")
        val out = Messages.classifiedInfoRequest(agent, sessionId, classified)
        val r = WireReader(out.body)
        val readAgent = r.uuid(); val readSession = r.uuid()
        val readClassified = r.uuid()
        out.id == Msg.ClassifiedInfoRequest && out.reliable &&
            readAgent == agent && readSession == sessionId &&
            readClassified == classified
    }
    check("ClassifiedInfoReply parses whole") {
        val agent = UUID.fromString("11111111-1111-1111-1111-111111111111")
        val body = WireWriter().uuid(agent).uuid(classified).uuid(peer)
            .u32(1_700_000_000L).u32(1_798_761_600L).u32(3L)
            .str1("Sofa for sale").str2("A comfy sofa.")
            .uuid(id(424)).u32(7L).uuid(id(425)).str1("Haven")
            .vec3d(256_128.4, 256_064.6, 22.0).str1("Corner Lot")
            .u8(5).s32(50).toByteArray()
        val parsed = Messages.parse(Msg.ClassifiedInfoReply, body)
        parsed is Incoming.ClassifiedInfoReply && parsed.detail == detail
    }
    check("the detail renders over the list; the list renders whole") {
        val list = renderProfilePanelPixels(
            ProfilePanelState(
                displayName = "Peer", entry = entry,
                listTab = ProfileListTab.CLASSIFIEDS,
                classifiedsNames = listOf("Sofa for sale", "Lamp"),
            ), 1024, 512,
        )
        val open = renderProfilePanelPixels(
            ProfilePanelState(
                displayName = "Peer", entry = entry,
                listTab = ProfileListTab.CLASSIFIEDS,
                classifiedsNames = listOf("Sofa for sale", "Lamp"),
                classifiedDetailOpen = true, classifiedDetail = detail,
                classifiedDetailCreatorName = "Peer Resident",
            ), 1024, 512,
        )
        val loading = renderProfilePanelPixels(
            ProfilePanelState(
                displayName = "Peer", entry = entry,
                listTab = ProfileListTab.CLASSIFIEDS,
                classifiedsNames = listOf("Sofa for sale", "Lamp"),
                classifiedDetailOpen = true,
                classifiedDetailLoading = true,
            ), 1024, 512,
        )
        list.size == 1024 * 512 * 4 &&
            !list.contentEquals(open) && !open.contentEquals(loading) &&
            !list.contentEquals(loading)
    }
    check("requestClassifiedInfo sends; the reply dispatches") {
        val created = mutableListOf<ProfileClassifiedFakeCircuit>()
        val replies =
            java.util.concurrent.CopyOnWriteArrayList<Incoming.ClassifiedInfoReply>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc = RegionConnect(
            session(), scope,
            { _, _, _ -> ProfileClassifiedFakeCircuit().also { created += it } },
            onClassifiedInfo = { replies += it },
        )
        val result = runBlocking { rc.connect(facts()) }
        val asked = rc.requestClassifiedInfo(classified)
        val agent = UUID.fromString("11111111-1111-1111-1111-111111111111")
        created[0].emit(
            Msg.ClassifiedInfoReply,
            WireWriter().uuid(agent).uuid(classified).uuid(peer)
                .u32(1_700_000_000L).u32(1_798_761_600L).u32(3L)
                .str1("Sofa for sale").str2("A comfy sofa.")
                .uuid(id(424)).u32(7L).uuid(id(425)).str1("Haven")
                .vec3d(256_128.4, 256_064.6, 22.0).str1("Corner Lot")
                .u8(5).s32(50).toByteArray(),
        )
        var waited = 0
        while (replies.isEmpty() && waited < 200) {
            Thread.sleep(10); waited++
        }
        val requests = created[0].sent.filter {
            it.id == Msg.ClassifiedInfoRequest
        }
        val askedId = requests.singleOrNull()?.let {
            val r = WireReader(it.body)
            r.uuid(); r.uuid(); r.uuid()
        }
        val ok = result is RegionConnectResult.Connected && asked &&
            requests.size == 1 && requests.all { it.reliable } &&
            askedId == classified &&
            replies.size == 1 && replies[0].detail == detail
        rc.disconnect(); scope.cancel()
        // Before connect: nothing sent, false returned.
        val scope2 = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc2 = RegionConnect(session(), scope2, { _, _, _ ->
            ProfileClassifiedFakeCircuit()
        })
        val ok2 = !rc2.requestClassifiedInfo(classified)
        scope2.cancel()
        ok && ok2
    }
}
