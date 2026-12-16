package app.linkpoint.quest.tools

import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.MediaEntry
import app.linkpoint.core.scene.ObjectMediaPlayback
import app.linkpoint.core.scene.ObjectMediaPlayback.MediaPlaybackState
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.TextureEntry
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.render.MediaFaceKey
import app.linkpoint.quest.session.MediaDecoderCommand
import app.linkpoint.quest.session.MediaNavigateOutcome
import app.linkpoint.quest.session.MediaNavigateRequest
import app.linkpoint.quest.session.MediaPageNavigation
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.mediaPageNavigation
import app.linkpoint.quest.session.mediaPageNavigationStatusLine
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 472 (M6 step 418)
 * lives in its own file, like sections
 * 332-471. UNVERIFIED-ON-DEVICE.
 *
 * The caller navigateMedia waited for:
 * the pure page-navigation classification
 * (report a different http/https
 * document to the session; let the page
 * load subframes, the parcel page, an
 * exact reload and fragment moves;
 * block other schemes, blanks and a
 * paused page's move), the status
 * lines, a session end-to-end (live WEB
 * page -> classification -> navigateMedia
 * -> POST owed, impl LOADING on the new
 * URL with the plugin re-probing, the
 * snapshot reconcile stopping the old
 * decoder; a refused navigation
 * bouncing with no POST and the decoder
 * standing), plus platform/activity
 * pins. No check claims a WebView ran.
 * Docs: docs/M6-MEDIA-PAGE-NAVIGATE.md.
 */
internal fun mediaPageNavigateChecks(seed: File) {
    // --- 472. M6, media page navigate,
    // step 418 (docs/M6-MEDIA-PAGE-NAVIGATE.md).
    val home = "https://media.example/home"
    fun classify(
        candidate: String?,
        standing: String = home,
        mainFrame: Boolean = true,
        objectMedia: Boolean = true,
        paused: Boolean = false,
    ) = mediaPageNavigation(
        standing, candidate, mainFrame, objectMedia, paused,
    )

    check("different http document reports to session") {
        classify("https://media.example/next") ==
            MediaPageNavigation.REPORT_TO_SESSION &&
            classify("https://media.example/home?page=2") ==
            MediaPageNavigation.REPORT_TO_SESSION &&
            classify(
                "https://media.example/home",
                standing = "http://media.example/home",
            ) == MediaPageNavigation.REPORT_TO_SESSION &&
            classify(" HTTPS://media.example/next ") ==
            MediaPageNavigation.REPORT_TO_SESSION
    }
    check("reload and fragment moves load unreported") {
        classify(home) ==
            MediaPageNavigation.LET_PAGE_LOAD &&
            classify("$home#section") ==
            MediaPageNavigation.LET_PAGE_LOAD &&
            classify(
                home, standing = "$home#top",
            ) == MediaPageNavigation.LET_PAGE_LOAD &&
            classify("https://MEDIA.example/home") ==
            MediaPageNavigation.LET_PAGE_LOAD &&
            // The path stays case-sensitive.
            classify("https://media.example/Home") ==
            MediaPageNavigation.REPORT_TO_SESSION
    }
    check("subframe and parcel page load unreported") {
        classify(
            "https://else.example/frame", mainFrame = false,
        ) == MediaPageNavigation.LET_PAGE_LOAD &&
            classify(
                "https://else.example/page",
                objectMedia = false,
            ) == MediaPageNavigation.LET_PAGE_LOAD
    }
    check("other schemes and blanks block, standing data loads") {
        classify("mailto:someone@example.com") ==
            MediaPageNavigation.BLOCK &&
            classify("intent://scan#Intent;scheme=zxing;end") ==
            MediaPageNavigation.BLOCK &&
            classify("javascript:void(0)") ==
            MediaPageNavigation.BLOCK &&
            classify("data:text/html,<p>next</p>") ==
            MediaPageNavigation.BLOCK &&
            classify("") == MediaPageNavigation.BLOCK &&
            classify(null) == MediaPageNavigation.BLOCK &&
            classify(
                "data:text/html,<p>home</p>",
                standing = "data:text/html,<p>home</p>",
            ) == MediaPageNavigation.LET_PAGE_LOAD
    }
    check("paused page cannot navigate away") {
        classify(
            "https://media.example/next", paused = true,
        ) == MediaPageNavigation.BLOCK &&
            classify("$home#section", paused = true) ==
            MediaPageNavigation.LET_PAGE_LOAD
    }
    check("status lines report decision, never done") {
        mediaPageNavigationStatusLine(
            0, MediaNavigateOutcome.ACCEPTED,
        ) == "FACE 0 NAVIGATING" &&
            mediaPageNavigationStatusLine(
                2, MediaNavigateOutcome.BOUNCED,
            ) == "FACE 2 NAV BLOCKED" &&
            mediaPageNavigationStatusLine(
                1, MediaNavigateOutcome.FAILED,
            ) == "FACE 1 NAV FAILED" &&
            mediaPageNavigationStatusLine(3, null) ==
            "FACE 3 MEDIA GONE"
    }

    val objectId = UUID(0, 4180)
    fun liveSession(permsInteract: Int): ViewerSession {
        val session = ViewerSession(
            "Test Resident", objectId.toString(),
        )
        session.store.putForTest(
            SimObject(
                localId = 7L, fullId = objectId,
                position = Vec3(10f, 20f, 30f),
                rotation = Quat.IDENTITY,
                textures = TextureEntry(
                    FaceAppearance(
                        UUID(0, 4181),
                        floatArrayOf(1f, 1f, 1f, 1f),
                        1f, 1f, 0f,
                    ),
                    emptyMap(),
                ),
                mediaTextureIds = listOf(UUID(0, 4182)),
                mediaEntries = listOf(
                    MediaEntry(
                        homeUrl = home, currentUrl = home,
                        autoPlay = true, autoLoop = true,
                        widthPx = 640, heightPx = 360,
                        permsInteract = permsInteract,
                    ),
                ),
            ),
        )
        session.snapshot()
        session.applyMediaPlugin(
            MediaFaceKey(objectId, 0), home,
            ObjectMediaPlayback.MediaPlugin.WEB,
        )
        session.submitMediaFrame(
            objectId, 0,
            ObjectMediaPlayback.MediaFrame(
                640, 360, 0, 0, 640, 360,
                ByteArray(640 * 360 * 4),
            ),
        )
        session.snapshot()
        return session
    }

    check("accepted page navigation posts, stops old decoder") {
        val session = liveSession(ObjectMediaPlayback.PERM_ALL)
        val posted = ArrayList<MediaNavigateRequest>()
        val commands = ArrayList<MediaDecoderCommand>()
        session.mediaNavigatePost = { posted += it }
        session.mediaDecoderCommands = { commands += it }
        val candidate = "https://media.example/next"
        val kind = classify(candidate)
        val outcome = session.navigateMedia(
            objectId, 0, candidate,
        )
        val impl = session.mediaImpls
            .getValue(MediaFaceKey(objectId, 0))
        session.snapshot()
        val after = session.mediaImpls
            .getValue(MediaFaceKey(objectId, 0))
        kind == MediaPageNavigation.REPORT_TO_SESSION &&
            outcome == MediaNavigateOutcome.ACCEPTED &&
            posted.single().url == candidate &&
            impl.currentUrl == candidate &&
            impl.state == MediaPlaybackState.LOADING &&
            impl.plugin ==
            ObjectMediaPlayback.MediaPlugin.UNKNOWN &&
            // The plan does not revert it
            // before the sim echo, and the
            // reconcile stops the decoder
            // standing on the old URL while
            // the plugin re-probes.
            after.currentUrl == candidate &&
            commands.any {
                it is MediaDecoderCommand.Stop &&
                    it.key == MediaFaceKey(objectId, 0)
            } &&
            session.mediaSelfNavigatedCount == 1
    }
    check("refused page navigation bounces, decoder stands") {
        val session = liveSession(0)
        val posted = ArrayList<MediaNavigateRequest>()
        val commands = ArrayList<MediaDecoderCommand>()
        session.mediaNavigatePost = { posted += it }
        session.mediaDecoderCommands = { commands += it }
        val outcome = session.navigateMedia(
            objectId, 0, "https://media.example/next",
        )
        session.snapshot()
        val impl = session.mediaImpls
            .getValue(MediaFaceKey(objectId, 0))
        outcome == MediaNavigateOutcome.BOUNCED &&
            posted.isEmpty() &&
            impl.currentUrl == home &&
            impl.plugin ==
            ObjectMediaPlayback.MediaPlugin.WEB &&
            commands.none {
                it is MediaDecoderCommand.Stop
            }
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("platform intercepts and guards page loads") {
        platform.contains("shouldOverrideUrlLoading") &&
            platform.contains("onPageStarted") &&
            platform.contains("onPageNavigation(") &&
            platform.contains("PARCEL_MEDIA_KEY") &&
            platform.contains("decoder.pageFinished = false")
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity wires page navigation to navigateMedia") {
        activity.contains(
            "viewerSession?.navigateMedia(",
        ) &&
            activity.contains("onMediaPageNavigation") &&
            activity.contains(
                "mediaPageNavigationStatusLine(",
            )
    }
}
