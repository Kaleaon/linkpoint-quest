package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 815 (M6 step 761)
 * lives in its own file, like sections
 * 332-814. UNVERIFIED-ON-DEVICE.
 *
 * Survey: transition visibility.
 * It was unset anywhere in the media
 * source, so nothing refused a preset
 * transition-hidden container the wearer
 * never chose; the vertical scrollbar
 * overlay pin (760) and the visibility
 * pin did not cover it.
 * lockDownTransitionVisibility pins it
 * visible (the platform default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-TRANSITION-VISIBILITY.md.
 */
internal fun mediaWebViewTransitionVisibilityChecks(seed: File) {
    // --- 815. M6, media WebView
    // transition visibility lockdown,
    // step 761
    // (docs/M6-MEDIA-WEBVIEW-TRANSITION-VISIBILITY.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview transition visibility pinned") {
        count("setTransitionVisibility(View.VISIBLE)") == 1
    }
    check("media webview transition visibility helper once") {
        count("private fun lockDownTransitionVisibility(") == 1 &&
            count("lockDownTransitionVisibility(") == 3
    }
    check("media webview transition visibility both webviews") {
        count("lockDownTransitionVisibility(webView)") == 1 &&
            count("lockDownTransitionVisibility(transport)") == 1
    }
    check("media webview transition visibility before script") {
        val lock = src.indexOf(
            "lockDownTransitionVisibility(webView)\n" +
                "        // M6 step 762:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview transition visibility transport pinned") {
        count(
            "lockDownTransitionVisibility(transport)\n" +
                "                // M6 step 762:",
        ) == 1
    }
    check("media webview transition visibility after vertical scrollbar overlay") {
        count(
            "lockDownVerticalScrollbarOverlay(webView)\n" +
                "        // M6 step 761:",
        ) == 1 &&
            count(
                "lockDownVerticalScrollbarOverlay(transport)\n" +
                    "                // M6 step 761:",
            ) == 1
    }
    check("media webview transition visibility prior pins stand") {
        count("lockDownVerticalScrollbarOverlay(webView)") == 1 &&
            count("lockDownHorizontalScrollbarOverlay(webView)") == 1 &&
            count("lockDownRendererPriorityPolicy(webView)") == 1 &&
            count("lockDownNetworkAvailable(webView)") == 1 &&
            count("lockDownLayerPaint(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview transition visibility script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
