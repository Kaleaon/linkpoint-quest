package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 667 (M6 step 613)
 * lives in its own file, like sections
 * 332-666. UNVERIFIED-ON-DEVICE.
 *
 * Survey: obscured-touch filtering,
 * the remainder steps 591-612 left.
 * filterTouchesWhenObscured rode its
 * default (off), so a touch flagged
 * as arriving while the window was
 * obscured — the tapjacking shape —
 * would still reach the object
 * owner's page. The wearer's taps
 * are synthetic events this source
 * dispatches, carrying no obscured
 * flag. lockDownObscuredTouches now
 * pins filtering on for the standing
 * WebView and the new-window
 * transport; taps, drag-scroll and
 * typing are unchanged. Shell-owned,
 * no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-OBSCURED-TOUCHES.md.
 */
internal fun mediaWebViewObscuredTouchesChecks(seed: File) {
    // --- 667. M6, media WebView obscured
    // touch lockdown, step 613
    // (docs/M6-MEDIA-WEBVIEW-OBSCURED-TOUCHES.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview obscured touches filtered") {
        count(
            "webView.filterTouchesWhenObscured = true",
        ) == 1
    }
    check("media webview obscured touches never allowed") {
        count("filterTouchesWhenObscured = false") == 0
    }
    check("media webview obscured touches helper once") {
        count("private fun lockDownObscuredTouches(") == 1
    }
    check("media webview obscured touches both webviews") {
        count("lockDownObscuredTouches(webView)") == 1 &&
            count("lockDownObscuredTouches(transport)") == 1
    }
    check("media webview obscured touches before script") {
        val lock = src.indexOf(
            "lockDownObscuredTouches(webView)\n" +
                "        // M6 step 614:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview obscured touches transport pinned") {
        count(
            "lockDownObscuredTouches(transport)\n" +
                "                // M6 step 614:",
        ) == 1
    }
    check("media webview obscured touches prior pins stand") {
        count("lockDownStateSaving(webView)") == 1 &&
            count("lockDownStateSaving(transport)") == 1 &&
            count("settings.javaScriptEnabled = true") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview obscured touches dispatch stands") {
        count("dispatchTouchEvent(event)") == 1 &&
            count("FLAG_WINDOW_IS_OBSCURED") == 0
    }
}
