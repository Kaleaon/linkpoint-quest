package app.linkpoint.quest.tools

import app.linkpoint.core.model.AvatarClassifiedSummary
import app.linkpoint.core.model.AvatarPickSummary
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
import app.linkpoint.quest.xr.ProfileEntry
import app.linkpoint.quest.xr.ProfileListTab
import app.linkpoint.quest.xr.ProfilePanelHit
import app.linkpoint.quest.xr.ProfilePanelLayout
import app.linkpoint.quest.xr.ProfilePanelState
import app.linkpoint.quest.xr.VrProfileLists
import app.linkpoint.quest.xr.nextProfileListTab
import app.linkpoint.quest.xr.profileAboutLabel
import app.linkpoint.quest.xr.profileListBlockText
import app.linkpoint.quest.xr.profileListButtonLabel
import app.linkpoint.quest.xr.profileListsVisible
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
 * ProbeHarness section 434 (M6 step 380) lives in
 * its own file, like sections 332-433:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: AvatarPicksReply (Low 178) and
 * AvatarClassifiedReply (Low 42) decodes and both
 * summary models sat vendored and undispatched, and
 * the request builders are base-only — a resident's
 * profile picks and classifieds could not be read
 * from VR at all. Now one title-row button cycles
 * the ABOUT block through both lists, asking over
 * the base's GenericMessage shapes. Docs:
 * docs/M6-PROFILE-LISTS.md.
 */
