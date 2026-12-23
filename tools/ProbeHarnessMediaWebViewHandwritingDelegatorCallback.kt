package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 774 (M6 step 720)
 * lives in its own file, like sections
 * 332-773. UNVERIFIED-ON-DEVICE.
 *
 * Survey: handwriting delegator
 * callback. It was unset anywhere in
 * the media source, so nothing
 * refused a callback that would
 * notify a stylus handwriting
 * delegator the wearer never chose;
 * the allowed handwriting delegator
 * package pin (719) and the auto-
 * handwriting pin (615) did not cover
 * it. (First candidate
 * fitsSystemWindows was already
 * pinned inside the window-insets
 * lockdown — caught by survey,
 * replaced.)
 * lockDownHandwritingDelegatorCallback
 * pins it to null (the platform
 * default, API 34+) on the standing
 * WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-HANDWRITING-DELEGATOR-CALLBACK.md.
 */
internal fun mediaWebViewHandwritingDelegatorCallbackChecks(seed: File) {
    // --- 774. M6, media WebView
    // handwriting-delegator-callback
    // lockdown, step 720
    // (docs/M6-MEDIA-WEBVIEW-HANDWRITING-DELEGATOR-CALLBACK.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview handwriting delegator callback pinned") {
        count(
            "webView.setHandwritingDelegatorCallback(\n" +
                "                null,",
        ) == 1 &&
            count("setHandwritingDelegatorCallback") == 1 &&
            count("UPSIDE_DOWN_CAKE") == 7
    }
    check("media webview handwriting delegator callback helper once") {
        count("private fun lockDownHandwritingDelegatorCallback(") == 1 &&
            count("lockDownHandwritingDelegatorCallback") == 3
    }
    check("media webview handwriting delegator callback both webviews") {
        count("lockDownHandwritingDelegatorCallback(webView)") == 1 &&
            count("lockDownHandwritingDelegatorCallback(transport)") == 1
    }
    check("media webview handwriting delegator callback before script") {
        val lock = src.indexOf(
            "lockDownHandwritingDelegatorCallback(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview handwriting delegator callback transport pinned") {
        count(
            "lockDownHandwritingDelegatorCallback(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview handwriting delegator callback after delegator package") {
        count(
            "lockDownAllowedHandwritingDelegatorPackage(webView)\n" +
                "        // M6 step 720:",
        ) == 1 &&
            count(
                "lockDownAllowedHandwritingDelegatorPackage(transport)\n" +
                    "                // M6 step 720:",
            ) == 1
    }
    check("media webview handwriting delegator callback prior pins stand") {
        count("lockDownAutofill(webView)") == 1 &&
            count("lockDownHandwriting(webView)") == 1 &&
            count("lockDownHandwritingBounds(webView)") == 1 &&
            count("lockDownAllowedHandwritingDelegatePackage(webView)") == 1 &&
            count("lockDownIsHandwritingDelegate(webView)") == 1 &&
            count("lockDownAllowedHandwritingDelegatorPackage(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview handwriting delegator callback script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
