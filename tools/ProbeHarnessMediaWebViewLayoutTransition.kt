package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 688 (M6 step 634)
 * lives in its own file, like sections
 * 332-687. UNVERIFIED-ON-DEVICE.
 *
 * Survey: layout-transition animation.
 * A theme or platform style enabling
 * animateLayoutChanges would install a
 * LayoutTransition animating the
 * WebView's child views as they are
 * added or removed, moving or fading
 * page children inside the prim face
 * away from the 1:1 laser aim.
 * lockDownLayoutTransition now refuses
 * it on the standing WebView and the
 * new-window transport; taps, drag-scroll
 * and typing work as before. Shell-owned,
 * no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-LAYOUT-TRANSITION.md.
 */
internal fun mediaWebViewLayoutTransitionChecks(seed: File) {
    // --- 688. M6, media WebView layout
    // transition lockdown, step 634
    // (docs/M6-MEDIA-WEBVIEW-LAYOUT-TRANSITION.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview layout transition pinned") {
        count(
            "webView.layoutTransition = null",
        ) == 1
    }
    check("media webview layout transition helper once") {
        count(
            "private fun lockDownLayoutTransition(",
        ) == 1 &&
            count(".layoutTransition") == 1
    }
    check("media webview layout transition both webviews") {
        count("lockDownLayoutTransition(webView)") == 1 &&
            count("lockDownLayoutTransition(transport)") == 1
    }
    check("media webview layout transition before script") {
        val lock = src.indexOf(
            "lockDownLayoutTransition(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview layout transition transport pinned") {
        count(
            "lockDownLayoutTransition(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview layout transition after clip to padding") {
        count(
            "lockDownClipToPadding(webView)\n" +
                "        // M6 step 634:",
        ) == 1 &&
            count(
                "lockDownClipToPadding(transport)\n" +
                    "                // M6 step 634:",
            ) == 1
    }
    check("media webview layout transition prior pins stand") {
        count("lockDownClipToPadding(webView)") == 1 &&
            count("lockDownClipToPadding(transport)") == 1 &&
            count("lockDownAddStatesFromChildren(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview layout transition script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
