package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 653 (M6 step 599)
 * lives in its own file, like sections
 * 332-652. UNVERIFIED-ON-DEVICE.
 *
 * Survey: scroll chrome, the remainder
 * steps 591-598 left. The face texture
 * is the page drawn to a bitmap, and
 * the platform scrollbars / overscroll
 * glow rode their defaults (on), so a
 * drag-scroll painted flat chrome over
 * the page edge. lockDownScrollChrome
 * now pins both off on the standing
 * WebView and the new-window
 * transport; scrolling unchanged.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-SCROLL-CHROME.md.
 */
internal fun mediaWebViewScrollChromeChecks(seed: File) {
    // --- 653. M6, media WebView
    // scroll chrome lockdown, step 599
    // (docs/M6-MEDIA-WEBVIEW-SCROLL-CHROME.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview scroll bars off") {
        count("isHorizontalScrollBarEnabled = false") == 1 &&
            count("isVerticalScrollBarEnabled = false") == 1 &&
            count("ScrollBarEnabled = true") == 0
    }
    check("media webview overscroll never") {
        count("overScrollMode = View.OVER_SCROLL_NEVER") == 1
    }
    check("media webview scroll chrome helper once") {
        count("private fun lockDownScrollChrome(") == 1
    }
    check("media webview scroll chrome both webviews") {
        count("lockDownScrollChrome(webView)") == 1 &&
            count("lockDownScrollChrome(transport)") == 1
    }
    check("media webview scroll chrome before script") {
        val lock = src.indexOf(
            "lockDownScrollChrome(webView)",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview scroll chrome only two webviews") {
        count("WebView(context)") == 2
    }
    check("media webview scroll chrome touch stands") {
        count("decoder.webView.dispatchTouchEvent(event)") == 1
    }
    check("media webview scroll chrome script unchanged") {
        count("settings.javaScriptEnabled = true") == 1 &&
            count("settings.domStorageEnabled = true") == 1
    }
}
