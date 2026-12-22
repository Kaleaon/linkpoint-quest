package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 734 (M6 step 680)
 * lives in its own file, like sections
 * 332-733. UNVERIFIED-ON-DEVICE.
 *
 * Survey: horizontal scrollbar track
 * drawable. It was unset anywhere in
 * the media source, so a theme or
 * platform style setting
 * android:scrollbarTrackHorizontal could
 * draw a track over the media page
 * edge the wearer never chose, even
 * though the vertical track drawable
 * (679) pinned the vertical track
 * to null.
 * lockDownHorizontalScrollbarTrackDrawable
 * pins the track drawable to null on
 * the standing WebView and the
 * new-window transport. Shell-owned,
 * no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-HORIZONTAL-SCROLLBAR-TRACK-DRAWABLE.md.
 */
internal fun mediaWebViewHorizontalScrollbarTrackDrawableChecks(seed: File) {
    // --- 734. M6, media WebView horizontal
    // scrollbar track drawable lockdown,
    // step 680
    // (docs/M6-MEDIA-WEBVIEW-HORIZONTAL-SCROLLBAR-TRACK-DRAWABLE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview horizontal scrollbar track drawable pinned") {
        count("webView.setHorizontalScrollbarTrackDrawable(null)") == 1
    }
    check("media webview horizontal scrollbar track drawable helper once") {
        count("private fun lockDownHorizontalScrollbarTrackDrawable(") == 1 &&
            count("lockDownHorizontalScrollbarTrackDrawable") == 3
    }
    check("media webview horizontal scrollbar track drawable both webviews") {
        count("lockDownHorizontalScrollbarTrackDrawable(webView)") == 1 &&
            count("lockDownHorizontalScrollbarTrackDrawable(transport)") == 1
    }
    check("media webview horizontal scrollbar track drawable before script") {
        val lock = src.indexOf(
            "lockDownHorizontalScrollbarTrackDrawable(webView)\n" +
                "        // M6 step 681:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview horizontal scrollbar track drawable transport pinned") {
        count(
            "lockDownHorizontalScrollbarTrackDrawable(transport)\n" +
                "                // M6 step 681:",
        ) == 1
    }
    check("media webview horizontal scrollbar track drawable after vertical track") {
        count(
            "lockDownVerticalScrollbarTrackDrawable(webView)\n" +
                "        // M6 step 680:",
        ) == 1 &&
            count(
                "lockDownVerticalScrollbarTrackDrawable(transport)\n" +
                    "                // M6 step 680:",
            ) == 1
    }
    check("media webview horizontal scrollbar track drawable prior pins stand") {
        count("lockDownVerticalScrollbarTrackDrawable(webView)") == 1 &&
            count("lockDownVerticalScrollbarTrackDrawable(transport)") == 1 &&
            count("lockDownScrollChrome(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview horizontal scrollbar track drawable script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
