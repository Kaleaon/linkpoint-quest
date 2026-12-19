package app.linkpoint.quest.tools

import app.linkpoint.core.scene.MediaEntry
import app.linkpoint.core.scene.ObjectMediaPlayback
import app.linkpoint.quest.render.MediaFaceKey
import app.linkpoint.quest.session.MediaClickDecision
import app.linkpoint.quest.session.MediaClickDelivery
import app.linkpoint.quest.session.MediaClickOutcome
import app.linkpoint.quest.session.MediaClickPoint
import app.linkpoint.quest.session.MediaControlDecision
import app.linkpoint.quest.session.MediaControlOutcome
import app.linkpoint.quest.session.MediaControlsStyle
import app.linkpoint.quest.session.MediaDecoderCommand
import app.linkpoint.quest.session.MediaDecoderHistory
import app.linkpoint.quest.session.MediaDecoderPosition
import app.linkpoint.quest.session.MediaDecoderReconcile
import app.linkpoint.quest.session.MediaFaceControls
import app.linkpoint.quest.session.MediaHeadProbeRequest
import app.linkpoint.quest.session.MediaHistoryDecision
import app.linkpoint.quest.session.MediaHistoryMove
import app.linkpoint.quest.session.MediaKeyAction
import app.linkpoint.quest.session.MediaKeyDelivery
import app.linkpoint.quest.session.MediaKeyTarget
import app.linkpoint.quest.session.MediaNavigateDecision
import app.linkpoint.quest.session.MediaNavigateOutcome
import app.linkpoint.quest.session.MediaNavigateRequest
import app.linkpoint.quest.xr.MediaControlsPanelRow
import app.linkpoint.quest.xr.MediaControlsPanelState
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 568 (M6 step 514)
 * lives in its own file, like sections
 * 332-567. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-513 redacted the login,
 * capture, keyboard, conversation,
 * stored-log, script-dialog, friendship,
 * teleport, offer, group, classified,
 * membership, title, group-search,
 * profile, search, notes, notecard,
 * inventory, landmark, history,
 * saved-account, radar, mute-list,
 * object-inspect, pay, transactions,
 * objects, parcel and estate types.
 * The area-search types already stood
 * redacted and the pick-detail fetch
 * carries ids only, but the media
 * types still exposed their text:
 * page and stream addresses on the
 * click, control, decoder, probe, key,
 * navigate and history words, the
 * typed key character, and the media
 * controls panel's object name and
 * status. All now stand redacted; the
 * fields still carry the real values.
 * No check claims media was read on a
 * headset. Docs:
 * docs/M6-MEDIA-SECRET-TOSTRING.md.
 */
