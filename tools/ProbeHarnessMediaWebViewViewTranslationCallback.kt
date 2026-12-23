package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 777 (M6 step 723)
 * lives in its own file, like sections
 * 332-776. UNVERIFIED-ON-DEVICE.
 *
 * Survey: view translation callback.
 * It was unset anywhere in the media
 * source, so nothing refused a
 * callback that would hand the
 * container's content to a
 * translation service the wearer
 * never chose; the content capture
 * session pin (722) and the scroll
 * capture callback pin (721) did not
 * cover it.
 * lockDownViewTranslationCallback
 * clears it (no callback, the default,
 * API 31+) on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-VIEW-TRANSLATION-CALLBACK.md.
 */
internal fun mediaWebViewViewTranslationCallbackChecks(seed: File) {
    // --- 777. M6, media WebView
    // view-translation-callback lockdown,
    // step 723
    // (docs/M6-MEDIA-WEBVIEW-VIEW-TRANSLATION-CALLBACK.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview view translation callback pinned") {
        count(
            "webView.clearViewTranslationCallback()",
        ) == 1 &&
            count("clearViewTranslationCallback") == 1 &&
            count("setViewTranslationCallback") == 0 &&
            count("Build.VERSION_CODES.S\n") == 4
    }
    check("media webview view translation callback helper once") {
        count("private fun lockDownViewTranslationCallback(") == 1 &&
            count("lockDownViewTranslationCallback") == 3
    }
    check("media webview view translation callback both webviews") {
        count("lockDownViewTranslationCallback(webView)") == 1 &&
            count("lockDownViewTranslationCallback(transport)") == 1
    }
    check("media webview view translation callback before script") {
        val lock = src.indexOf(
            "lockDownViewTranslationCallback(webView)\n" +
                "        // M6 step 724:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview view translation callback transport pinned") {
        count(
            "lockDownViewTranslationCallback(transport)\n" +
                "                // M6 step 724:",
        ) == 1
    }
    check("media webview view translation callback after content session") {
        count(
            "lockDownContentCaptureSession(webView)\n" +
                "        // M6 step 723:",
        ) == 1 &&
            count(
                "lockDownContentCaptureSession(transport)\n" +
                    "                // M6 step 723:",
            ) == 1
    }
    check("media webview view translation callback prior pins stand") {
        count("lockDownContentCaptureSession(webView)") == 1 &&
            count("lockDownScrollCaptureCallback(webView)") == 1 &&
            count("lockDownContentCapture(webView)") == 1 &&
            count("lockDownAutofill(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview view translation callback script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
