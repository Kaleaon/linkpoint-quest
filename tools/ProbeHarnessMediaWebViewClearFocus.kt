package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 847 (M6 step 793)
 * lives in its own file, like sections
 * 332-846. UNVERIFIED-ON-DEVICE.
 *
 * Survey: focus. A fresh WebView
 * holds no focus and no state is
 * ever restored here, but
 * clearFocus was unset anywhere
 * in the media source (0 hits),
 * so nothing refused preset focus
 * the wearer never chose; the
 * clear view pin (792) did not
 * cover it. lockDownClearFocus
 * clears it before any page loads
 * on the standing WebView path
 * and the new-window transport
 * path (idempotent); focus
 * requested later stands.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-CLEAR-FOCUS.md.
 */
internal fun mediaWebViewClearFocusChecks(
    seed: File,
) {
    // --- 847. M6, media WebView clear
    // focus lockdown, step 793
    // (docs/M6-MEDIA-WEBVIEW-CLEAR-FOCUS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview clear focus pinned") {
        count("clearFocus()") == 1 &&
            count("clearFocus(") == 1
    }
    check("media webview clear focus helper once") {
        count(
            "private fun lockDownClearFocus(",
        ) == 1 &&
            count("lockDownClearFocus(") == 3
    }
    check("media webview clear focus both paths") {
        count(
            "lockDownClearFocus(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownClearFocus(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview clear focus before script") {
        val lock = src.indexOf(
            "lockDownClearFocus(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview clear focus transport pinned") {
        count(
            "lockDownClearView(transport)\n" +
                "                // M6 step 793:",
        ) == 1
    }
    check("media webview clear focus after clear view") {
        count(
            "lockDownClearView(webView)\n" +
                "        // M6 step 793:",
        ) == 1 &&
            count(
                "lockDownClearView(transport)\n" +
                    "                // M6 step 793:",
            ) == 1
    }
    check("media webview clear focus prior pins stand") {
        count("lockDownClearView(") == 3 &&
            count("lockDownHistory(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview clear focus later focus stands") {
        count("decoder.webView.requestFocus()") == 1 &&
            count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
