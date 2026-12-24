package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 798 (M6 step 744)
 * lives in its own file, like sections
 * 332-797. UNVERIFIED-ON-DEVICE.
 *
 * Survey: activated state. It was
 * unset anywhere in the media
 * source, so nothing refused an
 * activated container state the
 * wearer never chose; the
 * hovered pin (743) and the
 * pressed pin (742)
 * did not cover it.
 * lockDownActivated pins it to
 * false (the default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-ACTIVATED.md.
 */
internal fun mediaWebViewActivatedChecks(seed: File) {
    // --- 798. M6, media WebView
    // activated lockdown,
    // step 744
    // (docs/M6-MEDIA-WEBVIEW-ACTIVATED.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview activated pinned") {
        count("isActivated") == 1 &&
            count("webView.isActivated = false") == 1
    }
    check("media webview activated helper once") {
        count(
            "private fun lockDownActivated(",
        ) == 1 &&
            count("lockDownActivated") == 3
    }
    check("media webview activated both webviews") {
        count("lockDownActivated(webView)") == 1 &&
            count("lockDownActivated(transport)") == 1
    }
    check("media webview activated before script") {
        val lock = src.indexOf(
            "lockDownActivated(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview activated transport pinned") {
        count(
            "lockDownActivated(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview activated after hovered") {
        count(
            "lockDownHovered(webView)\n" +
                "        // M6 step 744:",
        ) == 1 &&
            count(
                "lockDownHovered(transport)\n" +
                    "                // M6 step 744:",
            ) == 1
    }
    check("media webview activated prior pins stand") {
        count("lockDownHovered(webView)") == 1 &&
            count("lockDownPressed(webView)") == 1 &&
            count("lockDownSelected(webView)") == 1 &&
            count("lockDownLongPress(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview activated script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
