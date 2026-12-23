package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 779 (M6 step 725)
 * lives in its own file, like sections
 * 332-778. UNVERIFIED-ON-DEVICE.
 *
 * Survey: scroll change listener. It
 * was unset anywhere in the media
 * source, so nothing refused a
 * listener that would report the
 * container's scrolling to code the
 * wearer never chose; the window
 * insets animation callback pin (724)
 * and the scroll capture callback pin
 * (721) did not cover it.
 * lockDownOnScrollChangeListener pins
 * it to null (the default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-ON-SCROLL-CHANGE-LISTENER.md.
 */
internal fun mediaWebViewOnScrollChangeListenerChecks(seed: File) {
    // --- 779. M6, media WebView
    // on-scroll-change-listener
    // lockdown, step 725
    // (docs/M6-MEDIA-WEBVIEW-ON-SCROLL-CHANGE-LISTENER.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview scroll change listener pinned") {
        count("webView.setOnScrollChangeListener(null)") == 1 &&
            count("setOnScrollChangeListener") == 1
    }
    check("media webview scroll change listener helper once") {
        count("private fun lockDownOnScrollChangeListener(") == 1 &&
            count("lockDownOnScrollChangeListener") == 3
    }
    check("media webview scroll change listener both webviews") {
        count("lockDownOnScrollChangeListener(webView)") == 1 &&
            count("lockDownOnScrollChangeListener(transport)") == 1
    }
    check("media webview scroll change listener before script") {
        val lock = src.indexOf(
            "lockDownOnScrollChangeListener(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview scroll change listener transport pinned") {
        count(
            "lockDownOnScrollChangeListener(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview scroll change listener after insets anim") {
        count(
            "lockDownWindowInsetsAnimationCallback(webView)\n" +
                "        // M6 step 725:",
        ) == 1 &&
            count(
                "lockDownWindowInsetsAnimationCallback(transport)\n" +
                    "                // M6 step 725:",
            ) == 1
    }
    check("media webview scroll change listener prior pins stand") {
        count("lockDownWindowInsetsAnimationCallback(webView)") == 1 &&
            count("lockDownScrollCaptureCallback(webView)") == 1 &&
            count("lockDownWindowInsets(webView)") == 1 &&
            count("lockDownAutofill(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview scroll change listener script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
