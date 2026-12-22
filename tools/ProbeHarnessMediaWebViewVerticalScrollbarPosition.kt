package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 725 (M6 step 671)
 * lives in its own file, like sections
 * 332-724. UNVERIFIED-ON-DEVICE.
 *
 * Survey: vertical scrollbar position.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:verticalScrollbarPosition
 * could move the bar to an edge the
 * wearer never chose.
 * lockDownVerticalScrollbarPosition pins
 * SCROLLBAR_POSITION_DEFAULT on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-VERTICAL-SCROLLBAR-POSITION.md.
 */
internal fun mediaWebViewVerticalScrollbarPositionChecks(seed: File) {
    // --- 725. M6, media WebView vertical
    // scrollbar position lockdown, step 671
    // (docs/M6-MEDIA-WEBVIEW-VERTICAL-SCROLLBAR-POSITION.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview vertical scrollbar position pinned") {
        count("View.SCROLLBAR_POSITION_DEFAULT") == 1 &&
            count("webView.verticalScrollbarPosition =") == 1
    }
    check("media webview vertical scrollbar position helper once") {
        count("private fun lockDownVerticalScrollbarPosition(") == 1 &&
            count("lockDownVerticalScrollbarPosition") == 3
    }
    check("media webview vertical scrollbar position both webviews") {
        count("lockDownVerticalScrollbarPosition(webView)") == 1 &&
            count("lockDownVerticalScrollbarPosition(transport)") == 1
    }
    check("media webview vertical scrollbar position before script") {
        val lock = src.indexOf(
            "lockDownVerticalScrollbarPosition(webView)\n" +
                "        // M6 step 672:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview vertical scrollbar position transport pinned") {
        count(
            "lockDownVerticalScrollbarPosition(transport)\n" +
                "                // M6 step 672:",
        ) == 1
    }
    check("media webview vertical scrollbar position after indicators") {
        count(
            "lockDownScrollIndicators(webView)\n" +
                "        // M6 step 671:",
        ) == 1 &&
            count(
                "lockDownScrollIndicators(transport)\n" +
                    "                // M6 step 671:",
            ) == 1
    }
    check("media webview vertical scrollbar position prior pins stand") {
        count("lockDownScrollIndicators(webView)") == 1 &&
            count("lockDownScrollIndicators(transport)") == 1 &&
            count("lockDownScrollBarStyle(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview vertical scrollbar position script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
