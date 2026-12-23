package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 778 (M6 step 724)
 * lives in its own file, like sections
 * 332-777. UNVERIFIED-ON-DEVICE.
 *
 * Survey: window insets animation
 * callback. It was unset anywhere in
 * the media source, so nothing refused
 * a callback that would animate the
 * container with window insets the
 * wearer never chose; the view
 * translation callback pin (723) and
 * the window insets pin did not cover
 * it.
 * lockDownWindowInsetsAnimationCallback
 * pins it to null (the default,
 * API 30+) on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-WINDOW-INSETS-ANIMATION-CALLBACK.md.
 */
internal fun mediaWebViewWindowInsetsAnimationCallbackChecks(seed: File) {
    // --- 778. M6, media WebView
    // window-insets-animation-callback
    // lockdown, step 724
    // (docs/M6-MEDIA-WEBVIEW-WINDOW-INSETS-ANIMATION-CALLBACK.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview window insets animation callback pinned") {
        count(
            "webView.setWindowInsetsAnimationCallback(\n" +
                "                null,",
        ) == 1 &&
            count("setWindowInsetsAnimationCallback") == 1 &&
            count("Build.VERSION_CODES.R\n") == 2
    }
    check("media webview window insets animation callback helper once") {
        count("private fun lockDownWindowInsetsAnimationCallback(") == 1 &&
            count("lockDownWindowInsetsAnimationCallback") == 3
    }
    check("media webview window insets animation callback both webviews") {
        count("lockDownWindowInsetsAnimationCallback(webView)") == 1 &&
            count("lockDownWindowInsetsAnimationCallback(transport)") == 1
    }
    check("media webview window insets animation callback before script") {
        val lock = src.indexOf(
            "lockDownWindowInsetsAnimationCallback(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview window insets animation callback transport pinned") {
        count(
            "lockDownWindowInsetsAnimationCallback(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview window insets animation callback after translation") {
        count(
            "lockDownViewTranslationCallback(webView)\n" +
                "        // M6 step 724:",
        ) == 1 &&
            count(
                "lockDownViewTranslationCallback(transport)\n" +
                    "                // M6 step 724:",
            ) == 1
    }
    check("media webview window insets animation callback prior pins stand") {
        count("lockDownViewTranslationCallback(webView)") == 1 &&
            count("lockDownContentCaptureSession(webView)") == 1 &&
            count("lockDownWindowInsets(webView)") == 1 &&
            count("lockDownAutofill(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview window insets animation callback script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
