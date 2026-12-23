package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 780 (M6 step 726)
 * lives in its own file, like sections
 * 332-779. UNVERIFIED-ON-DEVICE.
 *
 * Survey: touch listener. It was
 * unset anywhere in the media
 * source, so nothing refused a
 * listener that would intercept the
 * container's touches for code the
 * wearer never chose; the scroll
 * change listener pin (725) and the
 * obscured-touches pin did not cover
 * it. lockDownOnTouchListener pins
 * it to null (the default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-ON-TOUCH-LISTENER.md.
 */
internal fun mediaWebViewOnTouchListenerChecks(seed: File) {
    // --- 780. M6, media WebView
    // on-touch-listener lockdown,
    // step 726
    // (docs/M6-MEDIA-WEBVIEW-ON-TOUCH-LISTENER.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview touch listener pinned") {
        count("webView.setOnTouchListener(null)") == 1 &&
            count("setOnTouchListener") == 1
    }
    check("media webview touch listener helper once") {
        count("private fun lockDownOnTouchListener(") == 1 &&
            count("lockDownOnTouchListener") == 3
    }
    check("media webview touch listener both webviews") {
        count("lockDownOnTouchListener(webView)") == 1 &&
            count("lockDownOnTouchListener(transport)") == 1
    }
    check("media webview touch listener before script") {
        val lock = src.indexOf(
            "lockDownOnTouchListener(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview touch listener transport pinned") {
        count(
            "lockDownOnTouchListener(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview touch listener after scroll change") {
        count(
            "lockDownOnScrollChangeListener(webView)\n" +
                "        // M6 step 726:",
        ) == 1 &&
            count(
                "lockDownOnScrollChangeListener(transport)\n" +
                    "                // M6 step 726:",
            ) == 1
    }
    check("media webview touch listener prior pins stand") {
        count("lockDownOnScrollChangeListener(webView)") == 1 &&
            count("lockDownWindowInsetsAnimationCallback(webView)") == 1 &&
            count("lockDownObscuredTouches(webView)") == 1 &&
            count("lockDownAutofill(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview touch listener script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
