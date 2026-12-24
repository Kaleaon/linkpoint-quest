package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 811 (M6 step 757)
 * lives in its own file, like sections
 * 332-810. UNVERIFIED-ON-DEVICE.
 *
 * Survey: network availability. It was
 * unset anywhere in the media source, so
 * nothing refused a preset offline hint
 * wearer never chose; the layer paint
 * pin (756) did not cover it.
 * lockDownNetworkAvailable pins it to
 * available (the platform default) on
 * the standing WebView and the
 * new-window transport. Shell-owned,
 * no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-NETWORK-AVAILABLE.md.
 */
internal fun mediaWebViewNetworkAvailableChecks(seed: File) {
    // --- 811. M6, media WebView
    // network availability lockdown,
    // step 757
    // (docs/M6-MEDIA-WEBVIEW-NETWORK-AVAILABLE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview network available pinned") {
        count("setNetworkAvailable(") == 1 &&
            count("webView.setNetworkAvailable(true)") == 1
    }
    check("media webview network available helper once") {
        count("private fun lockDownNetworkAvailable(") == 1 &&
            count("lockDownNetworkAvailable(") == 3
    }
    check("media webview network available both webviews") {
        count("lockDownNetworkAvailable(webView)") == 1 &&
            count("lockDownNetworkAvailable(transport)") == 1
    }
    check("media webview network available before script") {
        val lock = src.indexOf(
            "lockDownNetworkAvailable(webView)\n" +
                "        // M6 step 758:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview network available transport pinned") {
        count(
            "lockDownNetworkAvailable(transport)\n" +
                "                // M6 step 758:",
        ) == 1
    }
    check("media webview network available after layer paint") {
        count(
            "lockDownLayerPaint(webView)\n" +
                "        // M6 step 757:",
        ) == 1 &&
            count(
                "lockDownLayerPaint(transport)\n" +
                    "                // M6 step 757:",
            ) == 1
    }
    check("media webview network available prior pins stand") {
        count("lockDownLayerPaint(webView)") == 1 &&
            count("lockDownAnimation(webView)") == 1 &&
            count("lockDownCertificate(webView)") == 1 &&
            count("lockDownInitialScale(webView)") == 1 &&
            count("lockDownLayoutAnimationListener(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview network available script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
