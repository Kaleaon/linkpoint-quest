package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 799 (M6 step 745)
 * lives in its own file, like sections
 * 332-798. UNVERIFIED-ON-DEVICE.
 *
 * Survey: transient state. It was
 * unset anywhere in the media
 * source, so nothing refused a
 * transient container state the
 * wearer never chose; the
 * activated pin (744) and the
 * hovered pin (743)
 * did not cover it.
 * lockDownHasTransientState pins it to
 * false (the default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-HAS-TRANSIENT-STATE.md.
 */
internal fun mediaWebViewHasTransientStateChecks(seed: File) {
    // --- 799. M6, media WebView
    // transient-state lockdown,
    // step 745
    // (docs/M6-MEDIA-WEBVIEW-HAS-TRANSIENT-STATE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview transient state pinned") {
        count("setHasTransientState") == 1 &&
            count("webView.setHasTransientState(false)") == 1
    }
    check("media webview transient state helper once") {
        count(
            "private fun lockDownHasTransientState(",
        ) == 1 &&
            count("lockDownHasTransientState") == 3
    }
    check("media webview transient state both webviews") {
        count("lockDownHasTransientState(webView)") == 1 &&
            count("lockDownHasTransientState(transport)") == 1
    }
    check("media webview transient state before script") {
        val lock = src.indexOf(
            "lockDownHasTransientState(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview transient state transport pinned") {
        count(
            "lockDownHasTransientState(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview transient state after activated") {
        count(
            "lockDownActivated(webView)\n" +
                "        // M6 step 745:",
        ) == 1 &&
            count(
                "lockDownActivated(transport)\n" +
                    "                // M6 step 745:",
            ) == 1
    }
    check("media webview transient state prior pins stand") {
        count("lockDownActivated(webView)") == 1 &&
            count("lockDownHovered(webView)") == 1 &&
            count("lockDownPressed(webView)") == 1 &&
            count("lockDownSelected(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview transient state script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
