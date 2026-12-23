package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 784 (M6 step 730)
 * lives in its own file, like sections
 * 332-783. UNVERIFIED-ON-DEVICE.
 *
 * Survey: create context menu listener.
 * It was unset anywhere in the media
 * source, so nothing refused a
 * listener that would build a context
 * menu for the container the wearer
 * never chose; the focus change
 * listener pin (729) and the
 * long-press / context click pins
 * did not cover it.
 * lockDownOnCreateContextMenuListener
 * pins it to null (the default) on
 * the standing WebView and the
 * new-window transport. Shell-owned,
 * no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-ON-CREATE-CONTEXT-MENU-LISTENER.md.
 */
internal fun mediaWebViewOnCreateContextMenuListenerChecks(seed: File) {
    // --- 784. M6, media WebView
    // on-create-context-menu-listener
    // lockdown, step 730
    // (docs/M6-MEDIA-WEBVIEW-ON-CREATE-CONTEXT-MENU-LISTENER.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview create context menu listener pinned") {
        count("webView.setOnCreateContextMenuListener(null)") == 1 &&
            count("setOnCreateContextMenuListener") == 1
    }
    check("media webview create context menu listener helper once") {
        count("private fun lockDownOnCreateContextMenuListener(") == 1 &&
            count("lockDownOnCreateContextMenuListener") == 3
    }
    check("media webview create context menu listener both webviews") {
        count("lockDownOnCreateContextMenuListener(webView)") == 1 &&
            count("lockDownOnCreateContextMenuListener(transport)") == 1
    }
    check("media webview create context menu listener before script") {
        val lock = src.indexOf(
            "lockDownOnCreateContextMenuListener(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview create context menu listener transport pinned") {
        count(
            "lockDownOnCreateContextMenuListener(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview create context menu listener after focus") {
        count(
            "lockDownOnFocusChangeListener(webView)\n" +
                "        // M6 step 730:",
        ) == 1 &&
            count(
                "lockDownOnFocusChangeListener(transport)\n" +
                    "                // M6 step 730:",
            ) == 1
    }
    check("media webview create context menu listener prior pins stand") {
        count("lockDownOnFocusChangeListener(webView)") == 1 &&
            count("lockDownLongPress(webView)") == 1 &&
            count("lockDownContextClick(webView)") == 1 &&
            count("lockDownAutofill(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview create context menu listener script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
