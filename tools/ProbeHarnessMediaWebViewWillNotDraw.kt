package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 793 (M6 step 739)
 * lives in its own file, like sections
 * 332-792. UNVERIFIED-ON-DEVICE.
 *
 * Survey: will-not-draw. It was unset
 * anywhere in the media source, so
 * nothing refused a flag suppressing
 * the container's own drawing in a
 * way the wearer never chose; the
 * system gesture exclusion rects pin
 * (738) and the clip bounds pin (737)
 * did not cover it.
 * lockDownWillNotDraw pins it to
 * false (the default) on the standing
 * WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-WILL-NOT-DRAW.md.
 */
internal fun mediaWebViewWillNotDrawChecks(seed: File) {
    // --- 793. M6, media WebView
    // will-not-draw lockdown, step 739
    // (docs/M6-MEDIA-WEBVIEW-WILL-NOT-DRAW.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview will not draw pinned") {
        count("setWillNotDraw") == 1 &&
            count("webView.setWillNotDraw(false)") == 1
    }
    check("media webview will not draw helper once") {
        count(
            "private fun lockDownWillNotDraw(",
        ) == 1 &&
            count("lockDownWillNotDraw") == 3
    }
    check("media webview will not draw both webviews") {
        count("lockDownWillNotDraw(webView)") == 1 &&
            count("lockDownWillNotDraw(transport)") == 1
    }
    check("media webview will not draw before script") {
        val lock = src.indexOf(
            "lockDownWillNotDraw(webView)\n" +
                "        // M6 step 740:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview will not draw transport pinned") {
        count(
            "lockDownWillNotDraw(transport)\n" +
                "                // M6 step 740:",
        ) == 1
    }
    check("media webview will not draw after gesture exclusion") {
        count(
            "lockDownSystemGestureExclusionRects(webView)\n" +
                "        // M6 step 739:",
        ) == 1 &&
            count(
                "lockDownSystemGestureExclusionRects(transport)\n" +
                    "                // M6 step 739:",
            ) == 1
    }
    check("media webview will not draw prior pins stand") {
        count("lockDownSystemGestureExclusionRects(webView)") == 1 &&
            count("lockDownClipBounds(webView)") == 1 &&
            count("lockDownOnReceiveContentListener(webView)") == 1 &&
            count("lockDownLongPress(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview will not draw script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
