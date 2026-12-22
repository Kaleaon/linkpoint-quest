package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 681 (M6 step 627)
 * lives in its own file, like sections
 * 332-680. UNVERIFIED-ON-DEVICE.
 *
 * Survey: background drawable, the paint
 * path step 623 left. The foreground is
 * cleared, but the background is a
 * separate path: any background drawable
 * the theme or platform style carries
 * would paint behind the page inside its
 * prim face, showing through wherever
 * the page is transparent and tinting
 * the pixels the wearer aims at, since
 * the face texture is the page at 1:1
 * (step 597). lockDownBackground now
 * clears it on the standing WebView and
 * the new-window transport; taps,
 * drag-scroll and typing work as before.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-BACKGROUND.md.
 */
internal fun mediaWebViewBackgroundChecks(seed: File) {
    // --- 681. M6, media WebView background
    // lockdown, step 627
    // (docs/M6-MEDIA-WEBVIEW-BACKGROUND.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview background cleared") {
        count("webView.background = null") == 1
    }
    check("media webview background helper once") {
        count("private fun lockDownBackground(") == 1 &&
            count(".background =") == 1
    }
    check("media webview background both webviews") {
        count("lockDownBackground(webView)") == 1 &&
            count("lockDownBackground(transport)") == 1
    }
    check("media webview background before script") {
        val lock = src.indexOf(
            "lockDownBackground(webView)\n" +
                "        // M6 step 628:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview background transport pinned") {
        count(
            "lockDownBackground(transport)\n" +
                "                // M6 step 628:",
        ) == 1
    }
    check("media webview background after transform") {
        count(
            "lockDownTransform(webView)\n" +
                "        // M6 step 627:",
        ) == 1 &&
            count(
                "lockDownTransform(transport)\n" +
                    "                // M6 step 627:",
            ) == 1
    }
    check("media webview background prior pins stand") {
        count("lockDownTransform(webView)") == 1 &&
            count("lockDownTransform(transport)") == 1 &&
            count("lockDownForeground(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview background script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
