package app.linkpoint.quest.tools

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
import app.linkpoint.quest.xr.AVATAR_NOTES_MAX_LENGTH
import app.linkpoint.quest.xr.ProfileEntry
import app.linkpoint.quest.xr.ProfilePanelHit
import app.linkpoint.quest.xr.ProfilePanelLayout
import app.linkpoint.quest.xr.VrAvatarNotes
import app.linkpoint.quest.xr.avatarNotesBlockText
import app.linkpoint.quest.xr.profileAboutLabel
import app.linkpoint.quest.xr.profileEditNotesVisible
import app.linkpoint.quest.xr.profileNotesVisible
import app.linkpoint.quest.xr.validateAvatarNotes
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.runBlocking

/**
 * ProbeHarness section 403 (M6 step 349) lives in its
 * own file, like sections 332-402: ProbeHarness.kt's
 * file class hit the JVM class-size limit, so new
 * sections go in sibling files and verify.sh compiles
 * them beside ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: the outbound survey's trunk-used remainder —
 * Messages.avatarNotesUpdate (Low 177) and the
 * AvatarNotesReply (Low 176) decode sat vendored and
 * unused while the base asks and stores private notes
 * over the same wire; notes could be kept from the
 * flat viewer but never read or written from VR. Now
 * the profile's NOTES tab asks, shows, and rewrites
 * them.
 */
