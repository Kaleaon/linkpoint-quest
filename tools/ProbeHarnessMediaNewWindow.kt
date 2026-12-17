package app.linkpoint.quest.tools

import app.linkpoint.quest.session.MediaNewWindow
import app.linkpoint.quest.session.mediaNewWindow
import app.linkpoint.quest.session.mediaNewWindowStatusLine
import java.io.File

/**
 * ProbeHarness section 475 (M6 step 421)
 * lives in its own file, like sections
 * 332-474. UNVERIFIED-ON-DEVICE.
 *
 * Media new windows routed in place:
 * the pure classification/status rules
 * plus platform/activity pins (a real
 * chrome client capturing the candidate,
 * gestureless popups off, refusal
 * handler never navigating the sim).
 * No check claims a WebView ran.
 * Docs: docs/M6-MEDIA-NEW-WINDOW.md.
 */
internal fun mediaNewWindowChecks(seed: File) {
    // --- 475. M6, media new window, step 421
    // (docs/M6-MEDIA-NEW-WINDOW.md).
    val standing = "https://media.example/page"
    check("object _blank to a new document reports to the gate") {
        mediaNewWindow(
            standing, "https://media.example/other",
            objectMedia = true, paused = false,
            userGesture = true,
        ) == MediaNewWindow.REPORT_TO_SESSION &&
            mediaNewWindow(
                standing, " http://else.example/x ",
                objectMedia = true, paused = false,
                userGesture = true,
            ) == MediaNewWindow.REPORT_TO_SESSION
    }
    check("object same document or fragment loads in place") {
        mediaNewWindow(
            standing, standing,
            objectMedia = true, paused = false,
            userGesture = true,
        ) == MediaNewWindow.LOAD_IN_PLACE &&
            mediaNewWindow(
                standing, "$standing#section",
                objectMedia = true, paused = false,
                userGesture = true,
            ) == MediaNewWindow.LOAD_IN_PLACE
    }
    check("parcel http/https loads in place, no gate to report to") {
        mediaNewWindow(
            standing, "https://parcel.example/next",
            objectMedia = false, paused = false,
            userGesture = true,
        ) == MediaNewWindow.LOAD_IN_PLACE
    }
    check("blank and about:blank shells are refused") {
        mediaNewWindow(
            standing, null,
            objectMedia = true, paused = false,
            userGesture = true,
        ) == MediaNewWindow.REFUSED &&
            mediaNewWindow(
                standing, "  ",
                objectMedia = false, paused = false,
                userGesture = true,
            ) == MediaNewWindow.REFUSED &&
            mediaNewWindow(
                standing, "about:blank",
                objectMedia = true, paused = false,
                userGesture = true,
            ) == MediaNewWindow.REFUSED
    }
    check("other schemes are blocked whole, object and parcel") {
        mediaNewWindow(
            standing, "mailto:a@example.com",
            objectMedia = true, paused = false,
            userGesture = true,
        ) == MediaNewWindow.BLOCKED &&
            mediaNewWindow(
                standing, "intent://x",
                objectMedia = false, paused = false,
                userGesture = true,
            ) == MediaNewWindow.BLOCKED &&
            mediaNewWindow(
                standing, "javascript:alert(1)",
                objectMedia = true, paused = false,
                userGesture = true,
            ) == MediaNewWindow.BLOCKED
    }
    check("a paused page's new window is blocked, both kinds") {
        mediaNewWindow(
            standing, "https://media.example/other",
            objectMedia = true, paused = true,
            userGesture = true,
        ) == MediaNewWindow.BLOCKED &&
            mediaNewWindow(
                standing, "https://parcel.example/next",
                objectMedia = false, paused = true,
                userGesture = true,
            ) == MediaNewWindow.BLOCKED
    }
    check("a gestureless script popup is refused") {
        mediaNewWindow(
            standing, "https://ads.example/pop",
            objectMedia = true, paused = false,
            userGesture = false,
        ) == MediaNewWindow.REFUSED &&
            mediaNewWindow(
                standing, "https://ads.example/pop",
                objectMedia = false, paused = false,
                userGesture = false,
            ) == MediaNewWindow.REFUSED
    }
    check("status lines name face or parcel, never the URL") {
        mediaNewWindowStatusLine(
            2, objectMedia = true,
            MediaNewWindow.REFUSED,
        ) == "FACE 2 NEW WINDOW REFUSED" &&
            mediaNewWindowStatusLine(
                0, objectMedia = true,
                MediaNewWindow.BLOCKED,
            ) == "FACE 0 NEW WINDOW BLOCKED" &&
            mediaNewWindowStatusLine(
                0, objectMedia = false,
                MediaNewWindow.REFUSED,
            ) == "PARCEL NEW WINDOW REFUSED" &&
            mediaNewWindowStatusLine(
                0, objectMedia = false,
                MediaNewWindow.BLOCKED,
            ) == "PARCEL NEW WINDOW BLOCKED"
    }
    val platform = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/media/" +
            "AndroidMediaDecoderSource.kt",
    ).readText()
    check("platform captures new windows, popups stay gesture-only") {
        platform.contains("setSupportMultipleWindows(true)") &&
            platform.contains(
                "javaScriptCanOpenWindowsAutomatically",
            ) &&
            platform.contains("onCreateWindow(") &&
            platform.contains("WebViewTransport") &&
            platform.contains("resultMsg.sendToTarget()") &&
            platform.contains("routeNewWindow(decoder, candidate)") &&
            platform.contains("transport.destroy()")
    }
    check("route reports object, loads in place, else only reports") {
        val route = platform.substringAfter(
            "private fun routeNewWindow(",
        ).substringBefore(
            "One intercepted navigation",
        )
        route.isNotEmpty() &&
            // Step 423: object candidates
            // probe disposition first, then
            // report through onPageNavigation.
            route.contains("probeThenReport(") &&
            route.contains("decoder.webView.loadUrl(") &&
            route.contains("onNewWindow(decoder.key") &&
            !route.contains("navigateMedia")
    }
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    check("activity wires and reports refusal, never navigates") {
        val handler = activity.substringAfter(
            "private fun onMediaNewWindow(",
        ).substringBefore(
            "Drop the media keyboard",
        )
        activity.contains("onNewWindow = {") &&
            handler.isNotEmpty() &&
            !handler.contains("navigateMedia") &&
            handler.contains("mediaControlsStatus = line") &&
            handler.contains("touchStatus = line")
    }
}
