package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 884 (M6 step 830)
 * lives in its own file, like sections
 * 332-883. UNVERIFIED-ON-DEVICE.
 *
 * Survey: text-editor check. A fresh
 * WebView holds no focus and no page
 * is loaded yet, and no state is ever
 * restored here, but the text-editor
 * check was unset anywhere in the
 * media source (0 hits), so nothing
 * asked the fresh view before a page
 * could claim editing state; the
 * screen-state pin (829) covers the
 * screen only. lockDownOnCheckIsTextEditor
 * runs the check before any page
 * loads on the standing WebView path
 * and the new-window transport path,
 * discarding the result (idempotent).
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-ON-CHECK-IS-TEXT-EDITOR.md.
 */
internal fun mediaWebViewOnCheckIsTextEditorChecks(
    seed: File,
) {
    // --- 884. M6, media WebView on check
    // is text editor lockdown, step 830
    // (docs/M6-MEDIA-WEBVIEW-ON-CHECK-IS-TEXT-EDITOR.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview text editor pinned") {
        count(".onCheckIsTextEditor()") == 1 &&
            count("onCheckIsTextEditor(") == 1 &&
            count("onCheckIsTextEditor()") == 1
    }
    check("media webview text editor helper once") {
        count(
            "private fun lockDownOnCheckIsTextEditor(",
        ) == 1 &&
            count("lockDownOnCheckIsTextEditor(") == 3
    }
    check("media webview text editor both paths") {
        count(
            "lockDownOnCheckIsTextEditor(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownOnCheckIsTextEditor(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview text editor before script") {
        val lock = src.indexOf(
            "lockDownOnCheckIsTextEditor(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview text editor transport pinned") {
        count(
            "lockDownOnScreenStateChanged(transport)\n" +
                "                // M6 step 830:",
        ) == 1
    }
    check("media webview text editor after screen") {
        count(
            "lockDownOnScreenStateChanged(webView)\n" +
                "        // M6 step 830:",
        ) == 1 &&
            count(
                "lockDownOnScreenStateChanged(transport)\n" +
                    "                // M6 step 830:",
            ) == 1
    }
    check("media webview text editor prior pins stand") {
        count("lockDownOnScreenStateChanged(") == 3 &&
            count("lockDownOnCancelPendingInputEvents(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview text editor no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
