package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 660 (M6 step 606)
 * lives in its own file, like sections
 * 332-659. UNVERIFIED-ON-DEVICE.
 *
 * Survey: platform drag-and-drop, the
 * remainder steps 598-605 left. A drag
 * started in the page can carry page
 * content out to other apps, and a drop
 * from outside can inject content into
 * the page. lockDownDragDrop now refuses
 * every drag event on the standing
 * WebView and the new-window transport;
 * taps, drag-scroll, typing and selection
 * unchanged. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-DRAG-DROP.md.
 */
internal fun mediaWebViewDragDropChecks(seed: File) {
    // --- 660. M6, media WebView drag-and-drop
    // lockdown, step 606
    // (docs/M6-MEDIA-WEBVIEW-DRAG-DROP.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview drag drop refused") {
        count("setOnDragListener { _, _ -> false }") == 1
    }
    check("media webview drag never started") {
        count("startDragAndDrop") == 0 &&
            count("startDrag(") == 0 &&
            count("DragEvent") == 0
    }
    check("media webview drag drop helper once") {
        count("private fun lockDownDragDrop(") == 1
    }
    check("media webview drag drop both webviews") {
        count("lockDownDragDrop(webView)") == 1 &&
            count("lockDownDragDrop(transport)") == 1
    }
    check("media webview drag drop before script") {
        val lock = src.indexOf(
            "lockDownDragDrop(webView)",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview drag drop prior pins stand") {
        count("lockDownContextClick(webView)") == 1 &&
            count("lockDownContextClick(transport)") == 1 &&
            count("lockDownLongPress(webView)") == 1
    }
    check("media webview drag drop script unchanged") {
        count("settings.javaScriptEnabled = true") == 1 &&
            count("settings.domStorageEnabled = true") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview drag scroll stands") {
        count("lockDownScrollChrome(webView)") == 1
    }
}
