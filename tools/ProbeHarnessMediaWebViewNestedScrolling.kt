package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 670 (M6 step 616)
 * lives in its own file, like sections
 * 332-669. UNVERIFIED-ON-DEVICE.
 *
 * Survey: nested scrolling, the scroll
 * hand-off step 599 left. That step
 * pinned the scrollbars and overscroll
 * glow off, but nested scrolling rode
 * its default: a drag-scroll reaching
 * the page's edge can hand its
 * remaining motion to a flat parent
 * view through the nested scrolling
 * protocol — motion the wearer aimed
 * at the page moving chrome outside
 * VR instead. There is no scrolling
 * parent here; the page is the whole
 * surface. lockDownNestedScrolling
 * now pins it off for the standing
 * WebView and the new-window
 * transport; drag-scroll inside the
 * page works as before.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-NESTED-SCROLLING.md.
 */
internal fun mediaWebViewNestedScrollingChecks(seed: File) {
    // --- 670. M6, media WebView nested
    // scrolling lockdown, step 616
    // (docs/M6-MEDIA-WEBVIEW-NESTED-SCROLLING.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview nested scrolling refused") {
        count(
            "webView.isNestedScrollingEnabled = false",
        ) == 1
    }
    check("media webview nested scrolling never allowed") {
        count("isNestedScrollingEnabled = true") == 0 &&
            count("startNestedScroll") == 0
    }
    check("media webview nested scrolling helper once") {
        count("private fun lockDownNestedScrolling(") == 1
    }
    check("media webview nested scrolling both webviews") {
        count("lockDownNestedScrolling(webView)") == 1 &&
            count("lockDownNestedScrolling(transport)") == 1
    }
    check("media webview nested scrolling before script") {
        val lock = src.indexOf(
            "lockDownNestedScrolling(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview nested scrolling transport pinned") {
        count(
            "lockDownNestedScrolling(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview nested scrolling prior pins stand") {
        count("lockDownHandwriting(webView)") == 1 &&
            count("lockDownHandwriting(transport)") == 1 &&
            count("lockDownScrollChrome(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview nested scrolling script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
