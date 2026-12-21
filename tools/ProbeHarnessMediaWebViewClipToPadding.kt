package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 687 (M6 step 633)
 * lives in its own file, like sections
 * 332-686. UNVERIFIED-ON-DEVICE.
 *
 * Survey: clip to padding, the geometry
 * path step 631 left. clipChildren is
 * pinned, but a theme or platform style
 * disabling clipToPadding would let the
 * WebView's child views paint into its
 * padding area, escaping the padded
 * bounds of the prim face the page is
 * pinned to at 1:1.
 * lockDownClipToPadding now pins it on
 * the standing WebView and the
 * new-window transport; taps, drag-scroll
 * and typing work as before. Shell-owned,
 * no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-CLIP-TO-PADDING.md.
 */
internal fun mediaWebViewClipToPaddingChecks(seed: File) {
    // --- 687. M6, media WebView clip to
    // padding lockdown, step 633
    // (docs/M6-MEDIA-WEBVIEW-CLIP-TO-PADDING.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview clip to padding pinned") {
        count(
            "webView.setClipToPadding(true)",
        ) == 1
    }
    check("media webview clip to padding helper once") {
        count(
            "private fun lockDownClipToPadding(",
        ) == 1 &&
            count(".setClipToPadding") == 1
    }
    check("media webview clip to padding both webviews") {
        count("lockDownClipToPadding(webView)") == 1 &&
            count("lockDownClipToPadding(transport)") == 1
    }
    check("media webview clip to padding before script") {
        val lock = src.indexOf(
            "lockDownClipToPadding(webView)\n" +
                "        // M6 step 634:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview clip to padding transport pinned") {
        count(
            "lockDownClipToPadding(transport)\n" +
                "                // M6 step 634:",
        ) == 1
    }
    check("media webview clip to padding after add states") {
        count(
            "lockDownAddStatesFromChildren(webView)\n" +
                "        // M6 step 633:",
        ) == 1 &&
            count(
                "lockDownAddStatesFromChildren(transport)\n" +
                    "                // M6 step 633:",
            ) == 1
    }
    check("media webview clip to padding prior pins stand") {
        count("lockDownAddStatesFromChildren(webView)") == 1 &&
            count("lockDownAddStatesFromChildren(transport)") == 1 &&
            count("lockDownClipChildren(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview clip to padding script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
