package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 775 (M6 step 721)
 * lives in its own file, like sections
 * 332-774. UNVERIFIED-ON-DEVICE.
 *
 * Survey: scroll capture callback.
 * It was unset anywhere in the media
 * source, so nothing refused a
 * callback that would hand the
 * container's scrolled content to
 * scroll capture the wearer never
 * chose; the scroll capture hint pin
 * (713) and the handwriting delegator
 * callback pin (720) did not cover it.
 * lockDownScrollCaptureCallback pins
 * it to null (the platform default,
 * API 31+) on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-SCROLL-CAPTURE-CALLBACK.md.
 */
internal fun mediaWebViewScrollCaptureCallbackChecks(seed: File) {
    // --- 775. M6, media WebView
    // scroll-capture-callback lockdown,
    // step 721
    // (docs/M6-MEDIA-WEBVIEW-SCROLL-CAPTURE-CALLBACK.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview scroll capture callback pinned") {
        count(
            "webView.setScrollCaptureCallback(\n" +
                "                null,",
        ) == 1 &&
            count("setScrollCaptureCallback") == 1 &&
            count("Build.VERSION_CODES.S\n") == 5
    }
    check("media webview scroll capture callback helper once") {
        count("private fun lockDownScrollCaptureCallback(") == 1 &&
            count("lockDownScrollCaptureCallback") == 3
    }
    check("media webview scroll capture callback both webviews") {
        count("lockDownScrollCaptureCallback(webView)") == 1 &&
            count("lockDownScrollCaptureCallback(transport)") == 1
    }
    check("media webview scroll capture callback before script") {
        val lock = src.indexOf(
            "lockDownScrollCaptureCallback(webView)\n" +
                "        // M6 step 722:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview scroll capture callback transport pinned") {
        count(
            "lockDownScrollCaptureCallback(transport)\n" +
                "                // M6 step 722:",
        ) == 1
    }
    check("media webview scroll capture callback after delegator callback") {
        count(
            "lockDownHandwritingDelegatorCallback(webView)\n" +
                "        // M6 step 721:",
        ) == 1 &&
            count(
                "lockDownHandwritingDelegatorCallback(transport)\n" +
                    "                // M6 step 721:",
            ) == 1
    }
    check("media webview scroll capture callback prior pins stand") {
        count("lockDownScrollCaptureHint(webView)") == 1 &&
            count("lockDownHandwritingDelegatorCallback(webView)") == 1 &&
            count("lockDownAllowedHandwritingDelegatorPackage(webView)") == 1 &&
            count("lockDownAutofill(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview scroll capture callback script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
