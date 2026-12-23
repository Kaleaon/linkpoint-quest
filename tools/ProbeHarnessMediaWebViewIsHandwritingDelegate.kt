package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 772 (M6 step 718)
 * lives in its own file, like sections
 * 332-771. UNVERIFIED-ON-DEVICE.
 *
 * Survey: handwriting-delegate mark.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:isHandwritingDelegate
 * could mark the container as a stylus
 * handwriting delegate in a way the
 * wearer never chose; the
 * allowed-delegate-package pin (717)
 * and the auto-handwriting pin (615)
 * did not cover it.
 * lockDownIsHandwritingDelegate pins
 * it off (the platform default,
 * API 34+) on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-IS-HANDWRITING-DELEGATE.md.
 */
internal fun mediaWebViewIsHandwritingDelegateChecks(seed: File) {
    // --- 772. M6, media WebView
    // is-handwriting-delegate lockdown,
    // step 718
    // (docs/M6-MEDIA-WEBVIEW-IS-HANDWRITING-DELEGATE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview is handwriting delegate pinned") {
        count(
            "webView.setIsHandwritingDelegate(\n" +
                "                false,",
        ) == 1 &&
            count("setIsHandwritingDelegate") == 1 &&
            count("UPSIDE_DOWN_CAKE") == 6
    }
    check("media webview is handwriting delegate helper once") {
        count("private fun lockDownIsHandwritingDelegate(") == 1 &&
            count("lockDownIsHandwritingDelegate") == 3
    }
    check("media webview is handwriting delegate both webviews") {
        count("lockDownIsHandwritingDelegate(webView)") == 1 &&
            count("lockDownIsHandwritingDelegate(transport)") == 1
    }
    check("media webview is handwriting delegate before script") {
        val lock = src.indexOf(
            "lockDownIsHandwritingDelegate(webView)\n" +
                "        // M6 step 719:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview is handwriting delegate transport pinned") {
        count(
            "lockDownIsHandwritingDelegate(transport)\n" +
                "                // M6 step 719:",
        ) == 1
    }
    check("media webview is handwriting delegate after allowed package") {
        count(
            "lockDownAllowedHandwritingDelegatePackage(webView)\n" +
                "        // M6 step 718:",
        ) == 1 &&
            count(
                "lockDownAllowedHandwritingDelegatePackage(transport)\n" +
                    "                // M6 step 718:",
            ) == 1
    }
    check("media webview is handwriting delegate prior pins stand") {
        count("lockDownAutofill(webView)") == 1 &&
            count("lockDownHandwriting(webView)") == 1 &&
            count("lockDownHandwritingBounds(webView)") == 1 &&
            count("lockDownAllowedHandwritingDelegatePackage(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview is handwriting delegate script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
