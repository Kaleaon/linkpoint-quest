package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 677 (M6 step 623)
 * lives in its own file, like sections
 * 332-676. UNVERIFIED-ON-DEVICE.
 *
 * Survey: the foreground drawable, the
 * paint path step 622 left. Padding is
 * pinned to zero, but a foreground
 * drawable is a separate path: any
 * foreground the theme or platform
 * style carries (a tint, a border, a
 * ripple) draws over the page inside
 * its prim face — flat chrome obscuring
 * the pixels the wearer aims at, since
 * the face texture is the page at 1:1
 * (step 597). lockDownForeground now
 * clears the foreground on the standing
 * WebView and the new-window transport;
 * taps, drag-scroll and typing work as
 * before. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-FOREGROUND.md.
 */
internal fun mediaWebViewForegroundChecks(seed: File) {
    // --- 677. M6, media WebView foreground
    // lockdown, step 623
    // (docs/M6-MEDIA-WEBVIEW-FOREGROUND.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview foreground cleared") {
        count("webView.foreground = null") == 1
    }
    check("media webview foreground set once") {
        count(".foreground =") == 1
    }
    check("media webview foreground helper once") {
        count("private fun lockDownForeground(") == 1
    }
    check("media webview foreground both webviews") {
        count("lockDownForeground(webView)") == 1 &&
            count("lockDownForeground(transport)") == 1
    }
    check("media webview foreground before script") {
        val lock = src.indexOf(
            "lockDownForeground(webView)\n" +
                "        // M6 step 624:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview foreground transport pinned") {
        count(
            "lockDownForeground(transport)\n" +
                "                // M6 step 624:",
        ) == 1
    }
    check("media webview foreground prior pins stand") {
        count("lockDownPadding(webView)") == 1 &&
            count("lockDownPadding(transport)") == 1 &&
            count("lockDownWindowInsets(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview foreground script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
