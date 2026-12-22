package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 698 (M6 step 644)
 * lives in its own file, like sections
 * 332-697. UNVERIFIED-ON-DEVICE.
 *
 * Survey: content description. It was
 * unset anywhere in the media source,
 * so a theme or platform style setting
 * android:contentDescription could make
 * an accessibility service announce a
 * stock label for the prim face itself,
 * ahead of the page's own content.
 * lockDownContentDescription pins
 * contentDescription to null on the
 * standing WebView and the new-window
 * transport; the page's descendants
 * stay readable as before. Shell-owned,
 * no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-CONTENT-DESCRIPTION.md.
 */
internal fun mediaWebViewContentDescriptionChecks(seed: File) {
    // --- 698. M6, media WebView
    // content description lockdown,
    // step 644
    // (docs/M6-MEDIA-WEBVIEW-CONTENT-DESCRIPTION.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview content description pinned") {
        count("webView.contentDescription = null") == 1
    }
    check("media webview content description helper once") {
        count("private fun lockDownContentDescription(") == 1 &&
            count("lockDownContentDescription") == 3
    }
    check("media webview content description both webviews") {
        count("lockDownContentDescription(webView)") == 1 &&
            count("lockDownContentDescription(transport)") == 1
    }
    check("media webview content description before script") {
        val lock = src.indexOf(
            "lockDownContentDescription(webView)\n" +
                "        // M6 step 645:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview content description transport pinned") {
        count(
            "lockDownContentDescription(transport)\n" +
                "                // M6 step 645:",
        ) == 1
    }
    check("media webview content description after tooltip") {
        count(
            "lockDownTooltipText(webView)\n" +
                "        // M6 step 644:",
        ) == 1 &&
            count(
                "lockDownTooltipText(transport)\n" +
                    "                // M6 step 644:",
            ) == 1
    }
    check("media webview content description prior pins stand") {
        count("lockDownTooltipText(webView)") == 1 &&
            count("lockDownTooltipText(transport)") == 1 &&
            count("lockDownFocusable(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview content description script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