private class AvatarNotesFakeCircuit : RegionCircuit {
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

internal fun avatarNotesChecks() {
    fun id(n: Int): UUID = UUID.fromString(
        "00000000-0000-4000-8000-%012d".format(n),
    )
    val peer = id(301)
    val other = id(302)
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

    // --- 403. M6, private avatar notes from VR,
    // step 349 (docs/M6-AVATAR-NOTES.md).
    check("the cache keeps blank distinct from absent, loading and failed") {
        val asked = VrAvatarNotes.EMPTY.markLoading(peer)
        val blank = asked.withNotes(peer, "")
        val failed = VrAvatarNotes.EMPTY.markLoading(other).markFailed(other)
        val retry = failed.markLoading(other)
        VrAvatarNotes.EMPTY.notesFor(peer) == null &&
            asked.isLoading(peer) && asked.notesFor(peer) == null &&
            blank.notesFor(peer) == "" && !blank.isLoading(peer) &&
            !blank.hasFailed(peer) &&
            failed.hasFailed(other) && !failed.isLoading(other) &&
            retry.isLoading(other) && !retry.hasFailed(other) &&
            blank.markLoading(peer).notesFor(peer) == ""
    }
    check("validate refuses only the unchanged draft; blank clears") {
        validateAvatarNotes("met at the fair", "met at the fair") ==
            "NOTES UNCHANGED" &&
            validateAvatarNotes("met at the fair", "") == null &&
            validateAvatarNotes("", "new note") == null &&
            validateAvatarNotes("", "") == "NOTES UNCHANGED" &&
            validateAvatarNotes("a", "a ") == null
    }
    check("NOTES shows for a peer record only; EDIT NOTES on its tab only") {
        profileNotesVisible(entry, isOwn = false) &&
            !profileNotesVisible(entry, isOwn = true) &&
            !profileNotesVisible(null, isOwn = false) &&
            profileEditNotesVisible(entry, isOwn = false, showNotes = true) &&
            !profileEditNotesVisible(entry, isOwn = false, showNotes = false) &&
            !profileEditNotesVisible(entry, isOwn = true, showNotes = true) &&
            !profileEditNotesVisible(null, isOwn = false, showNotes = true)
    }
    check("the block text: cached wins, then loading, failed, blank") {
        avatarNotesBlockText("note", loading = true, failed = true) == "note" &&
            avatarNotesBlockText("", loading = false, failed = false) == "" &&
            avatarNotesBlockText(null, loading = true, failed = false) ==
            "LOADING..." &&
            avatarNotesBlockText(null, loading = false, failed = true) ==
            "COULD NOT LOAD" &&
            avatarNotesBlockText(null, loading = false, failed = false) == ""
    }
    check("the label reads MY NOTES with counts and paging") {
        profileAboutLabel(false, "", 3, 3, 0, 1, showNotes = true) ==
            "MY NOTES:" &&
            profileAboutLabel(false, "fair", 2, 9, 1, 3, showNotes = true) ==
            "MY NOTES: (2/9) (2/3)" &&
            profileAboutLabel(true, "", 1, 1, 0, 1, showNotes = true) ==
            "MY NOTES:" &&
            profileAboutLabel(false, "", 1, 1, 0, 1) == "ABOUT:"
    }
    check("the NOTES button and band halves hit-test clear of neighbours") {
        val notes = ProfilePanelLayout.notesButton
        val cx = notes.x + notes.w / 2
        val cy = notes.y + notes.h / 2
        val bandY = ProfilePanelLayout.editAboutButton.y +
            ProfilePanelLayout.editAboutButton.h / 2
        val leftX = ProfilePanelLayout.editAboutButton.x +
            ProfilePanelLayout.editAboutButton.w / 2
        val rightX = ProfilePanelLayout.editUrlButton.x +
            ProfilePanelLayout.editUrlButton.w / 2
        ProfilePanelLayout.hitAt(cx, cy, notesVisible = true) ==
            ProfilePanelHit.Notes &&
            ProfilePanelLayout.hitAt(cx, cy) == null &&
            ProfilePanelLayout.hitAt(
                leftX, bandY, refreshVisible = true, editNotesVisible = true,
            ) == ProfilePanelHit.EditNotes &&
            ProfilePanelLayout.hitAt(
                rightX, bandY, refreshVisible = true, editNotesVisible = true,
            ) == ProfilePanelHit.Refresh &&
            ProfilePanelLayout.hitAt(leftX, bandY, refreshVisible = true) ==
            ProfilePanelHit.Refresh
    }
    check("the ask is a reliable GenericMessage avatarnotesrequest") {
        val agent = UUID.fromString("11111111-1111-1111-1111-111111111111")
        val sessionId = UUID.fromString("22222222-2222-2222-2222-222222222222")
        val out = Messages.genericMessage(
            agent, sessionId, "avatarnotesrequest", listOf(peer.toString()),
        )
        val r = WireReader(out.body)
        val readAgent = r.uuid(); val readSession = r.uuid(); r.uuid()
        val method = r.str1(); r.uuid()
        val count = r.u8(); val param = r.str1()
        out.id == Msg.GenericMessage && out.reliable &&
            readAgent == agent && readSession == sessionId &&
            method == "avatarnotesrequest" && count == 1 &&
            param == peer.toString()
    }
    check("the update is reliable AvatarNotesUpdate, capped at the builder") {
        val agent = UUID.fromString("11111111-1111-1111-1111-111111111111")
        val sessionId = UUID.fromString("22222222-2222-2222-2222-222222222222")
        val out = Messages.avatarNotesUpdate(
            agent, sessionId, peer, "x".repeat(AVATAR_NOTES_MAX_LENGTH + 10),
        )
        val r = WireReader(out.body)
        r.uuid(); r.uuid()
        val target = r.uuid(); val notes = r.str2()
        out.id == Msg.AvatarNotesUpdate && out.reliable &&
            target == peer && notes.length == AVATAR_NOTES_MAX_LENGTH
    }
    check("AvatarNotesReply parses, blank included") {
        val agent = UUID.fromString("11111111-1111-1111-1111-111111111111")
        val body = WireWriter().uuid(agent).uuid(peer)
            .str2("met at the fair").toByteArray()
        val parsed = Messages.parse(Msg.AvatarNotesReply, body)
        val blankBody = WireWriter().uuid(agent).uuid(other)
            .str2("").toByteArray()
        val blank = Messages.parse(Msg.AvatarNotesReply, blankBody)
        parsed is Incoming.AvatarNotesReply &&
            parsed.targetId == peer && parsed.notes == "met at the fair" &&
            blank is Incoming.AvatarNotesReply &&
            blank.targetId == other && blank.notes == ""
    }
    check("requestAvatarNotes and updateAvatarNotes send; reply dispatches") {
        val created = mutableListOf<AvatarNotesFakeCircuit>()
        val replies = java.util.concurrent.CopyOnWriteArrayList<Incoming.AvatarNotesReply>()
        val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc = RegionConnect(
            session(), scope,
            { _, _, _ -> AvatarNotesFakeCircuit().also { created += it } },
            onAvatarNotes = { replies += it },
        )
        val result = runBlocking { rc.connect(facts()) }
        val asked = rc.requestAvatarNotes(peer)
        val saved = rc.updateAvatarNotes(peer, "met at the fair")
        val agent = UUID.fromString("11111111-1111-1111-1111-111111111111")
        created[0].emit(
            Msg.AvatarNotesReply,
            WireWriter().uuid(agent).uuid(peer)
                .str2("met at the fair").toByteArray(),
        )
        var waited = 0
        while (replies.isEmpty() && waited < 200) {
            Thread.sleep(10); waited++
        }
        val generic = created[0].sent.filter { it.id == Msg.GenericMessage }
        val updates = created[0].sent.filter { it.id == Msg.AvatarNotesUpdate }
        val ok = result is RegionConnectResult.Connected &&
            asked && saved && generic.size == 1 && updates.size == 1 &&
            generic.all { it.reliable } && updates.all { it.reliable } &&
            replies.size == 1 && replies[0].targetId == peer &&
            replies[0].notes == "met at the fair"
        rc.disconnect(); scope.cancel()
        // Before connect: nothing sent, false returned.
        val scope2 = CoroutineScope(Dispatchers.Default + SupervisorJob())
        val rc2 = RegionConnect(session(), scope2, { _, _, _ ->
            AvatarNotesFakeCircuit()
        })
        val ok2 = !rc2.requestAvatarNotes(peer) &&
            !rc2.updateAvatarNotes(peer, "x")
        scope2.cancel()
        ok && ok2
    }
}
