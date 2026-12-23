package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 655 (M6 step 601)
 * lives in its own file, like sections
 * 332-654. UNVERIFIED-ON-DEVICE.
 *
 * Survey: Android content capture, the
 * remainder step 600 left. That step
 * kept the Autofill framework out, but
 * the platform content-capture service
 * is another reader of the text and
 * structure the wearer sees and types
 * into an object-owner page.
 * lockDownContentCapture now pins the
 * whole subtree out of content capture
 * (API 30+ guard; minSdk is 29) on the
 * standing WebView and the new-window
 * transport; typing and submitting
 * unchanged. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-CONTENT-CAPTURE.md.
 */
internal fun mediaWebViewContentCaptureChecks(seed: File) {
    // --- 655. M6, media WebView content
    // capture lockdown, step 601
    // (docs/M6-MEDIA-WEBVIEW-CONTENT-CAPTURE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview content capture excluded") {
        count(
            "View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS",
        ) == 1 &&
            count("importantForContentCapture =") == 1
    }
    check("media webview content capture never auto") {
        count("IMPORTANT_FOR_CONTENT_CAPTURE_AUTO") == 0 &&
            count("IMPORTANT_FOR_CONTENT_CAPTURE_YES") == 0
    }
    check("media webview content capture helper once") {
        count("private fun lockDownContentCapture(") == 1
    }
    check("media webview content capture both webviews") {
        count("lockDownContentCapture(webView)") == 1 &&
            count("lockDownContentCapture(transport)") == 1
    }
    check("media webview content capture before script") {
        val lock = src.indexOf(
            "lockDownContentCapture(webView)",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview content capture api guarded") {
        count("Build.VERSION_CODES.R") == 2 &&
            count("import android.os.Build") == 1
    }
    check("media webview content capture autofill stands") {
        count("lockDownAutofill(webView)") == 1 &&
            count("lockDownAutofill(transport)") == 1
    }
    check("media webview content capture script unchanged") {
        count("settings.javaScriptEnabled = true") == 1 &&
            count("settings.domStorageEnabled = true") == 1 &&
            count("WebView(context)") == 2
    }
}
