package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 796 (M6 step 742)
 * lives in its own file, like sections
 * 332-795. UNVERIFIED-ON-DEVICE.
 *
 * Survey: pressed state. It was
 * unset anywhere in the media
 * source, so nothing refused a
 * pressed container state the
 * wearer never chose; the
 * selected pin (741) and the
 * will-not-cache-drawing pin (740)
 * did not cover it.
 * lockDownPressed pins it to
 * false (the default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-PRESSED.md.
 */
internal fun mediaWebViewPressedChecks(seed: File) {
    // --- 796. M6, media WebView
    // pressed lockdown,
    // step 742
    // (docs/M6-MEDIA-WEBVIEW-PRESSED.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview pressed pinned") {
        count("isPressed") == 1 &&
            count("webView.isPressed = false") == 1
    }
    check("media webview pressed helper once") {
        count(
            "private fun lockDownPressed(",
        ) == 1 &&
            count("lockDownPressed") == 3
    }
    check("media webview pressed both webviews") {
        count("lockDownPressed(webView)") == 1 &&
            count("lockDownPressed(transport)") == 1
    }
    check("media webview pressed before script") {
        val lock = src.indexOf(
            "lockDownPressed(webView)\n" +
                "        // M6 step 743:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview pressed transport pinned") {
        count(
            "lockDownPressed(transport)\n" +
                "                // M6 step 743:",
        ) == 1
    }
    check("media webview pressed after selected") {
        count(
            "lockDownSelected(webView)\n" +
                "        // M6 step 742:",
        ) == 1 &&
            count(
                "lockDownSelected(transport)\n" +
                    "                // M6 step 742:",
            ) == 1
    }
    check("media webview pressed prior pins stand") {
        count("lockDownSelected(webView)") == 1 &&
            count("lockDownWillNotCacheDrawing(webView)") == 1 &&
            count("lockDownWillNotDraw(webView)") == 1 &&
            count("lockDownLongPress(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview pressed script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
