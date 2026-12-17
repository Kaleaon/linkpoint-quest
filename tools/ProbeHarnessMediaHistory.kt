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
import app.linkpoint.quest.session.MediaHistoryDirection
import app.linkpoint.quest.session.MediaHistoryMove
import app.linkpoint.quest.session.MediaNavigateOutcome
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.mediaDecoderHistory
import app.linkpoint.quest.session.mediaHistoryMove
import app.linkpoint.quest.session.mediaHistoryStatusLine
import app.linkpoint.quest.xr.MediaControlsPanelHit
import app.linkpoint.quest.xr.MediaControlsPanelLayout
import app.linkpoint.quest.xr.MediaControlsPanelRow
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 476 (M6 step 422)
 * lives in its own file, like sections
 * 332-475. UNVERIFIED-ON-DEVICE.
 *
 * Media page back/forward history: the
 * pure sanitize/classify/status rules
 * (target gated before any goBack —
 * a different object document reports
 * to the session, the standing
 * document and parcel http/https go in
 * place, no history / unnamed target /
 * other scheme / paused refuse with
 * the page unmoved), a session
 * end-to-end (live WEB page -> history
 * report -> fragment back in place,
 * document back through the step-406
 * gate with POST owed and history
 * consumed, refused back bouncing
 * with page and history standing),
 * the panel BACK/FWD slots drawn only
 * from reported can-go words, plus
 * platform/activity pins. No check
 * claims a WebView ran.
 * Docs: docs/M6-MEDIA-HISTORY.md.
 */
