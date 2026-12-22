package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 729 (M6 step 675)
 * lives in its own file, like sections
 * 332-728. UNVERIFIED-ON-DEVICE.
 *
 * Survey: scroll bar fade duration. It
 * was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:scrollbarFadeDuration
 * could stretch a bar's fade over the
 * media page edge the wearer never
 * chose, even though ScrollbarFading
 * (674) pinned fading off.
 * lockDownScrollBarFadeDuration pins
 * the duration to zero on the standing
 * WebView and the new-window transport.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-SCROLL-BAR-FADE-DURATION.md.
 */
internal fun mediaWebViewScrollBarFadeDurationChecks(seed: File) {
    // --- 729. M6, media WebView scroll bar
    // fade duration lockdown, step 675
    // (docs/M6-MEDIA-WEBVIEW-SCROLL-BAR-FADE-DURATION.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview scroll bar fade duration pinned") {
        count("webView.setScrollBarFadeDuration(0)") == 1
    }
    check("media webview scroll bar fade duration helper once") {
        count("private fun lockDownScrollBarFadeDuration(") == 1 &&
            count("lockDownScrollBarFadeDuration") == 3
    }
    check("media webview scroll bar fade duration both webviews") {
        count("lockDownScrollBarFadeDuration(webView)") == 1 &&
            count("lockDownScrollBarFadeDuration(transport)") == 1
    }
    check("media webview scroll bar fade duration before script") {
        val lock = src.indexOf(
            "lockDownScrollBarFadeDuration(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview scroll bar fade duration transport pinned") {
        count(
            "lockDownScrollBarFadeDuration(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview scroll bar fade duration after scrollbar fading") {
        count(
            "lockDownScrollbarFading(webView)\n" +
                "        // M6 step 675:",
        ) == 1 &&
            count(
                "lockDownScrollbarFading(transport)\n" +
                    "                // M6 step 675:",
            ) == 1
    }
    check("media webview scroll bar fade duration prior pins stand") {
        count("lockDownScrollbarFading(webView)") == 1 &&
            count("lockDownScrollbarFading(transport)") == 1 &&
            count("lockDownScrollChrome(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview scroll bar fade duration script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
