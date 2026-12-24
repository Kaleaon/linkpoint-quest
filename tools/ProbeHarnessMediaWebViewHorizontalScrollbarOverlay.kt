package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 813 (M6 step 759)
 * lives in its own file, like sections
 * 332-812. UNVERIFIED-ON-DEVICE.
 *
 * Survey: horizontal scrollbar overlay.
 * It was unset anywhere in the media
 * source, so nothing refused a preset
 * overlay scrollbar the wearer never
 * chose; the renderer priority policy
 * pin (758) did not cover it.
 * lockDownHorizontalScrollbarOverlay
 * pins it off (the platform default)
 * on the standing WebView and the
 * new-window transport. Shell-owned,
 * no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-HORIZONTAL-SCROLLBAR-OVERLAY.md.
 */
internal fun mediaWebViewHorizontalScrollbarOverlayChecks(seed: File) {
    // --- 813. M6, media WebView
    // horizontal scrollbar overlay lockdown,
    // step 759
    // (docs/M6-MEDIA-WEBVIEW-HORIZONTAL-SCROLLBAR-OVERLAY.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview horizontal scrollbar overlay pinned") {
        count("setHorizontalScrollbarOverlay(false)") == 1
    }
    check("media webview horizontal scrollbar overlay helper once") {
        count("private fun lockDownHorizontalScrollbarOverlay(") == 1 &&
            count("lockDownHorizontalScrollbarOverlay(") == 3
    }
    check("media webview horizontal scrollbar overlay both webviews") {
        count("lockDownHorizontalScrollbarOverlay(webView)") == 1 &&
            count("lockDownHorizontalScrollbarOverlay(transport)") == 1
    }
    check("media webview horizontal scrollbar overlay before script") {
        val lock = src.indexOf(
            "lockDownHorizontalScrollbarOverlay(webView)\n" +
                "        // M6 step 760:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview horizontal scrollbar overlay transport pinned") {
        count(
            "lockDownHorizontalScrollbarOverlay(transport)\n" +
                "                // M6 step 760:",
        ) == 1
    }
    check("media webview horizontal scrollbar overlay after renderer priority") {
        count(
            "lockDownRendererPriorityPolicy(webView)\n" +
                "        // M6 step 759:",
        ) == 1 &&
            count(
                "lockDownRendererPriorityPolicy(transport)\n" +
                    "                // M6 step 759:",
            ) == 1
    }
    check("media webview horizontal scrollbar overlay prior pins stand") {
        count("lockDownRendererPriorityPolicy(webView)") == 1 &&
            count("lockDownNetworkAvailable(webView)") == 1 &&
            count("lockDownLayerPaint(webView)") == 1 &&
            count("lockDownAnimation(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview horizontal scrollbar overlay script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
