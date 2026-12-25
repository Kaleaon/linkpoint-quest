package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 850 (M6 step 796)
 * lives in its own file, like sections
 * 332-849. UNVERIFIED-ON-DEVICE.
 *
 * Survey: pending drag-and-drop. A
 * fresh WebView has no drag pending
 * and no state is ever restored
 * here, but cancelDragAndDrop was
 * unset anywhere in the media
 * source (0 hits in app/src, tools,
 * docs), so nothing refused a
 * preset pending drag the wearer
 * never chose; the drag-drop pin
 * (606) refuses drops and the
 * cancel long-press pin (795) did
 * not cover a pending drag.
 * lockDownCancelDragAndDrop
 * cancels it before any page
 * loads on the standing WebView
 * path and the new-window
 * transport path (idempotent).
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-CANCEL-DRAG-AND-DROP.md.
 */
internal fun mediaWebViewCancelDragAndDropChecks(
    seed: File,
) {
    // --- 850. M6, media WebView cancel
    // drag-and-drop lockdown, step 796
    // (docs/M6-MEDIA-WEBVIEW-CANCEL-DRAG-AND-DROP.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview cancel drag and drop pinned") {
        count("cancelDragAndDrop()") == 1 &&
            count("cancelDragAndDrop(") == 1
    }
    check("media webview cancel drag and drop helper once") {
        count(
            "private fun lockDownCancelDragAndDrop(",
        ) == 1 &&
            count("lockDownCancelDragAndDrop(") == 3
    }
    check("media webview cancel drag and drop both paths") {
        count(
            "lockDownCancelDragAndDrop(webView)\n" +
                "        // M6 step 797:",
        ) == 1 &&
            count(
                "lockDownCancelDragAndDrop(transport)\n" +
                    "                // M6 step 797:",
            ) == 1
    }
    check("media webview cancel drag and drop before script") {
        val lock = src.indexOf(
            "lockDownCancelDragAndDrop(webView)\n" +
                "        // M6 step 797:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview cancel drag and drop transport pinned") {
        count(
            "lockDownCancelLongPress(transport)\n" +
                "                // M6 step 796:",
        ) == 1
    }
    check("media webview cancel drag and drop after cancel long press") {
        count(
            "lockDownCancelLongPress(webView)\n" +
                "        // M6 step 796:",
        ) == 1 &&
            count(
                "lockDownCancelLongPress(transport)\n" +
                    "                // M6 step 796:",
            ) == 1
    }
    check("media webview cancel drag and drop prior pins stand") {
        count("lockDownCancelLongPress(") == 3 &&
            count("lockDownDragDrop(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview cancel drag and drop drops still refused") {
        count("setOnDragListener { _, _ -> false }") == 1 &&
            count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
