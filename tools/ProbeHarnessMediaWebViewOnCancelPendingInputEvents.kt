package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 882 (M6 step 828)
 * lives in its own file, like sections
 * 332-881. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset pending-input state.
 * A fresh WebView has no input pending
 * and no state is ever restored here,
 * but the cancellation report was
 * unset anywhere in the media source
 * (0 hits), so nothing refused a
 * preset pending-input state the
 * wearer never chose; the earlier
 * direct cancel pin only covers the
 * cancel itself, not this report, and
 * the dispatch pin (827) covers window
 * focus only.
 * lockDownOnCancelPendingInputEvents
 * reports the cancellation before any
 * page loads on the standing WebView
 * path and the new-window transport
 * path (idempotent).
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-ON-CANCEL-PENDING-INPUT-EVENTS.md.
 */
internal fun mediaWebViewOnCancelPendingInputEventsChecks(
    seed: File,
) {
    // --- 882. M6, media WebView on cancel
    // pending input events lockdown,
    // step 828
    // (docs/M6-MEDIA-WEBVIEW-ON-CANCEL-PENDING-INPUT-EVENTS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview cancel pending report pinned") {
        count(".onCancelPendingInputEvents(") == 1 &&
            count("onCancelPendingInputEvents(") == 1
    }
    check("media webview cancel pending helper once") {
        count(
            "private fun lockDownOnCancelPendingInputEvents(",
        ) == 1 &&
            count("lockDownOnCancelPendingInputEvents(") == 3
    }
    check("media webview cancel pending both paths") {
        count(
            "lockDownOnCancelPendingInputEvents(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownOnCancelPendingInputEvents(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview cancel pending before script") {
        val lock = src.indexOf(
            "lockDownOnCancelPendingInputEvents(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview cancel pending transport pinned") {
        count(
            "lockDownDispatchWindowFocusChanged(transport)\n" +
                "                // M6 step 828:",
        ) == 1
    }
    check("media webview cancel pending after dispatch") {
        count(
            "lockDownDispatchWindowFocusChanged(webView)\n" +
                "        // M6 step 828:",
        ) == 1 &&
            count(
                "lockDownDispatchWindowFocusChanged(transport)\n" +
                    "                // M6 step 828:",
            ) == 1
    }
    check("media webview cancel pending prior pins stand") {
        count("lockDownDispatchWindowFocusChanged(") == 3 &&
            count("lockDownOnWindowFocusChanged(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview cancel pending no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
