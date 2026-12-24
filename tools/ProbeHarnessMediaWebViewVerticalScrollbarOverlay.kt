package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 814 (M6 step 760)
 * lives in its own file, like sections
 * 332-813. UNVERIFIED-ON-DEVICE.
 *
 * Survey: vertical scrollbar overlay.
 * It was unset anywhere in the media
 * source, so nothing refused a preset
 * overlay scrollbar the wearer never
 * chose; the horizontal scrollbar overlay
 * pin (759) did not cover it.
 * lockDownVerticalScrollbarOverlay
 * pins it off (the platform default)
 * on the standing WebView and the
 * new-window transport. Shell-owned,
 * no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-VERTICAL-SCROLLBAR-OVERLAY.md.
 */
internal fun mediaWebViewVerticalScrollbarOverlayChecks(seed: File) {
    // --- 814. M6, media WebView
    // vertical scrollbar overlay lockdown,
    // step 760
    // (docs/M6-MEDIA-WEBVIEW-VERTICAL-SCROLLBAR-OVERLAY.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview vertical scrollbar overlay pinned") {
        count("setVerticalScrollbarOverlay(false)") == 1
    }
    check("media webview vertical scrollbar overlay helper once") {
        count("private fun lockDownVerticalScrollbarOverlay(") == 1 &&
            count("lockDownVerticalScrollbarOverlay(") == 3
    }
    check("media webview vertical scrollbar overlay both webviews") {
        count("lockDownVerticalScrollbarOverlay(webView)") == 1 &&
            count("lockDownVerticalScrollbarOverlay(transport)") == 1
    }
    check("media webview vertical scrollbar overlay before script") {
        val lock = src.indexOf(
            "lockDownVerticalScrollbarOverlay(webView)\n" +
                "        // M6 step 761:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview vertical scrollbar overlay transport pinned") {
        count(
            "lockDownVerticalScrollbarOverlay(transport)\n" +
                "                // M6 step 761:",
        ) == 1
    }
    check("media webview vertical scrollbar overlay after horizontal scrollbar overlay") {
        count(
            "lockDownHorizontalScrollbarOverlay(webView)\n" +
                "        // M6 step 760:",
        ) == 1 &&
            count(
                "lockDownHorizontalScrollbarOverlay(transport)\n" +
                    "                // M6 step 760:",
            ) == 1
    }
    check("media webview vertical scrollbar overlay prior pins stand") {
        count("lockDownHorizontalScrollbarOverlay(webView)") == 1 &&
            count("lockDownRendererPriorityPolicy(webView)") == 1 &&
            count("lockDownNetworkAvailable(webView)") == 1 &&
            count("lockDownLayerPaint(webView)") == 1 &&
            count("lockDownAnimation(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview vertical scrollbar overlay script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
