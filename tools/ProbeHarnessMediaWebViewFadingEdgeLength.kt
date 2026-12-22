package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 726 (M6 step 672)
 * lives in its own file, like sections
 * 332-725. UNVERIFIED-ON-DEVICE.
 *
 * Survey: fading edge length. It was
 * unset anywhere in the media source,
 * so a theme or platform style setting
 * android:fadingEdgeLength could size
 * a fade over the media page edges
 * the wearer never chose, even though
 * FadingEdges (610) disabled the fades
 * themselves. lockDownFadingEdgeLength
 * pins zero on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-FADING-EDGE-LENGTH.md.
 */
internal fun mediaWebViewFadingEdgeLengthChecks(seed: File) {
    // --- 726. M6, media WebView fading
    // edge length lockdown, step 672
    // (docs/M6-MEDIA-WEBVIEW-FADING-EDGE-LENGTH.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview fading edge length pinned") {
        count("webView.setFadingEdgeLength(0)") == 1
    }
    check("media webview fading edge length helper once") {
        count("private fun lockDownFadingEdgeLength(") == 1 &&
            count("lockDownFadingEdgeLength") == 3
    }
    check("media webview fading edge length both webviews") {
        count("lockDownFadingEdgeLength(webView)") == 1 &&
            count("lockDownFadingEdgeLength(transport)") == 1
    }
    check("media webview fading edge length before script") {
        val lock = src.indexOf(
            "lockDownFadingEdgeLength(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview fading edge length transport pinned") {
        count(
            "lockDownFadingEdgeLength(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview fading edge length after scrollbar position") {
        count(
            "lockDownVerticalScrollbarPosition(webView)\n" +
                "        // M6 step 672:",
        ) == 1 &&
            count(
                "lockDownVerticalScrollbarPosition(transport)\n" +
                    "                // M6 step 672:",
            ) == 1
    }
    check("media webview fading edge length prior pins stand") {
        count("lockDownVerticalScrollbarPosition(webView)") == 1 &&
            count("lockDownVerticalScrollbarPosition(transport)") == 1 &&
            count("lockDownFadingEdges(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview fading edge length script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
