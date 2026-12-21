package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 671 (M6 step 617)
 * lives in its own file, like sections
 * 332-670. UNVERIFIED-ON-DEVICE.
 *
 * Survey: scroll-container window
 * panning, the flat-chrome path steps
 * 599/616 left. Scrollbars, overscroll
 * and nested scrolling are pinned off,
 * but the view can still be marked a
 * scroll container, which lets the
 * flat window manager pan/resize the
 * window around it (the IME-pan shape)
 * — flat chrome moving a page that
 * lives on a prim face, with no flat
 * keyboard here; the VR keyboard types
 * synthetically. lockDownScrollContainer
 * now pins it off for the standing
 * WebView and the new-window
 * transport; drag-scroll inside the
 * page and typing work as before.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-SCROLL-CONTAINER.md.
 */
internal fun mediaWebViewScrollContainerChecks(seed: File) {
    // --- 671. M6, media WebView scroll
    // container lockdown, step 617
    // (docs/M6-MEDIA-WEBVIEW-SCROLL-CONTAINER.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview scroll container refused") {
        count(
            "webView.isScrollContainer = false",
        ) == 1
    }
    check("media webview scroll container never allowed") {
        count("isScrollContainer = true") == 0
    }
    check("media webview scroll container helper once") {
        count("private fun lockDownScrollContainer(") == 1
    }
    check("media webview scroll container both webviews") {
        count("lockDownScrollContainer(webView)") == 1 &&
            count("lockDownScrollContainer(transport)") == 1
    }
    check("media webview scroll container before script") {
        val lock = src.indexOf(
            "lockDownScrollContainer(webView)\n" +
                "        // M6 step 618:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview scroll container transport pinned") {
        count(
            "lockDownScrollContainer(transport)\n" +
                "                // M6 step 618:",
        ) == 1
    }
    check("media webview scroll container prior pins stand") {
        count("lockDownNestedScrolling(webView)") == 1 &&
            count("lockDownNestedScrolling(transport)") == 1 &&
            count("lockDownScrollChrome(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview scroll container script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
