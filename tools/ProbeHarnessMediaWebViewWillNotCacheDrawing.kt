package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 794 (M6 step 740)
 * lives in its own file, like sections
 * 332-793. UNVERIFIED-ON-DEVICE.
 *
 * Survey: will-not-cache-drawing. It
 * was unset anywhere in the media
 * source, so nothing refused a flag
 * suppressing the container's drawing
 * cache in a way the wearer never
 * chose; the will-not-draw pin (739)
 * and the system gesture exclusion
 * rects pin (738) did not cover it.
 * lockDownWillNotCacheDrawing pins it
 * to false (the default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-WILL-NOT-CACHE-DRAWING.md.
 */
internal fun mediaWebViewWillNotCacheDrawingChecks(seed: File) {
    // --- 794. M6, media WebView
    // will-not-cache-drawing lockdown,
    // step 740
    // (docs/M6-MEDIA-WEBVIEW-WILL-NOT-CACHE-DRAWING.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview will not cache drawing pinned") {
        count("setWillNotCacheDrawing") == 1 &&
            count("webView.setWillNotCacheDrawing(false)") == 1
    }
    check("media webview will not cache drawing helper once") {
        count(
            "private fun lockDownWillNotCacheDrawing(",
        ) == 1 &&
            count("lockDownWillNotCacheDrawing") == 3
    }
    check("media webview will not cache drawing both webviews") {
        count("lockDownWillNotCacheDrawing(webView)") == 1 &&
            count("lockDownWillNotCacheDrawing(transport)") == 1
    }
    check("media webview will not cache drawing before script") {
        val lock = src.indexOf(
            "lockDownWillNotCacheDrawing(webView)\n" +
                "        // M6 step 741:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview will not cache drawing transport pinned") {
        count(
            "lockDownWillNotCacheDrawing(transport)\n" +
                "                // M6 step 741:",
        ) == 1
    }
    check("media webview will not cache drawing after will not draw") {
        count(
            "lockDownWillNotDraw(webView)\n" +
                "        // M6 step 740:",
        ) == 1 &&
            count(
                "lockDownWillNotDraw(transport)\n" +
                    "                // M6 step 740:",
            ) == 1
    }
    check("media webview will not cache drawing prior pins stand") {
        count("lockDownWillNotDraw(webView)") == 1 &&
            count("lockDownSystemGestureExclusionRects(webView)") == 1 &&
            count("lockDownClipBounds(webView)") == 1 &&
            count("lockDownLongPress(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview will not cache drawing script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
