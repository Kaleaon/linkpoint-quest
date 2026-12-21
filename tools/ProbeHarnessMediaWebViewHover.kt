package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 672 (M6 step 618)
 * lives in its own file, like sections
 * 332-671. UNVERIFIED-ON-DEVICE.
 *
 * Survey: hover, the flat-chrome path
 * steps 598/605 left. Long-press and
 * context click are refused, but hover
 * is a separate platform path: a flat
 * mouse or stylus hovering the view
 * raises the page's :hover state and
 * its title tooltip — flat chrome over
 * a prim face, and a hover the wearer
 * never made, since the laser arrives
 * as synthetic touch, never hover.
 * lockDownHover now consumes every
 * hover event on the standing WebView
 * and the new-window transport; taps,
 * drag-scroll and typing work as
 * before. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-HOVER.md.
 */
internal fun mediaWebViewHoverChecks(seed: File) {
    // --- 672. M6, media WebView hover
    // lockdown, step 618
    // (docs/M6-MEDIA-WEBVIEW-HOVER.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview hover refused") {
        count(
            "webView.setOnHoverListener { _, _ -> true }",
        ) == 1
    }
    check("media webview hover never passed through") {
        count("setOnHoverListener") == 1
    }
    check("media webview hover helper once") {
        count("private fun lockDownHover(") == 1
    }
    check("media webview hover both webviews") {
        count("lockDownHover(webView)") == 1 &&
            count("lockDownHover(transport)") == 1
    }
    check("media webview hover before script") {
        val lock = src.indexOf(
            "lockDownHover(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview hover transport pinned") {
        count(
            "lockDownHover(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview hover prior pins stand") {
        count("lockDownScrollContainer(webView)") == 1 &&
            count("lockDownScrollContainer(transport)") == 1 &&
            count("lockDownContextClick(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview hover script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
