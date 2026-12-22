package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 690 (M6 step 636)
 * lives in its own file, like sections
 * 332-689. UNVERIFIED-ON-DEVICE.
 *
 * Survey: touchscreen focus blocking.
 * A theme or platform style setting
 * touchscreenBlocksFocus would block
 * focus for the WebView and its
 * descendants in touchscreen mode, so
 * a laser tap on a page field could
 * never land focus there and the VR
 * keyboard would type nowhere.
 * lockDownTouchscreenBlocksFocus
 * refuses it on the standing WebView
 * and the new-window transport; taps,
 * drag-scroll and typing work as
 * before. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-TOUCHSCREEN-BLOCKS-FOCUS.md.
 */
internal fun mediaWebViewTouchscreenBlocksFocusChecks(seed: File) {
    // --- 690. M6, media WebView
    // touchscreen focus-blocking
    // lockdown, step 636
    // (docs/M6-MEDIA-WEBVIEW-TOUCHSCREEN-BLOCKS-FOCUS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview touchscreen blocks focus pinned") {
        count(
            "webView.setTouchscreenBlocksFocus(false)",
        ) == 1
    }
    check("media webview touchscreen blocks focus helper once") {
        count(
            "private fun lockDownTouchscreenBlocksFocus(",
        ) == 1 &&
            count("TouchscreenBlocksFocus") == 4
    }
    check("media webview touchscreen blocks focus both webviews") {
        count("lockDownTouchscreenBlocksFocus(webView)") == 1 &&
            count("lockDownTouchscreenBlocksFocus(transport)") == 1
    }
    check("media webview touchscreen blocks focus before script") {
        val lock = src.indexOf(
            "lockDownTouchscreenBlocksFocus(webView)\n" +
                "        // M6 step 637:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview touchscreen blocks focus transport pinned") {
        count(
            "lockDownTouchscreenBlocksFocus(transport)\n" +
                "                // M6 step 637:",
        ) == 1
    }
    check("media webview touchscreen blocks focus after splitting") {
        count(
            "lockDownMotionEventSplitting(webView)\n" +
                "        // M6 step 636:",
        ) == 1 &&
            count(
                "lockDownMotionEventSplitting(transport)\n" +
                    "                // M6 step 636:",
            ) == 1
    }
    check("media webview touchscreen blocks focus prior pins stand") {
        count("lockDownMotionEventSplitting(webView)") == 1 &&
            count("lockDownMotionEventSplitting(transport)") == 1 &&
            count("lockDownLayoutTransition(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview touchscreen blocks focus script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
