package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 885 (M6 step 831)
 * lives in its own file, like sections
 * 332-884. UNVERIFIED-ON-DEVICE.
 *
 * Survey: attachment-state check. A
 * fresh offscreen WebView is not
 * attached to any window and no state
 * is ever restored here, but the
 * attachment-state check was unset
 * anywhere in the media source (0
 * hits), so nothing asked the fresh
 * view before a page could claim
 * attachment state; the text-editor
 * pin (830) covers editing only.
 * lockDownIsAttachedToWindow runs the
 * check before any page loads on the
 * standing WebView path and the
 * new-window transport path,
 * discarding the result (idempotent).
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-IS-ATTACHED-TO-WINDOW.md.
 */
internal fun mediaWebViewIsAttachedToWindowChecks(
    seed: File,
) {
    // --- 885. M6, media WebView is
    // attached to window lockdown, step
    // 831
    // (docs/M6-MEDIA-WEBVIEW-IS-ATTACHED-TO-WINDOW.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview attached pinned") {
        count(".isAttachedToWindow()") == 1 &&
            count("isAttachedToWindow(") == 1 &&
            count("isAttachedToWindow()") == 1
    }
    check("media webview attached helper once") {
        count(
            "private fun lockDownIsAttachedToWindow(",
        ) == 1 &&
            count("lockDownIsAttachedToWindow(") == 3
    }
    check("media webview attached both paths") {
        count(
            "lockDownIsAttachedToWindow(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownIsAttachedToWindow(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview attached before script") {
        val lock = src.indexOf(
            "lockDownIsAttachedToWindow(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview attached transport pinned") {
        count(
            "lockDownOnCheckIsTextEditor(transport)\n" +
                "                // M6 step 831:",
        ) == 1
    }
    check("media webview attached after text editor") {
        count(
            "lockDownOnCheckIsTextEditor(webView)\n" +
                "        // M6 step 831:",
        ) == 1 &&
            count(
                "lockDownOnCheckIsTextEditor(transport)\n" +
                    "                // M6 step 831:",
            ) == 1
    }
    check("media webview attached prior pins stand") {
        count("lockDownOnCheckIsTextEditor(") == 3 &&
            count("lockDownOnScreenStateChanged(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview attached no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
