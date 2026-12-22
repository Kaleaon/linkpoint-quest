package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 733 (M6 step 679)
 * lives in its own file, like sections
 * 332-732. UNVERIFIED-ON-DEVICE.
 *
 * Survey: vertical scrollbar track
 * drawable. It was unset anywhere in
 * the media source, so a theme or
 * platform style setting
 * android:scrollbarTrackVertical could
 * draw a track over the media page
 * edge the wearer never chose, even
 * though the thumb drawables (677/678)
 * pinned both thumbs to null.
 * lockDownVerticalScrollbarTrackDrawable
 * pins the track drawable to null on
 * the standing WebView and the
 * new-window transport. Shell-owned,
 * no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-VERTICAL-SCROLLBAR-TRACK-DRAWABLE.md.
 */
internal fun mediaWebViewVerticalScrollbarTrackDrawableChecks(seed: File) {
    // --- 733. M6, media WebView vertical
    // scrollbar track drawable lockdown,
    // step 679
    // (docs/M6-MEDIA-WEBVIEW-VERTICAL-SCROLLBAR-TRACK-DRAWABLE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview vertical scrollbar track drawable pinned") {
        count("webView.setVerticalScrollbarTrackDrawable(null)") == 1
    }
    check("media webview vertical scrollbar track drawable helper once") {
        count("private fun lockDownVerticalScrollbarTrackDrawable(") == 1 &&
            count("lockDownVerticalScrollbarTrackDrawable") == 3
    }
    check("media webview vertical scrollbar track drawable both webviews") {
        count("lockDownVerticalScrollbarTrackDrawable(webView)") == 1 &&
            count("lockDownVerticalScrollbarTrackDrawable(transport)") == 1
    }
    check("media webview vertical scrollbar track drawable before script") {
        val lock = src.indexOf(
            "lockDownVerticalScrollbarTrackDrawable(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview vertical scrollbar track drawable transport pinned") {
        count(
            "lockDownVerticalScrollbarTrackDrawable(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview vertical scrollbar track drawable after horizontal thumb") {
        count(
            "lockDownHorizontalScrollbarThumbDrawable(webView)\n" +
                "        // M6 step 679:",
        ) == 1 &&
            count(
                "lockDownHorizontalScrollbarThumbDrawable(transport)\n" +
                    "                // M6 step 679:",
            ) == 1
    }
    check("media webview vertical scrollbar track drawable prior pins stand") {
        count("lockDownHorizontalScrollbarThumbDrawable(webView)") == 1 &&
            count("lockDownHorizontalScrollbarThumbDrawable(transport)") == 1 &&
            count("lockDownScrollChrome(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview vertical scrollbar track drawable script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
