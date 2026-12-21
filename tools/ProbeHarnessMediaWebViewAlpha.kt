package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 678 (M6 step 624)
 * lives in its own file, like sections
 * 332-677. UNVERIFIED-ON-DEVICE.
 *
 * Survey: view alpha, the compositing
 * path step 623 left. The foreground is
 * cleared, but alpha is a separate path:
 * any alpha below 1 the theme or
 * platform style carries would fade the
 * whole page inside its prim face,
 * washing out the pixels the wearer
 * aims at, since the face texture is
 * the page at 1:1 (step 597).
 * lockDownAlpha now pins alpha to fully
 * opaque on the standing WebView and
 * the new-window transport; taps,
 * drag-scroll and typing work as
 * before. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-ALPHA.md.
 */
internal fun mediaWebViewAlphaChecks(seed: File) {
    // --- 678. M6, media WebView alpha
    // lockdown, step 624
    // (docs/M6-MEDIA-WEBVIEW-ALPHA.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview alpha opaque") {
        count("webView.alpha = 1f") == 1
    }
    check("media webview alpha set once") {
        count(".alpha") == 1
    }
    check("media webview alpha helper once") {
        count("private fun lockDownAlpha(") == 1
    }
    check("media webview alpha both webviews") {
        count("lockDownAlpha(webView)") == 1 &&
            count("lockDownAlpha(transport)") == 1
    }
    check("media webview alpha before script") {
        val lock = src.indexOf(
            "lockDownAlpha(webView)\n" +
                "        // M6 step 625:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview alpha transport pinned") {
        count(
            "lockDownAlpha(transport)\n" +
                "                // M6 step 625:",
        ) == 1
    }
    check("media webview alpha prior pins stand") {
        count("lockDownForeground(webView)") == 1 &&
            count("lockDownForeground(transport)") == 1 &&
            count("lockDownPadding(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview alpha script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
