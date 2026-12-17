package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaPermission
import app.linkpoint.quest.session.MediaPermissionKind
import app.linkpoint.quest.session.mediaPermission
import app.linkpoint.quest.session.mediaPermissionKind
import app.linkpoint.quest.session.mediaPermissionStatusLine
import java.io.File

/**
 * ProbeHarness section 480 (M6 step 426)
 * lives in its own file, like sections
 * 332-479. UNVERIFIED-ON-DEVICE.
 *
 * A media page's permission request is
 * refused and reported, never granted
 * and never silent: the wearer's
 * camera, microphone and location are
 * not handed to a media-prim page, and
 * only the coarse kind rides the
 * status line — never the origin. No
 * check claims a WebView ran.
 * Docs: docs/M6-MEDIA-PERMISSION.md.
 */
internal fun mediaPermissionChecks(seed: File) {
    // --- 480. M6, media permission,
    // step 426 (docs/M6-MEDIA-
    // PERMISSION.md).
    check("every kind is refused, object playing") {
        MediaPermissionKind.entries.all { kind ->
            mediaPermission(
                kind, objectMedia = true, paused = false,
            ) == MediaPermission.REFUSED
        }
    }
    check("every kind is refused, parcel paused") {
        MediaPermissionKind.entries.all { kind ->
            mediaPermission(
                kind, objectMedia = false, paused = true,
            ) == MediaPermission.REFUSED
        }
    }
    check("resources classify to coarse kinds") {
        mediaPermissionKind(
            listOf("android.webkit.resource.VIDEO_CAPTURE"),
        ) == MediaPermissionKind.CAMERA &&
            mediaPermissionKind(
                listOf(
                    "android.webkit.resource.AUDIO_CAPTURE",
                ),
            ) == MediaPermissionKind.MICROPHONE &&
            mediaPermissionKind(
                listOf(
                    "android.webkit.resource" +
                        ".PROTECTED_MEDIA_ID",
                ),
            ) == MediaPermissionKind.PROTECTED_MEDIA &&
            mediaPermissionKind(
                listOf("android.webkit.resource.MIDI_SYSEX"),
            ) == MediaPermissionKind.MIDI &&
            mediaPermissionKind(emptyList()) ==
                MediaPermissionKind.OTHER
    }
    check("most sensitive named kind wins") {
        mediaPermissionKind(
            listOf(
                "android.webkit.resource.AUDIO_CAPTURE",
                "android.webkit.resource.VIDEO_CAPTURE",
            ),
        ) == MediaPermissionKind.CAMERA
    }
    check("object refusal lines name face and kind") {
        mediaPermissionStatusLine(
            2, objectMedia = true,
            MediaPermissionKind.CAMERA,
            MediaPermission.REFUSED,
        ) == "FACE 2 CAMERA REFUSED" &&
            mediaPermissionStatusLine(
                0, objectMedia = true,
                MediaPermissionKind.MICROPHONE,
                MediaPermission.REFUSED,
            ) == "FACE 0 MIC REFUSED" &&
            mediaPermissionStatusLine(
                5, objectMedia = true,
                MediaPermissionKind.GEOLOCATION,
                MediaPermission.REFUSED,
            ) == "FACE 5 GEOLOCATION REFUSED"
    }
    check("parcel refusal line names parcel media") {
        mediaPermissionStatusLine(
            0, objectMedia = false,
            MediaPermissionKind.CAMERA,
            MediaPermission.REFUSED,
        ) == "PARCEL CAMERA REFUSED" &&
            mediaPermissionStatusLine(
                0, objectMedia = false,
                MediaPermissionKind.OTHER,
                MediaPermission.REFUSED,
            ) == "PARCEL PERMISSION REFUSED"
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("platform denies each ask, never grants") {
        val body = platform.substringAfter(
            "override fun onPermissionRequest(",
        ).substringBefore("webView.setDownloadListener")
        body.isNotEmpty() &&
            body.contains("request?.deny()") &&
            body.contains(
                "override fun " +
                    "onGeolocationPermissionsShowPrompt(",
            ) &&
            body.contains(
                "callback?.invoke(origin, false, false)",
            ) &&
            body.contains(
                "MediaPermissionKind.GEOLOCATION",
            ) &&
            !body.contains("grant(") &&
            !body.contains("onPageNavigation(")
    }
    check("report is current-only, through the pure model") {
        val body = platform.substringAfter(
            "private fun reportPermission(",
        ).substringBefore("Route one captured new-window")
        body.isNotEmpty() &&
            body.contains("if (!current(decoder)) return") &&
            body.contains("onPermissionRequest(") &&
            body.contains("mediaPermission(") &&
            body.contains("paused = decoder.paused")
    }
    check("asks ride the standing chrome client") {
        val chrome = platform.substringAfter(
            "webView.webChromeClient = object : WebChromeClient() {",
        ).substringBefore("webView.setDownloadListener")
        chrome.contains("override fun onJsAlert(") &&
            chrome.contains(
                "override fun onPermissionRequest(",
            ) &&
            chrome.contains(
                "onGeolocationPermissionsShowPrompt(",
            )
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity reports refusal, never navigates the sim") {
        val body = activity.substringAfter(
            "private fun onMediaPermission(",
        ).substringBefore("private fun onMediaHistoryRefused(")
        activity.contains("onPermissionRequest = {") &&
            body.isNotEmpty() &&
            body.contains("mediaPermissionStatusLine(") &&
            body.contains("mediaControlsStatus = line") &&
            body.contains("touchStatus = line") &&
            !body.contains("navigateMedia") &&
            !body.contains("controlMedia")
    }
}
