package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 785 (M6 step 731)
 * lives in its own file, like sections
 * 332-784. UNVERIFIED-ON-DEVICE.
 *
 * Survey: touch delegate. It was unset
 * anywhere in the media source, so
 * nothing refused a delegate that would
 * expand the container's touch area
 * beyond its bounds the wearer never
 * chose; the create context menu
 * listener pin (730) and the touch
 * listener pin (726) did not cover it.
 * lockDownTouchDelegate pins it to null
 * (the default) on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-TOUCH-DELEGATE.md.
 */
internal fun mediaWebViewTouchDelegateChecks(seed: File) {
    // --- 785. M6, media WebView
    // touch-delegate lockdown, step 731
    // (docs/M6-MEDIA-WEBVIEW-TOUCH-DELEGATE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview touch delegate pinned") {
        count("webView.touchDelegate = null") == 1 &&
            count("touchDelegate") == 1
    }
    check("media webview touch delegate helper once") {
        count("private fun lockDownTouchDelegate(") == 1 &&
            count("lockDownTouchDelegate") == 3
    }
    check("media webview touch delegate both webviews") {
        count("lockDownTouchDelegate(webView)") == 1 &&
            count("lockDownTouchDelegate(transport)") == 1
    }
    check("media webview touch delegate before script") {
        val lock = src.indexOf(
            "lockDownTouchDelegate(webView)\n" +
                "        // M6 step 732:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview touch delegate transport pinned") {
        count(
            "lockDownTouchDelegate(transport)\n" +
                "                // M6 step 732:",
        ) == 1
    }
    check("media webview touch delegate after context menu") {
        count(
            "lockDownOnCreateContextMenuListener(webView)\n" +
                "        // M6 step 731:",
        ) == 1 &&
            count(
                "lockDownOnCreateContextMenuListener(transport)\n" +
                    "                // M6 step 731:",
            ) == 1
    }
    check("media webview touch delegate prior pins stand") {
        count("lockDownOnCreateContextMenuListener(webView)") == 1 &&
            count("lockDownOnTouchListener(webView)") == 1 &&
            count("lockDownLongPress(webView)") == 1 &&
            count("lockDownContextClick(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview touch delegate script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
