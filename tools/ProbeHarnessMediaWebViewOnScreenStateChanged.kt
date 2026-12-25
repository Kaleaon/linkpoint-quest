package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 883 (M6 step 829)
 * lives in its own file, like sections
 * 332-882. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset screen-off state. The
 * wearer is looking at the panel, so
 * the screen is on, and no state is
 * ever restored here, but the
 * screen-state report was unset
 * anywhere in the media source
 * (0 hits), so nothing refused a
 * preset screen-off state the wearer
 * never chose; the pending-input pin
 * (828) covers input only.
 * lockDownOnScreenStateChanged
 * reports SCREEN_STATE_ON before any
 * page loads on the standing WebView
 * path and the new-window transport
 * path (idempotent).
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-ON-SCREEN-STATE-CHANGED.md.
 */
internal fun mediaWebViewOnScreenStateChangedChecks(
    seed: File,
) {
    // --- 883. M6, media WebView on screen
    // state changed lockdown, step 829
    // (docs/M6-MEDIA-WEBVIEW-ON-SCREEN-STATE-CHANGED.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview screen state pinned") {
        count(".onScreenStateChanged(") == 1 &&
            count("onScreenStateChanged(") == 1 &&
            count("View.SCREEN_STATE_ON") == 1
    }
    check("media webview screen state helper once") {
        count(
            "private fun lockDownOnScreenStateChanged(",
        ) == 1 &&
            count("lockDownOnScreenStateChanged(") == 3
    }
    check("media webview screen state both paths") {
        count(
            "lockDownOnScreenStateChanged(webView)\n" +
                "        // M6 step 830:",
        ) == 1 &&
            count(
                "lockDownOnScreenStateChanged(transport)\n" +
                    "                // M6 step 830:",
            ) == 1
    }
    check("media webview screen state before script") {
        val lock = src.indexOf(
            "lockDownOnScreenStateChanged(webView)\n" +
                "        // M6 step 830:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview screen state transport pinned") {
        count(
            "lockDownOnCancelPendingInputEvents(transport)\n" +
                "                // M6 step 829:",
        ) == 1
    }
    check("media webview screen state after pending") {
        count(
            "lockDownOnCancelPendingInputEvents(webView)\n" +
                "        // M6 step 829:",
        ) == 1 &&
            count(
                "lockDownOnCancelPendingInputEvents(transport)\n" +
                    "                // M6 step 829:",
            ) == 1
    }
    check("media webview screen state prior pins stand") {
        count("lockDownOnCancelPendingInputEvents(") == 3 &&
            count("lockDownDispatchWindowFocusChanged(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview screen state no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