private class ProfileListsFakeCircuit : RegionCircuit {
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

internal fun profileListsChecks() {
    fun id(n: Int): UUID = UUID.fromString(
        "00000000-0000-4000-8000-%012d".format(n),
    )
    val peer = id(401)
    val other = id(402)
    val entry = ProfileEntry(
        avatarId = peer, aboutText = "about", bornOn = "",
        partnerId = UUID(0, 0), profileUrl = "", imageId = UUID(0, 0),
    )
    fun facts() = RegionFacts(
        "127.0.0.1", 9000, 12345, "http://127.0.0.1:9000/seed",
        UUID.fromString("22222222-2222-2222-2222-222222222222"),
        UUID.fromString("11111111-1111-1111-1111-111111111111"),
    )
    fun session() = ViewerSession(
        "Test Resident", "11111111-2222-3333-4444-555555555555",
    )

    // --- 434. M6, profile picks + classifieds lists,
    // step 380 (docs/M6-PROFILE-LISTS.md).
    check("the picks cache keeps empty distinct from absent, loading and failed") {
        val asked = VrProfileLists.EMPTY.markPicksLoading(peer)
        val empty = asked.withPicks(peer, emptyList())
        val failed = VrProfileLists.EMPTY.markPicksLoading(other)
            .markPicksFailed(other)
        val retry = failed.markPicksLoading(other)
        val listed = empty.withPicks(
            peer, listOf(AvatarPickSummary(id(403), "Home")),
        )
        VrProfileLists.EMPTY.picksFor(peer) == null &&
            asked.picksIsLoading(peer) && asked.picksFor(peer) == null &&
            empty.picksFor(peer) == emptyList<AvatarPickSummary>() &&
            !empty.picksIsLoading(peer) && !empty.picksHasFailed(peer) &&
            failed.picksHasFailed(other) && !failed.picksIsLoading(other) &&
            retry.picksIsLoading(other) && !retry.picksHasFailed(other) &&
            listed.markPicksLoading(peer).picksFor(peer)?.size == 1
    }
    check("the classifieds cache mirrors picks, and the two never cross") {
        val asked = VrProfileLists.EMPTY.markClassifiedsLoading(peer)
        val listed = asked.withClassifieds(
            peer, listOf(AvatarClassifiedSummary(id(404), "Shop")),
        )
        val failed = listed.markClassifiedsLoading(other)
            .markClassifiedsFailed(other)
        asked.classifiedsIsLoading(peer) &&
            !asked.picksIsLoading(peer) &&
            listed.classifiedsFor(peer)?.first()?.name == "Shop" &&
            listed.picksFor(peer) == null &&
            failed.classifiedsHasFailed(other) &&
            !failed.picksHasFailed(other) &&
            failed.markClassifiedsLoading(other).classifiedsFor(peer)?.size == 1
    }
    check("the cycle walks about, picks, classifieds, about; labels name the next tap") {
        nextProfileListTab(ProfileListTab.NONE) == ProfileListTab.PICKS &&
            nextProfileListTab(ProfileListTab.PICKS) ==
            ProfileListTab.CLASSIFIEDS &&
            nextProfileListTab(ProfileListTab.CLASSIFIEDS) ==
            ProfileListTab.NONE &&
            profileListButtonLabel(ProfileListTab.NONE) == "PICKS" &&
            profileListButtonLabel(ProfileListTab.PICKS) == "CLASSIFIEDS" &&
            profileListButtonLabel(ProfileListTab.CLASSIFIEDS) == "PROFILE"
    }
    check("the cycle button shows while a record stands, peer or own alike") {
        profileListsVisible(entry) && !profileListsVisible(null)
    }
    check("the block text numbers names, flattens breaks, blanks read dash") {
        profileListBlockText(
            listOf("Home", "  ", "Two\nLines"), false, false, "NO PICKS LISTED",
        ) == "1. Home\n2. -\n3. Two Lines" &&
            profileListBlockText(emptyList(), false, false, "NO PICKS LISTED") ==
            "NO PICKS LISTED" &&
            profileListBlockText(
                emptyList(), false, false, "NO CLASSIFIEDS LISTED",
            ) == "NO CLASSIFIEDS LISTED"
    }
    check("the block text: cached wins, then loading, failed, never-asked") {
        profileListBlockText(listOf("Home"), true, true, "NO PICKS LISTED") ==
            "1. Home" &&
            profileListBlockText(null, true, false, "NO PICKS LISTED") ==
            "LOADING..." &&
            profileListBlockText(null, false, true, "NO PICKS LISTED") ==
            "COULD NOT LOAD" &&
            profileListBlockText(null, false, false, "NO PICKS LISTED") == ""
    }
    check("the labels read PICKS and CLASSIFIEDS with counts and paging") {
        profileAboutLabel(false, "", 3, 3, 0, 1, showPicks = true) ==
            "PICKS:" &&
            profileAboutLabel(
                false, "shop", 2, 9, 1, 3, showClassifieds = true,
            ) == "CLASSIFIEDS: (2/9) (2/3)" &&
            profileAboutLabel(true, "", 1, 1, 0, 1, showPicks = true) ==
            "PICKS:" &&
            profileAboutLabel(false, "", 1, 1, 0, 1) == "ABOUT:"
    }
    check("the cycle button hit-tests in its span, clear of 1ST LIFE and the title") {
        val button = ProfilePanelLayout.picksButton
        val cx = button.x + button.w / 2
        val cy = button.y + button.h / 2
        // The span at the default panel: x 252..416,
        // between 1ST LIFE's end (240) and the centred
        // title's start (428), 12 px clear each side.
        val leftPx = (button.x * 1024).toInt()
        val rightPx = ((button.x + button.w) * 1024).toInt()
        leftPx in 251..253 && rightPx in 415..417 &&
            ProfilePanelLayout.hitAt(cx, cy, picksVisible = true) ==
            ProfilePanelHit.PicksAds &&
            ProfilePanelLayout.hitAt(cx, cy) == null &&
            ProfilePanelLayout.hitAt(
                cx, cy, picksVisible = true, firstLifeVisible = true,
                notesVisible = true,
            ) == ProfilePanelHit.PicksAds
    }
    check("a standing list tab takes the band for REFRESH, edits unreachable") {
        val bandY = ProfilePanelLayout.editAboutButton.y +
            ProfilePanelLayout.editAboutButton.h / 2
        val leftX = ProfilePanelLayout.editAboutButton.x +
            ProfilePanelLayout.editAboutButton.w / 2
        val rightX = ProfilePanelLayout.editUrlButton.x +
            ProfilePanelLayout.editUrlButton.w / 2
        val thirdX = ProfilePanelLayout.editAboutThirdButton.x +
            ProfilePanelLayout.editAboutThirdButton.w / 2
        ProfilePanelLayout.hitAt(
            leftX, bandY, ownRefreshVisible = true, listTabShowing = true,
        ) == ProfilePanelHit.Refresh &&
            ProfilePanelLayout.hitAt(
                rightX, bandY, ownRefreshVisible = true, listTabShowing = true,
            ) == ProfilePanelHit.Refresh &&
            ProfilePanelLayout.hitAt(
                thirdX, bandY, ownRefreshVisible = true, listTabShowing = true,
            ) == ProfilePanelHit.Refresh &&
            ProfilePanelLayout.hitAt(
                leftX, bandY, ownRefreshVisible = true,
            ) == ProfilePanelHit.EditAbout
    }
    check("the asks are reliable GenericMessages in the base shapes") {
        val agent = UUID.fromString("11111111-1111-1111-1111-111111111111")
        val sessionId = UUID.fromString("22222222-2222-2222-2222-222222222222")
        fun ask(method: String): Boolean {
            val out = Messages.genericMessage(
                agent, sessionId, method, listOf(peer.toString()),
            )
            val r = WireReader(out.body)
            val readAgent = r.uuid(); val readSession = r.uuid(); r.uuid()
            val readMethod = r.str1(); r.uuid()
            val count = r.u8(); val param = r.str1()
            return out.id == Msg.GenericMessage && out.reliable &&
                readAgent == agent && readSession == sessionId &&
                readMethod == method && count == 1 &&
                param == peer.toString()
        }
        ask("avatarpicksrequest") && ask("avatarclassifiedsrequest")
    }
    check("both replies parse, empty lists included") {
        val agent = UUID.fromString("11111111-1111-1111-1111-111111111111")
        val picksBody = WireWriter().uuid(agent).uuid(peer).u8(2)
            .uuid(id(403)).str1("Home").uuid(id(405)).str1("Workshop")
            .toByteArray()
        val picks = Messages.parse(Msg.AvatarPicksReply, picksBody)
        val adsBody = WireWriter().uuid(agent).uuid(peer).u8(1)
            .uuid(id(404)).str1("Shop").toByteArray()
        val ads = Messages.parse(Msg.AvatarClassifiedReply, adsBody)
        val emptyBody = WireWriter().uuid(agent).uuid(other).u8(0)
            .toByteArray()
        val empty = Messages.parse(Msg.AvatarPicksReply, emptyBody)
        picks is Incoming.AvatarPicksReply && picks.targetId == peer &&
            picks.picks.map { it.name } == listOf("Home", "Workshop") &&
            picks.picks.first().pickId == id(403) &&
            ads is Incoming.AvatarClassifiedReply && ads.targetId == peer &&
            ads.classifieds.single().name == "Shop" &&
            ads.classifieds.single().classifiedId == id(404) &&
            empty is Incoming.AvatarPicksReply &&
            empty.targetId == other && empty.picks.isEmpty()
    }
    check("the list tabs render their names over the about; the about renders whole") {
        val about = renderProfilePanelPixels(
            ProfilePanelState(displayName = "Peer", entry = entry), 1024, 512,
        )
        val picks = renderProfilePanelPixels(
            ProfilePanelState(
                displayName = "Peer", entry = entry,
                listTab = ProfileListTab.PICKS,
                picksNames = listOf("Home", "Workshop"),
            ), 1024, 512,
        )
        val ads = renderProfilePanelPixels(
            ProfilePanelState(
                displayName = "Peer", entry = entry,
                listTab = ProfileListTab.CLASSIFIEDS,
                classifiedsNames = emptyList(),
            ), 1024, 512,
        )
        about.size == 1024 * 512 * 4 &&
            !about.contentEquals(picks) && !picks.contentEquals(ads) &&
            !about.contentEquals(ads)
    }
    check("requestAvatarPicks and requestAvatarClassifieds send; replies dispatch") {
        val created = mutableListOf<ProfileListsFakeCircuit>()
        val pickReplies =
            java.util.concurrent.CopyOnWriteArrayList<Incoming.AvatarPicksReply>()
        val adReplies =
            java.util.concurrent.CopyOnWriteArrayList<Incoming.AvatarClassifiedReply>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc = RegionConnect(
            session(), scope,
            { _, _, _ -> ProfileListsFakeCircuit().also { created += it } },
            onAvatarPicks = { pickReplies += it },
            onAvatarClassifieds = { adReplies += it },
        )
        val result = runBlocking { rc.connect(facts()) }
        val askedPicks = rc.requestAvatarPicks(peer)
        val askedAds = rc.requestAvatarClassifieds(peer)
        val agent = UUID.fromString("11111111-1111-1111-1111-111111111111")
        created[0].emit(
            Msg.AvatarPicksReply,
            WireWriter().uuid(agent).uuid(peer).u8(1)
                .uuid(id(403)).str1("Home").toByteArray(),
        )
        created[0].emit(
            Msg.AvatarClassifiedReply,
            WireWriter().uuid(agent).uuid(peer).u8(0).toByteArray(),
        )
        var waited = 0
        while ((pickReplies.isEmpty() || adReplies.isEmpty()) && waited < 200) {
            Thread.sleep(10); waited++
        }
        val generic = created[0].sent.filter { it.id == Msg.GenericMessage }
        val methods = generic.map {
            val r = WireReader(it.body)
            r.uuid(); r.uuid(); r.uuid(); r.str1()
        }
        val ok = result is RegionConnectResult.Connected &&
            askedPicks && askedAds && generic.size == 2 &&
            generic.all { it.reliable } &&
            methods == listOf("avatarpicksrequest", "avatarclassifiedsrequest") &&
            pickReplies.size == 1 && pickReplies[0].targetId == peer &&
            pickReplies[0].picks.single().name == "Home" &&
            adReplies.size == 1 && adReplies[0].targetId == peer &&
            adReplies[0].classifieds.isEmpty()
        rc.disconnect(); scope.cancel()
        // Before connect: nothing sent, false returned.
        val scope2 = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc2 = RegionConnect(session(), scope2, { _, _, _ ->
            ProfileListsFakeCircuit()
        })
        val ok2 = !rc2.requestAvatarPicks(peer) &&
            !rc2.requestAvatarClassifieds(peer)
        scope2.cancel()
        ok && ok2
    }
}
