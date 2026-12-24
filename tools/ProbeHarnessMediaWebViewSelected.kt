package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 795 (M6 step 741)
 * lives in its own file, like sections
 * 332-794. UNVERIFIED-ON-DEVICE.
 *
 * Survey: selected state. It was
 * unset anywhere in the media
 * source, so nothing refused a
 * selected container state the
 * wearer never chose; the
 * will-not-cache-drawing pin (740)
 * and the will-not-draw pin (739)
 * did not cover it.
 * lockDownSelected pins it to
 * false (the default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-SELECTED.md.
 */
internal fun mediaWebViewSelectedChecks(seed: File) {
    // --- 795. M6, media WebView
    // selected lockdown,
    // step 741
    // (docs/M6-MEDIA-WEBVIEW-SELECTED.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview selected pinned") {
        count("isSelected") == 1 &&
            count("webView.isSelected = false") == 1
    }
    check("media webview selected helper once") {
        count(
            "private fun lockDownSelected(",
        ) == 1 &&
            count("lockDownSelected") == 3
    }
    check("media webview selected both webviews") {
        count("lockDownSelected(webView)") == 1 &&
            count("lockDownSelected(transport)") == 1
    }
    check("media webview selected before script") {
        val lock = src.indexOf(
            "lockDownSelected(webView)\n" +
                "        // M6 step 742:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview selected transport pinned") {
        count(
            "lockDownSelected(transport)\n" +
                "                // M6 step 742:",
        ) == 1
    }
    check("media webview selected after will not cache drawing") {
        count(
            "lockDownWillNotCacheDrawing(webView)\n" +
                "        // M6 step 741:",
        ) == 1 &&
            count(
                "lockDownWillNotCacheDrawing(transport)\n" +
                    "                // M6 step 741:",
            ) == 1
    }
    check("media webview selected prior pins stand") {
        count("lockDownWillNotCacheDrawing(webView)") == 1 &&
            count("lockDownWillNotDraw(webView)") == 1 &&
            count("lockDownSystemGestureExclusionRects(webView)") == 1 &&
            count("lockDownLongPress(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview selected script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
