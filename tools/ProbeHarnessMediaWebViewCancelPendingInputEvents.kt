package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 851 (M6 step 797)
 * lives in its own file, like sections
 * 332-850. UNVERIFIED-ON-DEVICE.
 *
 * Survey: pending input events. A
 * fresh WebView has no input events
 * pending and no state is ever
 * restored here, but
 * cancelPendingInputEvents was unset
 * anywhere in the media source
 * (0 hits in app/src, tools, docs),
 * so nothing refused preset pending
 * input the wearer never chose; the
 * cancel drag-and-drop pin (796) did
 * not cover pending input events.
 * lockDownCancelPendingInputEvents
 * cancels them before any page
 * loads on the standing WebView
 * path and the new-window
 * transport path (idempotent).
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-CANCEL-PENDING-INPUT-EVENTS.md.
 */
internal fun mediaWebViewCancelPendingInputEventsChecks(
    seed: File,
) {
    // --- 851. M6, media WebView cancel
    // pending input events lockdown,
    // step 797
    // (docs/M6-MEDIA-WEBVIEW-CANCEL-PENDING-INPUT-EVENTS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview cancel pending input pinned") {
        count("cancelPendingInputEvents()") == 1 &&
            count("cancelPendingInputEvents(") == 1
    }
    check("media webview cancel pending input helper once") {
        count(
            "private fun lockDownCancelPendingInputEvents(",
        ) == 1 &&
            count("lockDownCancelPendingInputEvents(") == 3
    }
    check("media webview cancel pending input both paths") {
        count(
            "lockDownCancelPendingInputEvents(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownCancelPendingInputEvents(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview cancel pending input before script") {
        val lock = src.indexOf(
            "lockDownCancelPendingInputEvents(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview cancel pending input transport pinned") {
        count(
            "lockDownCancelDragAndDrop(transport)\n" +
                "                // M6 step 797:",
        ) == 1
    }
    check("media webview cancel pending input after cancel drag") {
        count(
            "lockDownCancelDragAndDrop(webView)\n" +
                "        // M6 step 797:",
        ) == 1 &&
            count(
                "lockDownCancelDragAndDrop(transport)\n" +
                    "                // M6 step 797:",
            ) == 1
    }
    check("media webview cancel pending input prior pins stand") {
        count("lockDownCancelDragAndDrop(") == 3 &&
            count("lockDownCancelLongPress(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview cancel pending input no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
