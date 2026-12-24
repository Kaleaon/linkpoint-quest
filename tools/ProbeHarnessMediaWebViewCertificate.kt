package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 808 (M6 step 754)
 * lives in its own file, like sections
 * 332-807. UNVERIFIED-ON-DEVICE.
 *
 * Survey: certificate. It was unset
 * anywhere in the media source, so
 * nothing refused a preset SSL
 * certificate wearer never chose; the
 * initial scale pin (753) did not
 * cover it.
 * lockDownCertificate pins it to none
 * (the platform default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-CERTIFICATE.md.
 */
internal fun mediaWebViewCertificateChecks(seed: File) {
    // --- 808. M6, media WebView
    // certificate lockdown, step 754
    // (docs/M6-MEDIA-WEBVIEW-CERTIFICATE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview certificate pinned") {
        count("setCertificate") == 1 &&
            count("webView.setCertificate(null)") == 1
    }
    check("media webview certificate helper once") {
        count("private fun lockDownCertificate(") == 1 &&
            count("lockDownCertificate") == 3
    }
    check("media webview certificate both webviews") {
        count("lockDownCertificate(webView)") == 1 &&
            count("lockDownCertificate(transport)") == 1
    }
    check("media webview certificate before script") {
        val lock = src.indexOf(
            "lockDownCertificate(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview certificate transport pinned") {
        count(
            "lockDownCertificate(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview certificate after initial scale") {
        count(
            "lockDownInitialScale(webView)\n" +
                "        // M6 step 754:",
        ) == 1 &&
            count(
                "lockDownInitialScale(transport)\n" +
                    "                // M6 step 754:",
            ) == 1
    }
    check("media webview certificate prior pins stand") {
        count("lockDownInitialScale(webView)") == 1 &&
            count("lockDownLayoutAnimationListener(webView)") == 1 &&
            count("lockDownPreferKeepClearRects(webView)") == 1 &&
            count("lockDownAnimationMatrix(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview certificate script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
