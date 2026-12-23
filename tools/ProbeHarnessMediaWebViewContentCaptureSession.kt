package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 776 (M6 step 722)
 * lives in its own file, like sections
 * 332-775. UNVERIFIED-ON-DEVICE.
 *
 * Survey: content capture session.
 * It was unset anywhere in the media
 * source, so nothing refused a
 * session that would hand the
 * container's content to a content
 * capture service the wearer never
 * chose; the content capture
 * importance pin (601) and the scroll
 * capture callback pin (721) did not
 * cover it.
 * lockDownContentCaptureSession pins
 * it to null (the platform default,
 * API 29+) on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-CONTENT-CAPTURE-SESSION.md.
 */
internal fun mediaWebViewContentCaptureSessionChecks(seed: File) {
    // --- 776. M6, media WebView
    // content-capture-session lockdown,
    // step 722
    // (docs/M6-MEDIA-WEBVIEW-CONTENT-CAPTURE-SESSION.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview content capture session pinned") {
        count(
            "webView.setContentCaptureSession(\n" +
                "                null,",
        ) == 1 &&
            count("setContentCaptureSession") == 1 &&
            count("Build.VERSION_CODES.Q\n") == 1
    }
    check("media webview content capture session helper once") {
        count("private fun lockDownContentCaptureSession(") == 1 &&
            count("lockDownContentCaptureSession") == 3
    }
    check("media webview content capture session both webviews") {
        count("lockDownContentCaptureSession(webView)") == 1 &&
            count("lockDownContentCaptureSession(transport)") == 1
    }
    check("media webview content capture session before script") {
        val lock = src.indexOf(
            "lockDownContentCaptureSession(webView)\n" +
                "        // M6 step 723:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview content capture session transport pinned") {
        count(
            "lockDownContentCaptureSession(transport)\n" +
                "                // M6 step 723:",
        ) == 1
    }
    check("media webview content capture session after scroll callback") {
        count(
            "lockDownScrollCaptureCallback(webView)\n" +
                "        // M6 step 722:",
        ) == 1 &&
            count(
                "lockDownScrollCaptureCallback(transport)\n" +
                    "                // M6 step 722:",
            ) == 1
    }
    check("media webview content capture session prior pins stand") {
        count("lockDownContentCapture(webView)") == 1 &&
            count("lockDownScrollCaptureCallback(webView)") == 1 &&
            count("lockDownScrollCaptureHint(webView)") == 1 &&
            count("lockDownAutofill(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview content capture session script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
