package app.linkpoint.quest.tools

import app.linkpoint.core.net.Msg
import app.linkpoint.core.net.Received
import app.linkpoint.core.net.WireWriter
import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.MediaEntry
import app.linkpoint.core.scene.ObjectMediaPlayback
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SceneStore
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.TextureEntry
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.session.MediaClickOutcome
import app.linkpoint.quest.session.MediaControlAction
import app.linkpoint.quest.session.MediaControlOutcome
import app.linkpoint.quest.session.MediaGroupIdTracker
import app.linkpoint.quest.session.MediaNavigateOutcome
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.mediaGroupMember
import app.linkpoint.quest.session.mediaObjectNeedsGroupId
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 462 (M6 step 408) lives
 * in its own file, like sections 332-461.
 * UNVERIFIED-ON-DEVICE.
 *
 * Media group perms: the membership join,
 * the needs-group-id decision, the request
 * tracker's ask/retry/resolved discipline,
 * ownership landing in the store (standing,
 * pending-for-unknown, preserved across a
 * Full replacement), and the session entry
 * points deciding navigate/control/click on
 * real membership instead of the steps
 * 406/407 false. No check claims a real
 * properties request ran.
 * Docs: docs/M6-MEDIA-GROUP-PERMS.md.
 */
internal fun mediaGroupPermsChecks(seed: File) {
    val objectId = UUID(0, 4080)
    val mediaId = UUID(0, 4081)
    val diffuseId = UUID(0, 4082)
    val groupId = UUID(0, 4083)
    val otherGroupId = UUID(0, 4084)
    val ownerId = UUID(0, 4085)
    val agentId = UUID(0, 4086)
    fun entry(
        permsInteract: Int = ObjectMediaPlayback.PERM_GROUP,
        permsControl: Int = ObjectMediaPlayback.PERM_GROUP,
    ) = MediaEntry(
        homeUrl = "https://media.example/home",
        currentUrl = "https://media.example/home",
        autoPlay = true, autoLoop = true,
        widthPx = 640, heightPx = 360,
        permsInteract = permsInteract,
        permsControl = permsControl,
    )
    fun obj(
        group: UUID? = null,
        owner: UUID? = null,
        entries: List<MediaEntry?> = listOf(entry()),
        fullId: UUID = objectId,
    ) = SimObject(
        localId = 7L, fullId = fullId,
        position = Vec3(10f, 20f, 30f), rotation = Quat.IDENTITY,
        textures = TextureEntry(
            FaceAppearance(
                diffuseId, floatArrayOf(1f, 1f, 1f, 1f),
                1f, 1f, 0f,
            ),
            emptyMap(),
        ),
        mediaTextureIds = listOf(mediaId),
        mediaEntries = entries,
        ownerId = owner,
        groupId = group,
    )
    fun sessionWith(
        group: UUID?,
        groups: Set<UUID>,
    ): ViewerSession {
        val session = ViewerSession(
            "Test Resident", agentId.toString(),
        )
        session.store.putForTest(obj(group = group))
        session.applyAgentGroups(groups)
        session.snapshot()
        return session
    }
    /** A minimal ObjectUpdate (Full) body, per ObjectDecoder.full. */
    fun fullBody(localId: Long, fullId: UUID): ByteArray {
        val motion = WireWriter()
            .vec3(1f, 2f, 3f).bytes(ByteArray(48))
            .toByteArray()
        val w = WireWriter()
        w.u64(0L); w.u16(0); w.u8(1)
        w.u32(localId); w.u8(0)
        w.uuid(fullId); w.u32(0L)
        w.u8(9); w.u8(0); w.u8(0)
        w.vec3(0.5f, 0.5f, 0.5f)
        w.bin1(motion)
        w.u32(0L); w.u32(0L)
        w.u8(0); w.u8(0)
        w.u16(0); w.u16(50000)
        w.u8(100); w.u8(100)
        w.u8(0); w.u8(0); w.u8(0); w.u8(0); w.u8(0)
        w.u8(0); w.u8(0); w.u8(0); w.u8(0)
        w.u16(0); w.u16(50000); w.u16(0)
        w.bin2(ByteArray(0)); w.bin1(ByteArray(0))
        w.bin2(ByteArray(0)); w.bin2(ByteArray(0))
        w.str1(""); w.bytes(ByteArray(4)); w.str1("")
        w.bin1(ByteArray(0)); w.bin1(ByteArray(0))
        w.uuid(UUID(0, 0)); w.uuid(UUID(0, 0))
        w.f32(0f); w.u8(0); w.f32(0f)
        w.u8(0); w.vec3(0f, 0f, 0f); w.vec3(0f, 0f, 0f)
        return w.toByteArray()
    }

    // --- 462. M6, media group perms, step 408
    // (docs/M6-MEDIA-GROUP-PERMS.md).
    check("membership is the plain join, unknown never member") {
        mediaGroupMember(groupId, setOf(groupId)) &&
            !mediaGroupMember(groupId, setOf(otherGroupId)) &&
            !mediaGroupMember(null, setOf(groupId)) &&
            !mediaGroupMember(groupId, emptySet())
    }
    check("needs group id only when group bit could decide") {
        mediaObjectNeedsGroupId(obj(), agentId) &&
            // Anyone passes whoever asks.
            !mediaObjectNeedsGroupId(
                obj(entries = listOf(entry(
                    permsInteract = ObjectMediaPlayback.PERM_ALL,
                    permsControl = ObjectMediaPlayback.PERM_ALL,
                ))), agentId,
            ) &&
            // Owner-only never needs the group.
            !mediaObjectNeedsGroupId(
                obj(entries = listOf(entry(
                    permsInteract = ObjectMediaPlayback.PERM_OWNER,
                    permsControl = ObjectMediaPlayback.PERM_OWNER,
                ))), agentId,
            ) &&
            // Control group bit alone still needs it.
            mediaObjectNeedsGroupId(
                obj(entries = listOf(entry(
                    permsInteract = ObjectMediaPlayback.PERM_OWNER,
                ))), agentId,
            ) &&
            // Known group, own object, no media: no ask.
            !mediaObjectNeedsGroupId(obj(group = groupId), agentId) &&
            !mediaObjectNeedsGroupId(obj(owner = agentId), agentId) &&
            !mediaObjectNeedsGroupId(
                obj(entries = listOf(null)), agentId,
            )
    }
    check("tracker asks retries resolves and bounds") {
        val tracker = MediaGroupIdTracker()
        val due = tracker.due(listOf(obj()), agentId, 1_000L)
        tracker.markStarted(objectId, 1_000L)
        val inside = tracker.due(listOf(obj()), agentId, 2_000L)
        val after = tracker.due(
            listOf(obj()), agentId, 1_000L + 30_000L,
        )
        tracker.markResolved(objectId)
        val resolved = tracker.due(
            listOf(obj()), agentId, 1_000L + 60_000L,
        )
        val many = (0 until 12).map {
            obj(fullId = UUID(0, 4100L + it))
        }
        val bounded = MediaGroupIdTracker()
            .due(many, agentId, 0L)
        due == listOf(objectId) && inside.isEmpty() &&
            after == listOf(objectId) && resolved.isEmpty() &&
            bounded.size == MediaGroupIdTracker.MAX_PER_SNAPSHOT
    }
    check("ownership lands on standing object whole") {
        val store = SceneStore()
        store.putForTest(obj())
        val v0 = store.version
        store.applyObjectOwnership(objectId, ownerId, groupId)
        val landed = store.findByFullId(objectId)
        store.applyObjectOwnership(objectId, ownerId, groupId)
        landed?.ownerId == ownerId &&
            landed.groupId == groupId &&
            // Same answer again: no version churn.
            store.version == v0 + 1
    }
    check("pending ownership lands on full arrival") {
        val store = SceneStore()
        store.applyObjectOwnership(objectId, ownerId, groupId)
        store.process(
            Received(Msg.ObjectUpdate, fullBody(7L, objectId)),
        )
        val landed = store.findByFullId(objectId)
        landed?.ownerId == ownerId && landed.groupId == groupId
    }
    check("full replacement preserves told ownership") {
        val store = SceneStore()
        store.process(
            Received(Msg.ObjectUpdate, fullBody(7L, objectId)),
        )
        store.applyObjectOwnership(objectId, ownerId, groupId)
        // The plain Full form carries neither
        // owner nor group: neither is erased.
        store.process(
            Received(Msg.ObjectUpdate, fullBody(7L, objectId)),
        )
        val landed = store.findByFullId(objectId)
        landed?.ownerId == ownerId && landed.groupId == groupId
    }
    check("session group member navigates controls clicks") {
        val session = sessionWith(groupId, setOf(groupId))
        val posts = ArrayList<String>()
        session.mediaNavigatePost = { posts += it.url }
        val nav = session.navigateMedia(
            objectId, 0, "https://media.example/next",
        )
        val control = session.controlMedia(
            objectId, 0, MediaControlAction.PAUSE,
        )
        val click = session.clickMedia(objectId, 0)
        nav == MediaNavigateOutcome.ACCEPTED &&
            posts == listOf("https://media.example/next") &&
            control == MediaControlOutcome.APPLIED &&
            click == MediaClickOutcome.FOCUS_ONLY
    }
    check("session non-member group-only media refuses") {
        val session = sessionWith(groupId, setOf(otherGroupId))
        val nav = session.navigateMedia(
            objectId, 0, "https://media.example/next",
        )
        val control = session.controlMedia(
            objectId, 0, MediaControlAction.PAUSE,
        )
        val click = session.clickMedia(objectId, 0)
        // Blocked navigation bounces to current.
        nav == MediaNavigateOutcome.BOUNCED &&
            control == MediaControlOutcome.REFUSED_PERMS &&
            click == MediaClickOutcome.REFUSED_PERMS
    }
    check("session unknown group id refuses until told") {
        val session = sessionWith(null, setOf(groupId))
        val before = session.controlMedia(
            objectId, 0, MediaControlAction.PAUSE,
        )
        session.store.applyObjectOwnership(
            objectId, ownerId, groupId,
        )
        val after = session.controlMedia(
            objectId, 0, MediaControlAction.PAUSE,
        )
        before == MediaControlOutcome.REFUSED_PERMS &&
            after == MediaControlOutcome.APPLIED
    }
    check("agent groups replace whole and drop null uuid") {
        val session = ViewerSession(
            "Test Resident", agentId.toString(),
        )
        session.applyAgentGroups(listOf(groupId, UUID(0, 0)))
        val first = session.agentGroupIds
        session.applyAgentGroups(listOf(otherGroupId))
        first == setOf(groupId) &&
            session.agentGroupIds == setOf(otherGroupId)
    }
    check("snapshot asks group-id hook, disconnect clears") {
        val session = sessionWith(null, setOf(groupId))
        val asked = ArrayList<List<SimObject>>()
        session.mediaGroupIdRequest = { asked += it }
        session.snapshot()
        session.disconnect()
        asked.size == 1 &&
            asked[0].any { it.fullId == objectId } &&
            session.mediaGroupIdRequest == null &&
            session.agentGroupIds.isEmpty()
    }
    check("vendored objects scenestore blobs carry group id") {
        val objects = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/core/scene/Objects.kt",
        ).readText()
        val store = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/core/scene/SceneStore.kt",
        ).readText()
        objects.contains("val groupId: UUID? = null") &&
            store.contains("fun applyObjectOwnership")
    }
}
