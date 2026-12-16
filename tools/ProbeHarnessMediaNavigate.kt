package app.linkpoint.quest.tools

import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.MediaEntry
import app.linkpoint.core.scene.ObjectMediaPlayback
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaImplState
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlaybackState
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlugin
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.TextureEntry
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.render.MediaFaceKey
import app.linkpoint.quest.session.MediaNavigateOutcome
import app.linkpoint.quest.session.MediaNavigateRequest
import app.linkpoint.quest.session.MediaNavigateTracker
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.decideMediaNavigate
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 460 (M6 step 406) lives
 * in its own file, like sections 332-459.
 * UNVERIFIED-ON-DEVICE.
 *
 * Outbound object-media navigation: the pure
 * decision (whitelist/perms accept, blocked
 * bounce current → home → fail/unload, plugin
 * reset on a changed http URL), the POST
 * tracker's dedup/retry/supersede, the exact
 * vendored payload shape, and the session
 * entry point (accepted queues the POST hook
 * and survives the plan step until the sim's
 * echo; bounced POSTs nothing). No check here
 * claims a real POST ran — the network side is
 * the same LLSD idiom steps 404/405 pinned.
 * Docs: docs/M6-MEDIA-NAVIGATE.md.
 */
internal fun mediaNavigateChecks(seed: File) {
    val objectId = UUID(0, 4060)
    val mediaId = UUID(0, 4061)
    val diffuseId = UUID(0, 4062)
    fun entry(
        home: String = "https://media.example/home",
        current: String = "https://media.example/home",
        whitelistEnable: Boolean = false,
        whitelist: List<String> = emptyList(),
        permsInteract: Int = ObjectMediaPlayback.PERM_ALL,
    ) = MediaEntry(
        homeUrl = home, currentUrl = current, autoPlay = true,
        autoLoop = true, widthPx = 640, heightPx = 360,
        whitelistEnable = whitelistEnable, whitelist = whitelist,
        permsInteract = permsInteract,
    )
    fun impl(
        current: String = "https://media.example/home",
        home: String = "https://media.example/home",
        state: MediaPlaybackState = MediaPlaybackState.PLAYING,
        plugin: MediaPlugin = MediaPlugin.WEB,
    ): MediaImplState = ObjectMediaPlayback.newImpl(
        objectId, 0, mediaId, entry(home = home, current = current),
    ).copy(
        currentUrl = current, homeUrl = home,
        state = state, plugin = plugin, hasSource = true,
    )
    fun key() = MediaFaceKey(objectId, 0)
    fun sessionWith(e: MediaEntry): ViewerSession {
        val session = ViewerSession("Test Resident", objectId.toString())
        session.store.putForTest(
            SimObject(
                localId = 7L, fullId = objectId,
                position = Vec3(10f, 20f, 30f), rotation = Quat.IDENTITY,
                textures = TextureEntry(
                    FaceAppearance(
                        diffuseId, floatArrayOf(1f, 1f, 1f, 1f),
                        1f, 1f, 0f,
                    ),
                    emptyMap(),
                ),
                mediaTextureIds = listOf(mediaId),
                mediaEntries = listOf(e),
            ),
        )
        session.snapshot()
        return session
    }

    // --- 460. M6, media navigate, step 406
    // (docs/M6-MEDIA-NAVIGATE.md).
    check("allowed navigation loads and owes the post") {
        val d = decideMediaNavigate(
            entry(), impl(), "https://media.example/next",
            isOwner = false, isGroupMember = false,
        )
        d.outcome == MediaNavigateOutcome.ACCEPTED &&
            d.postUrl == "https://media.example/next" &&
            d.bounceUrl == null &&
            d.impl.currentUrl == "https://media.example/next" &&
            d.impl.state == MediaPlaybackState.LOADING
    }
    check("whitelist failure bounces to the current url") {
        val e = entry(
            whitelistEnable = true,
            whitelist = listOf("https://allowed.example/"),
        )
        val blocked = decideMediaNavigate(
            e, impl(), "https://media.example/next",
            isOwner = true, isGroupMember = true,
        )
        val allowed = decideMediaNavigate(
            e, impl(), "https://allowed.example/page",
            isOwner = false, isGroupMember = false,
        )
        blocked.outcome == MediaNavigateOutcome.BOUNCED &&
            blocked.postUrl == null &&
            blocked.bounceUrl == "https://media.example/home" &&
            blocked.impl.currentUrl == "https://media.example/home" &&
            allowed.outcome == MediaNavigateOutcome.ACCEPTED
    }
    check("perms interact gates by owner group anyone") {
        val ownerOnly = entry(
            permsInteract = ObjectMediaPlayback.PERM_OWNER,
        )
        val groupOnly = entry(
            permsInteract = ObjectMediaPlayback.PERM_GROUP,
        )
        decideMediaNavigate(
            ownerOnly, impl(), "https://media.example/next",
            isOwner = false, isGroupMember = true,
        ).outcome == MediaNavigateOutcome.BOUNCED &&
            decideMediaNavigate(
                ownerOnly, impl(), "https://media.example/next",
                isOwner = true, isGroupMember = false,
            ).outcome == MediaNavigateOutcome.ACCEPTED &&
            decideMediaNavigate(
                groupOnly, impl(), "https://media.example/next",
                isOwner = false, isGroupMember = true,
            ).outcome == MediaNavigateOutcome.ACCEPTED &&
            decideMediaNavigate(
                groupOnly, impl(), "https://media.example/next",
                isOwner = true, isGroupMember = false,
            ).outcome == MediaNavigateOutcome.BOUNCED
    }
    check("bounce falls to home then fails and unloads") {
        val toHome = decideMediaNavigate(
            entry(permsInteract = 0),
            impl(current = "", state = MediaPlaybackState.IDLE),
            "https://media.example/next",
            isOwner = false, isGroupMember = false,
        )
        val failed = decideMediaNavigate(
            entry(home = "", current = "", permsInteract = 0),
            impl(
                current = "", home = "",
                state = MediaPlaybackState.IDLE,
            ),
            "https://media.example/next",
            isOwner = false, isGroupMember = false,
        )
        toHome.outcome == MediaNavigateOutcome.BOUNCED &&
            toHome.bounceUrl == "https://media.example/home" &&
            toHome.impl.state == MediaPlaybackState.LOADING &&
            failed.outcome == MediaNavigateOutcome.FAILED &&
            failed.impl.failed &&
            failed.impl.currentUrl.isEmpty() &&
            !failed.impl.hasSource &&
            failed.impl.state == MediaPlaybackState.IDLE
    }
    check("blank candidate is blocked, never an unload") {
        val d = decideMediaNavigate(
            entry(), impl(), "",
            isOwner = true, isGroupMember = true,
        )
        d.outcome == MediaNavigateOutcome.BOUNCED &&
            d.impl.currentUrl == "https://media.example/home"
    }
    check("changed http url resets plugin, reload keeps it") {
        val changed = decideMediaNavigate(
            entry(), impl(), "https://media.example/video",
            isOwner = false, isGroupMember = false,
        )
        val reload = decideMediaNavigate(
            entry(), impl(), "https://media.example/home",
            isOwner = false, isGroupMember = false,
        )
        val scheme = decideMediaNavigate(
            entry(), impl(), "libvlc://stream.example/x",
            isOwner = false, isGroupMember = false,
        )
        changed.impl.plugin == MediaPlugin.UNKNOWN &&
            changed.impl.needsNewTexture &&
            reload.impl.plugin == MediaPlugin.WEB &&
            scheme.impl.plugin == MediaPlugin.VIDEO
    }
    check("payload is exactly the vendored navigate shape") {
        val payload = ObjectMediaPlayback.navigatePayload(
            objectId, 3, "https://media.example/next",
        )
        payload.keys == setOf("object_id", "current_url", "texture_index") &&
            payload["object_id"] == objectId &&
            payload["current_url"] == "https://media.example/next" &&
            payload["texture_index"] == 3
    }
    check("tracker dedups in-flight and bounds retry") {
        val tracker = MediaNavigateTracker()
        val request = MediaNavigateRequest(
            key(), "https://media.example/next",
        )
        val started = tracker.tryStart(request, nowMs = 0)
        val duplicate = tracker.tryStart(request, nowMs = 0)
        tracker.markFailed(request, nowMs = 0)
        val tooSoon = tracker.tryStart(
            request, MediaNavigateTracker.RETRY_MS - 1,
        )
        val afterRetry = tracker.tryStart(
            request, MediaNavigateTracker.RETRY_MS,
        )
        started && !duplicate && !tooSoon && afterRetry &&
            tracker.inFlightCount == 1
    }
    check("tracker supersede drops the stale completion") {
        val tracker = MediaNavigateTracker()
        val first = MediaNavigateRequest(
            key(), "https://media.example/first",
        )
        val second = MediaNavigateRequest(
            key(), "https://media.example/second",
        )
        tracker.tryStart(first, nowMs = 0)
        val superseded = tracker.tryStart(second, nowMs = 0)
        tracker.markLanded(first)
        val stillFlying = tracker.inFlightCount == 1 &&
            !tracker.tryStart(second, nowMs = 0)
        tracker.markLanded(second)
        superseded && stillFlying && tracker.inFlightCount == 0
    }
    check("session accepted navigation queues post, survives plan") {
        val session = sessionWith(entry())
        val posted = ArrayList<MediaNavigateRequest>()
        session.mediaNavigatePost = { posted += it }
        val outcome = session.navigateMedia(
            objectId, 0, "https://media.example/next",
        )
        val before = session.mediaImpls.getValue(key())
        // The standing entry still reads the old
        // URL (no sim echo yet): the plan step
        // must not navigate straight back.
        session.snapshot()
        val after = session.mediaImpls.getValue(key())
        outcome == MediaNavigateOutcome.ACCEPTED &&
            posted.size == 1 &&
            posted[0].url == "https://media.example/next" &&
            before.currentUrl == "https://media.example/next" &&
            after.currentUrl == "https://media.example/next" &&
            after.state == MediaPlaybackState.LOADING &&
            session.mediaSelfNavigatedCount == 1
    }
    check("session bounce posts nothing, no impl answers null") {
        val session = sessionWith(entry(permsInteract = 0))
        val posted = ArrayList<MediaNavigateRequest>()
        session.mediaNavigatePost = { posted += it }
        val outcome = session.navigateMedia(
            objectId, 0, "https://media.example/next",
        )
        val missing = session.navigateMedia(
            UUID(0, 4063), 0, "https://media.example/next",
        )
        outcome == MediaNavigateOutcome.BOUNCED &&
            posted.isEmpty() && missing == null &&
            session.mediaImpls.getValue(key()).currentUrl ==
                "https://media.example/home"
    }
    check("connect wires the navigate hook and capability") {
        val text = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/session/" +
                "RegionConnect.kt",
        ).readText()
        text.contains("session.mediaNavigatePost") &&
            text.contains("ObjectMediaNavigate") &&
            text.contains("mediaNavigateTracker.clear()")
    }
}