internal fun mediaHistoryChecks(seed: File) {
    // --- 476. M6, media history, step 422
    // (docs/M6-MEDIA-HISTORY.md).
    val page = "https://media.example/page"
    fun history(
        back: String?,
        forward: String? = null,
        canBack: Boolean = back != null,
        canForward: Boolean = forward != null,
    ) = mediaDecoderHistory(
        page, canBack, canForward, back, forward,
    )
    fun move(
        hist: app.linkpoint.quest.session.MediaDecoderHistory?,
        direction: MediaHistoryDirection =
            MediaHistoryDirection.BACK,
        objectMedia: Boolean = true,
        paused: Boolean = false,
    ) = mediaHistoryMove(
        page, hist, direction, objectMedia, paused,
    )

    check("history sanitize: blank standing refused, targets trimmed") {
        mediaDecoderHistory(" ", true, false, page, null) ==
            null &&
            history(" https://media.example/prev ")?.backUrl ==
            "https://media.example/prev" &&
            history("  ", canBack = true)?.backUrl == null &&
            history(null, canBack = true)?.canGoBack == true
    }
    check("object document back/forward reports to the gate") {
        move(history("https://media.example/prev")) ==
            MediaHistoryMove.REPORT_TO_SESSION &&
            move(
                history(
                    null,
                    forward = "https://media.example/next",
                ),
                MediaHistoryDirection.FORWARD,
            ) == MediaHistoryMove.REPORT_TO_SESSION
    }
    check("standing document and fragment go in place") {
        move(history(page)) == MediaHistoryMove.GO_IN_PLACE &&
            move(history("$page#section")) ==
            MediaHistoryMove.GO_IN_PLACE &&
            move(history("$page#section"), paused = true) ==
            MediaHistoryMove.GO_IN_PLACE
    }
    check("parcel http/https goes in place, rest blocks") {
        move(
            history("https://parcel.example/prev"),
            objectMedia = false,
        ) == MediaHistoryMove.GO_IN_PLACE &&
            move(
                history("mailto:a@example.com"),
                objectMedia = false,
            ) == MediaHistoryMove.BLOCKED &&
            move(
                history("https://parcel.example/prev"),
                objectMedia = false, paused = true,
            ) == MediaHistoryMove.BLOCKED &&
            move(
                history("$page#section"),
                objectMedia = false, paused = true,
            ) == MediaHistoryMove.GO_IN_PLACE
    }
    check("object other scheme and paused document block") {
        move(history("intent://x")) ==
            MediaHistoryMove.BLOCKED &&
            move(
                history("https://media.example/prev"),
                paused = true,
            ) == MediaHistoryMove.BLOCKED
    }
    check("no history, unnamed target and stale list refuse") {
        move(null) == MediaHistoryMove.NO_HISTORY &&
            move(history(null, canBack = false)) ==
            MediaHistoryMove.NO_HISTORY &&
            move(history(null, canBack = true)) ==
            MediaHistoryMove.UNKNOWN_TARGET &&
            mediaHistoryMove(
                "https://media.example/other",
                history("https://media.example/prev"),
                MediaHistoryDirection.BACK,
                objectMedia = true, paused = false,
            ) == MediaHistoryMove.NO_HISTORY
    }
    check("status lines name the move, never the URL") {
        mediaHistoryStatusLine(
            2, objectMedia = true,
            MediaHistoryDirection.BACK,
            MediaHistoryMove.GO_IN_PLACE,
        ) == "FACE 2 GOING BACK" &&
            mediaHistoryStatusLine(
                2, objectMedia = true,
                MediaHistoryDirection.FORWARD,
                MediaHistoryMove.GO_IN_PLACE,
            ) == "FACE 2 GOING FWD" &&
            mediaHistoryStatusLine(
                0, objectMedia = true,
                MediaHistoryDirection.BACK,
                MediaHistoryMove.NO_HISTORY,
            ) == "FACE 0 NO HISTORY" &&
            mediaHistoryStatusLine(
                0, objectMedia = false,
                MediaHistoryDirection.BACK,
                MediaHistoryMove.BLOCKED,
            ) == "PARCEL HISTORY BLOCKED" &&
            mediaHistoryStatusLine(
                0, objectMedia = true,
                MediaHistoryDirection.BACK, null,
            ) == "FACE 0 MEDIA GONE"
    }

    val objectId = UUID(0, 4220)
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
                        UUID(0, 4221),
                        floatArrayOf(1f, 1f, 1f, 1f),
                        1f, 1f, 0f,
                    ),
                    emptyMap(),
                ),
                mediaTextureIds = listOf(UUID(0, 4222)),
                mediaEntries = listOf(
                    MediaEntry(
                        homeUrl = page, currentUrl = page,
                        autoPlay = true, autoLoop = false,
                        widthPx = 640, heightPx = 360,
                        permsInteract = permsInteract,
                    ),
                ),
            ),
        )
        session.snapshot()
        session.applyMediaPlugin(
            MediaFaceKey(objectId, 0), page,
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

    check("fragment back goes in place, impl unmoved") {
        val session = liveSession(ObjectMediaPlayback.PERM_ALL)
        val ordered = ArrayList<MediaHistoryDirection>()
        session.mediaHistoryMove = { _, _, direction ->
            ordered += direction
        }
        val reported = session.reportMediaHistory(
            objectId, 0, page,
            canGoBack = true, canGoForward = false,
            backUrl = "$page#top", forwardUrl = null,
        )
        val row = session.mediaControlRows(objectId).single()
        val decision = session.moveMediaHistory(
            objectId, 0, MediaHistoryDirection.BACK,
        )
        val impl = session.mediaImpls
            .getValue(MediaFaceKey(objectId, 0))
        reported &&
            row.history?.canGoBack == true &&
            decision.move == MediaHistoryMove.GO_IN_PLACE &&
            ordered == listOf(MediaHistoryDirection.BACK) &&
            impl.currentUrl == page &&
            impl.state == MediaPlaybackState.PLAYING &&
            session.mediaHistoryMovesInPlace == 1
    }
    check("document back rides the gate, POST owed, list consumed") {
        val session = liveSession(ObjectMediaPlayback.PERM_ALL)
        val posts = ArrayList<String>()
        session.mediaNavigatePost = { posts += it.url }
        var inPlace = 0
        session.mediaHistoryMove = { _, _, _ -> inPlace++ }
        session.reportMediaHistory(
            objectId, 0, page,
            canGoBack = true, canGoForward = true,
            backUrl = "https://media.example/prev",
            forwardUrl = "https://media.example/next",
        )
        val decision = session.moveMediaHistory(
            objectId, 0, MediaHistoryDirection.BACK,
        )
        val impl = session.mediaImpls
            .getValue(MediaFaceKey(objectId, 0))
        decision.move ==
            MediaHistoryMove.REPORT_TO_SESSION &&
            decision.outcome == MediaNavigateOutcome.ACCEPTED &&
            posts == listOf("https://media.example/prev") &&
            inPlace == 0 &&
            impl.currentUrl == "https://media.example/prev" &&
            impl.state == MediaPlaybackState.LOADING &&
            session.mediaHistory(objectId, 0) == null &&
            session.mediaHistoryMovesReported == 1
    }
    check("refused back bounces, page and history stand") {
        val session = liveSession(0)
        val posts = ArrayList<String>()
        session.mediaNavigatePost = { posts += it.url }
        var inPlace = 0
        session.mediaHistoryMove = { _, _, _ -> inPlace++ }
        session.reportMediaHistory(
            objectId, 0, page,
            canGoBack = true, canGoForward = false,
            backUrl = "https://media.example/prev",
            forwardUrl = null,
        )
        val decision = session.moveMediaHistory(
            objectId, 0, MediaHistoryDirection.BACK,
        )
        val impl = session.mediaImpls
            .getValue(MediaFaceKey(objectId, 0))
        decision.outcome == MediaNavigateOutcome.BOUNCED &&
            posts.isEmpty() && inPlace == 0 &&
            impl.currentUrl == page &&
            session.mediaHistory(objectId, 0)?.canGoBack == true
    }
    check("no report, stale URL and no hook move nothing") {
        val session = liveSession(ObjectMediaPlayback.PERM_ALL)
        val none = session.moveMediaHistory(
            objectId, 0, MediaHistoryDirection.BACK,
        )
        val stale = session.reportMediaHistory(
            objectId, 0, "https://media.example/other",
            canGoBack = true, canGoForward = false,
            backUrl = page, forwardUrl = null,
        )
        session.reportMediaHistory(
            objectId, 0, page,
            canGoBack = true, canGoForward = false,
            backUrl = "$page#top", forwardUrl = null,
        )
        // No hook wired: in-place refuses
        // as unknown, never claims a move.
        val unhooked = session.moveMediaHistory(
            objectId, 0, MediaHistoryDirection.BACK,
        )
        none.move == MediaHistoryMove.NO_HISTORY &&
            !stale &&
            unhooked.move == MediaHistoryMove.UNKNOWN_TARGET &&
            session.mediaHistoryMovesInPlace == 0
    }
    check("panel BACK/FWD only from reported can-go words") {
        val rows = listOf(
            MediaControlsPanelRow(
                faceIndex = 0, stateLabel = "PLAYING",
                mini = false, volumePercent = 100,
                focused = false, canGoBack = true,
            ),
            MediaControlsPanelRow(
                faceIndex = 1, stateLabel = "PLAYING",
                mini = false, volumePercent = 100,
                focused = false,
                positionLabel = "0:42/1:30",
                canGoBack = true, canGoForward = true,
            ),
        )
        fun centre(row: Int, slot: Int): Pair<Float, Float> {
            val r = MediaControlsPanelLayout.buttonRect(row, slot)
            return (r.x + r.w / 2) to (r.y + r.h / 2)
        }
        val back = centre(
            0, MediaControlsPanelLayout.SLOT_SEEK_BACK,
        )
        val fwd = centre(
            0, MediaControlsPanelLayout.SLOT_SEEK_FORWARD,
        )
        val seek = centre(
            1, MediaControlsPanelLayout.SLOT_SEEK_BACK,
        )
        MediaControlsPanelLayout.hitAt(
            back.first, back.second, rows,
        ) == MediaControlsPanelHit.HistoryBack(0) &&
            MediaControlsPanelLayout.hitAt(
                fwd.first, fwd.second, rows,
            ) == null &&
            // A reported position keeps the
            // slots: seek never contends.
            MediaControlsPanelLayout.hitAt(
                seek.first, seek.second, rows,
            ) == MediaControlsPanelHit.SeekBack(1)
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("platform reports list, re-gates before goBack") {
        val move = platform.substringAfter(
            "override fun moveHistory(",
        ).substringBefore("override fun release()")
        platform.contains("copyBackForwardList()") &&
            platform.contains("canGoBack()") &&
            platform.contains("canGoForward()") &&
            platform.contains("doUpdateVisitedHistory(") &&
            move.contains("mediaHistoryMove(") &&
            move.contains("decoder.webView.goBack()") &&
            move.contains("decoder.webView.goForward()") &&
            move.indexOf("mediaHistoryMove(") <
            move.indexOf("decoder.webView.goBack()") &&
            !move.contains("onPageNavigation")
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity wires report, dispatch and refusal") {
        val handler = activity.substringAfter(
            "private fun onMediaHistoryRefused(",
        ).substringBefore("Drop the media keyboard")
        activity.contains("onHistory = {") &&
            activity.contains("reportMediaHistory(") &&
            activity.contains("mediaHistoryMove =") &&
            activity.contains("moveMediaHistory(") &&
            activity.contains("HistoryBack") &&
            handler.isNotEmpty() &&
            !handler.contains("navigateMedia")
    }
}
