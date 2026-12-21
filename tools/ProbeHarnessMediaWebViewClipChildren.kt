package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 685 (M6 step 631)
 * lives in its own file, like sections
 * 332-684. UNVERIFIED-ON-DEVICE.
 *
 * Survey: clip children, the geometry
 * path step 628 left. Outline clipping
 * is refused, but child clipping is
 * separate: WebView is a ViewGroup, and
 * a theme or platform style that
 * disables clipChildren would let its
 * child views paint outside the
 * WebView's own bounds, escaping the
 * prim face the page is pinned to at
 * 1:1.
 * lockDownClipChildren now pins it on
 * the standing WebView and the
 * new-window transport; taps, drag-scroll
 * and typing work as before. Shell-owned,
 * no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-CLIP-CHILDREN.md.
 */
internal fun mediaWebViewClipChildrenChecks(seed: File) {
    // --- 685. M6, media WebView clip
    // children lockdown, step 631
    // (docs/M6-MEDIA-WEBVIEW-CLIP-CHILDREN.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview clip children pinned") {
        count(
            "webView.clipChildren = true",
        ) == 1
    }
    check("media webview clip children helper once") {
        count(
            "private fun lockDownClipChildren(",
        ) == 1 &&
            count(".clipChildren") == 1
    }
    check("media webview clip children both webviews") {
        count("lockDownClipChildren(webView)") == 1 &&
            count("lockDownClipChildren(transport)") == 1
    }
    check("media webview clip children before script") {
        val lock = src.indexOf(
            "lockDownClipChildren(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview clip children transport pinned") {
        count(
            "lockDownClipChildren(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview clip children after duplicate parent state") {
        count(
            "lockDownDuplicateParentState(webView)\n" +
                "        // M6 step 631:",
        ) == 1 &&
            count(
                "lockDownDuplicateParentState(transport)\n" +
                    "                // M6 step 631:",
            ) == 1
    }
    check("media webview clip children prior pins stand") {
        count("lockDownDuplicateParentState(webView)") == 1 &&
            count("lockDownDuplicateParentState(transport)") == 1 &&
            count("lockDownOutlineClip(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview clip children script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
