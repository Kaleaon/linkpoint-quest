package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 697 (M6 step 643)
 * lives in its own file, like sections
 * 332-696. UNVERIFIED-ON-DEVICE.
 *
 * Survey: tooltip text. It was unset
 * anywhere in the media source, so a
 * theme or platform style setting
 * android:tooltipText could paint a
 * flat tooltip popup over the prim
 * face on a long laser hover or press.
 * lockDownTooltipText pins tooltipText
 * to null on the standing WebView and
 * the new-window transport; taps,
 * drag-scroll and typing work as
 * before. Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-TOOLTIP-TEXT.md.
 */
internal fun mediaWebViewTooltipTextChecks(seed: File) {
    // --- 697. M6, media WebView
    // tooltip text lockdown, step 643
    // (docs/M6-MEDIA-WEBVIEW-TOOLTIP-TEXT.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview tooltip text pinned") {
        count("webView.tooltipText = null") == 1
    }
    check("media webview tooltip text helper once") {
        count("private fun lockDownTooltipText(") == 1 &&
            count("lockDownTooltipText") == 3
    }
    check("media webview tooltip text both webviews") {
        count("lockDownTooltipText(webView)") == 1 &&
            count("lockDownTooltipText(transport)") == 1
    }
    check("media webview tooltip text before script") {
        val lock = src.indexOf(
            "lockDownTooltipText(webView)\n" +
                "        // M6 step 644:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview tooltip text transport pinned") {
        count(
            "lockDownTooltipText(transport)\n" +
                "                // M6 step 644:",
        ) == 1
    }
    check("media webview tooltip text after focusable") {
        count(
            "lockDownFocusable(webView)\n" +
                "        // M6 step 643:",
        ) == 1 &&
            count(
                "lockDownFocusable(transport)\n" +
                    "                // M6 step 643:",
            ) == 1
    }
    check("media webview tooltip text prior pins stand") {
        count("lockDownFocusable(webView)") == 1 &&
            count("lockDownFocusable(transport)") == 1 &&
            count("lockDownClickable(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview tooltip text script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
