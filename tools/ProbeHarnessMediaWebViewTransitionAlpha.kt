package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 802 (M6 step 748)
 * lives in its own file, like sections
 * 332-801. UNVERIFIED-ON-DEVICE.
 *
 * Survey: transition alpha. It was unset
 * anywhere in the media source, so
 * nothing refused a translucent
 * container transition the wearer never
 * chose; the render-effect pin (747)
 * and the trackball pin (746) did not
 * cover it. lockDownTransitionAlpha
 * pins it opaque (the platform default)
 * on the standing WebView and the
 * new-window transport.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-TRANSITION-ALPHA.md.
 */
internal fun mediaWebViewTransitionAlphaChecks(seed: File) {
    // --- 802. M6, media WebView
    // transition-alpha lockdown,
    // step 748
    // (docs/M6-MEDIA-WEBVIEW-TRANSITION-ALPHA.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview transition alpha pinned") {
        count("setTransitionAlpha") == 1 &&
            count("webView.setTransitionAlpha(1f)") == 1
    }
    check("media webview transition alpha helper once") {
        count(
            "private fun lockDownTransitionAlpha(",
        ) == 1 &&
            count("lockDownTransitionAlpha") == 3
    }
    check("media webview transition alpha both webviews") {
        count("lockDownTransitionAlpha(webView)") == 1 &&
            count("lockDownTransitionAlpha(transport)") == 1
    }
    check("media webview transition alpha before script") {
        val lock = src.indexOf(
            "lockDownTransitionAlpha(webView)\n" +
                "        // M6 step 749:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview transition alpha transport pinned") {
        count(
            "lockDownTransitionAlpha(transport)\n" +
                "                // M6 step 749:",
        ) == 1
    }
    check("media webview transition alpha after render effect") {
        count(
            "lockDownRenderEffect(webView)\n" +
                "        // M6 step 748:",
        ) == 1 &&
            count(
                "lockDownRenderEffect(transport)\n" +
                    "                // M6 step 748:",
            ) == 1
    }
    check("media webview transition alpha prior pins stand") {
        count("lockDownRenderEffect(webView)") == 1 &&
            count("lockDownMapTrackballToArrowKeys(webView)") == 1 &&
            count("lockDownHasTransientState(webView)") == 1 &&
            count("lockDownActivated(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview transition alpha script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
