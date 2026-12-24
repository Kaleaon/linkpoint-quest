package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 792 (M6 step 738)
 * lives in its own file, like sections
 * 332-791. UNVERIFIED-ON-DEVICE.
 *
 * Survey: system gesture exclusion
 * rects. They were unset anywhere in
 * the media source, so nothing refused
 * rects claiming system gestures for
 * the container in a way the wearer
 * never chose; the clip bounds pin
 * (737) and the receive content
 * listener pin (736) did not cover it.
 * lockDownSystemGestureExclusionRects
 * pins them to empty (the default,
 * API 29+ guard) on the standing
 * WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-SYSTEM-GESTURE-EXCLUSION-RECTS.md.
 */
internal fun mediaWebViewSystemGestureExclusionRectsChecks(seed: File) {
    // --- 792. M6, media WebView system
    // gesture exclusion rects lockdown,
    // step 738
    // (docs/M6-MEDIA-WEBVIEW-SYSTEM-GESTURE-EXCLUSION-RECTS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview gesture exclusion pinned") {
        count("systemGestureExclusionRects") == 1 &&
            count("webView.systemGestureExclusionRects =") == 1 &&
            count("Build.VERSION_CODES.Q\n") == 2
    }
    check("media webview gesture exclusion helper once") {
        count(
            "private fun lockDownSystemGestureExclusionRects(",
        ) == 1 &&
            count("lockDownSystemGestureExclusionRects") == 3
    }
    check("media webview gesture exclusion both webviews") {
        count("lockDownSystemGestureExclusionRects(webView)") == 1 &&
            count("lockDownSystemGestureExclusionRects(transport)") == 1
    }
    check("media webview gesture exclusion before script") {
        val lock = src.indexOf(
            "lockDownSystemGestureExclusionRects(webView)\n" +
                "        // M6 step 739:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview gesture exclusion transport pinned") {
        count(
            "lockDownSystemGestureExclusionRects(transport)\n" +
                "                // M6 step 739:",
        ) == 1
    }
    check("media webview gesture exclusion after clip bounds") {
        count(
            "lockDownClipBounds(webView)\n" +
                "        // M6 step 738:",
        ) == 1 &&
            count(
                "lockDownClipBounds(transport)\n" +
                    "                // M6 step 738:",
            ) == 1
    }
    check("media webview gesture exclusion prior pins stand") {
        count("lockDownClipBounds(webView)") == 1 &&
            count("lockDownOnReceiveContentListener(webView)") == 1 &&
            count("lockDownPictureListener(webView)") == 1 &&
            count("lockDownLongPress(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview gesture exclusion script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