internal fun mediaSecretToStringChecks(
    seed: File,
) {
    // --- 568. M6, media secret toString,
    // step 514
    // (docs/M6-MEDIA-SECRET-TOSTRING.md).
    val id = UUID(0L, 514L)
    val key = MediaFaceKey(id, 2)
    val url = "https://secret.example/page"
    val impl = ObjectMediaPlayback.newImpl(
        id, -1, id,
        MediaEntry(homeUrl = url),
    )
    val clickDelivery = MediaClickDelivery(
        key, url, MediaClickPoint(3f, 4f),
    )
    check("click delivery word hides address") {
        !clickDelivery.toString().contains("secret") &&
            clickDelivery.toString()
                .contains("url=<redacted>") &&
            clickDelivery.toString()
                .contains("phase=DOWN") &&
            clickDelivery.url == url
    }
    val controlDecision = MediaControlDecision(
        impl, MediaControlOutcome.APPLIED,
    )
    val clickDecision = MediaClickDecision(
        impl, MediaClickOutcome.DELIVERED,
    )
    check("control and click words hide impl") {
        !controlDecision.toString().contains("secret") &&
            controlDecision.toString()
                .contains("impl=<redacted>") &&
            controlDecision.toString()
                .contains("outcome=APPLIED") &&
            !clickDecision.toString().contains("secret") &&
            clickDecision.toString()
                .contains("impl=<redacted>") &&
            clickDecision.toString()
                .contains("outcome=DELIVERED") &&
            controlDecision.impl.homeUrl == url
    }
    val position = MediaDecoderPosition(url, 7f, 9f)
    val history = MediaDecoderHistory(
        url, true, false,
        "https://secret.example/back", null,
    )
    check("position and history words hide addresses") {
        !position.toString().contains("secret") &&
            position.toString()
                .contains("url=<redacted>") &&
            position.toString()
                .contains("positionSeconds=7.0") &&
            !history.toString().contains("secret") &&
            history.toString()
                .contains("backUrl=<redacted>") &&
            history.toString()
                .contains("forwardUrl=null") &&
            history.toString()
                .contains("canGoBack=true") &&
            position.url == url &&
            history.backUrl ==
                "https://secret.example/back"
    }
    val faceControls = MediaFaceControls(
        faceIndex = 2,
        state = ObjectMediaPlayback
            .MediaPlaybackState.PLAYING,
        style = MediaControlsStyle.STANDARD,
        volume = 0.5f, focused = true,
        failed = false,
        position = position, history = history,
    )
    check("face controls word hides position, history") {
        val word = faceControls.toString()
        !word.contains("secret") &&
            word.contains("position=<redacted>") &&
            word.contains("history=<redacted>") &&
            word.contains("faceIndex=2") &&
            MediaFaceControls(
                2,
                ObjectMediaPlayback
                    .MediaPlaybackState.IDLE,
                MediaControlsStyle.MINI,
                1f, false, false,
            ).toString().contains("position=null") &&
            faceControls.position?.url == url
    }
    val start = MediaDecoderCommand.Start(
        key, url,
        ObjectMediaPlayback.MediaPlugin.WEB,
        512, 512, true, 0.5f, 7f, false,
    )
    val reconcile = MediaDecoderReconcile(
        listOf(start), listOf(key), 1, 2,
    )
    check("decoder start and reconcile hide address") {
        !start.toString().contains("secret") &&
            start.toString().contains("url=<redacted>") &&
            start.toString().contains("plugin=WEB") &&
            !reconcile.toString().contains("secret") &&
            reconcile.toString()
                .contains("commands=<redacted:1>") &&
            reconcile.toString()
                .contains("exhausted=<redacted:1>") &&
            reconcile.toString()
                .contains("pendingRetry=2") &&
            start.url == url
    }
    val headProbe = MediaHeadProbeRequest(key, url)
    check("head probe word hides address") {
        !headProbe.toString().contains("secret") &&
            headProbe.toString()
                .contains("url=<redacted>") &&
            headProbe.url == url
    }
    val charAction = MediaKeyAction.Char('§')
    val keyDelivery = MediaKeyDelivery(
        key, url, charAction,
    )
    val keyTarget = MediaKeyTarget(key, url)
    check("key words hide address, typed character") {
        !charAction.toString().contains("§") &&
            charAction.toString()
                .contains("ch=<redacted>") &&
            !keyDelivery.toString().contains("secret") &&
            !keyDelivery.toString().contains("§") &&
            keyDelivery.toString()
                .contains("action=<redacted>") &&
            !keyTarget.toString().contains("secret") &&
            keyTarget.toString()
                .contains("url=<redacted>") &&
            charAction.ch == '§' &&
            keyDelivery.url == url
    }
    val navigateDecision = MediaNavigateDecision(
        impl, MediaNavigateOutcome.ACCEPTED,
        url, "https://secret.example/bounce",
    )
    val navigateRequest = MediaNavigateRequest(key, url)
    check("navigate words hide addresses") {
        !navigateDecision.toString().contains("secret") &&
            navigateDecision.toString()
                .contains("impl=<redacted>") &&
            navigateDecision.toString()
                .contains("postUrl=<redacted>") &&
            navigateDecision.toString()
                .contains("bounceUrl=<redacted>") &&
            MediaNavigateDecision(
                impl, MediaNavigateOutcome.FAILED,
                null, null,
            ).toString().contains("postUrl=null") &&
            !navigateRequest.toString().contains("secret") &&
            navigateRequest.toString()
                .contains("url=<redacted>") &&
            navigateDecision.postUrl == url
    }
    val historyDecision = MediaHistoryDecision(
        MediaHistoryMove.REPORT_TO_SESSION, url,
        MediaNavigateOutcome.ACCEPTED,
    )
    check("history decision word hides target") {
        !historyDecision.toString().contains("secret") &&
            historyDecision.toString()
                .contains("targetUrl=<redacted>") &&
            historyDecision.toString()
                .contains("move=REPORT_TO_SESSION") &&
            MediaHistoryDecision(null).toString()
                .contains("targetUrl=null") &&
            historyDecision.targetUrl == url
    }
    val panelState = MediaControlsPanelState(
        objectName = "object-secret",
        rows = listOf(
            MediaControlsPanelRow(
                2, "PLAYING", false, 50, true,
            ),
        ),
        status = "status-secret",
    )
    check("media panel word hides name, status") {
        val word = panelState.toString()
        !word.contains("secret") &&
            word.contains("objectName=<redacted>") &&
            word.contains("rows=<redacted:1>") &&
            word.contains("status=<redacted>") &&
            panelState.objectName == "object-secret"
    }
    check("a list of the states hides every text") {
        !listOf(
            clickDelivery, controlDecision, position,
            clickDecision, faceControls, start,
            reconcile, headProbe, charAction,
            keyDelivery, keyTarget, navigateDecision,
            navigateRequest, history, historyDecision,
            panelState,
        ).toString().contains("secret")
    }
    check("all eighteen words are overridden") {
        val session = "app/src/main/kotlin/app/" +
            "linkpoint/quest/session/"
        val xr = "app/src/main/kotlin/app/linkpoint/" +
            "quest/xr/"
        fun overrides(path: String): Int =
            File(seed, path).readText()
                .split("override fun toString").size - 1
        overrides(session + "MediaClickDelivery.kt") == 2 &&
            overrides(session + "MediaControls.kt") == 4 &&
            overrides(session + "MediaDecoder.kt") == 4 &&
            overrides(session + "MediaHeadProbe.kt") == 1 &&
            overrides(session + "MediaKeyboard.kt") == 3 &&
            overrides(session + "MediaNavigate.kt") == 4 &&
            overrides(xr + "VrMediaControlsPanel.kt") == 1
    }
}
