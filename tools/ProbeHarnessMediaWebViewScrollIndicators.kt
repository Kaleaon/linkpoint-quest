package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 724 (M6 step 670)
 * lives in its own file, like sections
 * 332-723. UNVERIFIED-ON-DEVICE.
 *
 * Survey: scroll indicators.
 * They were unset anywhere in the media
 * source, so a theme or platform style
 * setting android:scrollIndicators
 * could draw edge indicators over the
 * media page the wearer never chose.
 * lockDownScrollIndicators pins the
 * indicators to 0 on the standing
 * WebView and the new-window
 * transport; no indicators show.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-SCROLL-INDICATORS.md.
 */
internal fun mediaWebViewScrollIndicatorsChecks(seed: File) {
    // --- 724. M6, media WebView scroll
    // indicators lockdown, step 670
    // (docs/M6-MEDIA-WEBVIEW-SCROLL-INDICATORS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview scroll indicators pinned") {
        count("webView.scrollIndicators = 0") == 1
    }
    check("media webview scroll indicators helper once") {
        count("private fun lockDownScrollIndicators(") == 1 &&
            count("lockDownScrollIndicators") == 3
    }
    check("media webview scroll indicators both webviews") {
        count("lockDownScrollIndicators(webView)") == 1 &&
            count("lockDownScrollIndicators(transport)") == 1
    }
    check("media webview scroll indicators before script") {
        val lock = src.indexOf(
            "lockDownScrollIndicators(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview scroll indicators transport pinned") {
        count(
            "lockDownScrollIndicators(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview scroll indicators after scroll bar style") {
        count(
            "lockDownScrollBarStyle(webView)\n" +
                "        // M6 step 670:",
        ) == 1 &&
            count(
                "lockDownScrollBarStyle(transport)\n" +
                    "                // M6 step 670:",
            ) == 1
    }
    check("media webview scroll indicators prior pins stand") {
        count("lockDownScrollBarStyle(webView)") == 1 &&
            count("lockDownScrollBarStyle(transport)") == 1 &&
            count("lockDownLayerType(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview scroll indicators script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
