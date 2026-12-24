package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 797 (M6 step 743)
 * lives in its own file, like sections
 * 332-796. UNVERIFIED-ON-DEVICE.
 *
 * Survey: hovered state. It was
 * unset anywhere in the media
 * source, so nothing refused a
 * hovered container state the
 * wearer never chose; the
 * pressed pin (742) and the
 * selected pin (741)
 * did not cover it.
 * lockDownHovered pins it to
 * false (the default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-HOVERED.md.
 */
internal fun mediaWebViewHoveredChecks(seed: File) {
    // --- 797. M6, media WebView
    // hovered lockdown,
    // step 743
    // (docs/M6-MEDIA-WEBVIEW-HOVERED.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview hovered pinned") {
        count("isHovered") == 1 &&
            count("webView.isHovered = false") == 1
    }
    check("media webview hovered helper once") {
        count(
            "private fun lockDownHovered(",
        ) == 1 &&
            count("lockDownHovered") == 3
    }
    check("media webview hovered both webviews") {
        count("lockDownHovered(webView)") == 1 &&
            count("lockDownHovered(transport)") == 1
    }
    check("media webview hovered before script") {
        val lock = src.indexOf(
            "lockDownHovered(webView)\n" +
                "        // M6 step 744:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview hovered transport pinned") {
        count(
            "lockDownHovered(transport)\n" +
                "                // M6 step 744:",
        ) == 1
    }
    check("media webview hovered after pressed") {
        count(
            "lockDownPressed(webView)\n" +
                "        // M6 step 743:",
        ) == 1 &&
            count(
                "lockDownPressed(transport)\n" +
                    "                // M6 step 743:",
            ) == 1
    }
    check("media webview hovered prior pins stand") {
        count("lockDownPressed(webView)") == 1 &&
            count("lockDownSelected(webView)") == 1 &&
            count("lockDownWillNotCacheDrawing(webView)") == 1 &&
            count("lockDownLongPress(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview hovered script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
