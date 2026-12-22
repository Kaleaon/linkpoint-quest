package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 691 (M6 step 637)
 * lives in its own file, like sections
 * 332-690. UNVERIFIED-ON-DEVICE.
 *
 * Survey: descendant focusability.
 * A theme or platform style setting
 * descendantFocusability to
 * blocksDescendants would keep the
 * WebView's descendants from ever
 * taking focus, so a laser tap on a
 * page field could never land focus
 * there and the VR keyboard would
 * type nowhere. lockDownDescendant-
 * Focusability pins the platform
 * default (FOCUS_BEFORE_DESCENDANTS,
 * preserving existing focus order)
 * on the standing WebView and the
 * new-window transport; taps,
 * drag-scroll and typing work as
 * before. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-DESCENDANT-FOCUSABILITY.md.
 */
internal fun mediaWebViewDescendantFocusabilityChecks(seed: File) {
    // --- 691. M6, media WebView
    // descendant-focusability lockdown,
    // step 637
    // (docs/M6-MEDIA-WEBVIEW-DESCENDANT-FOCUSABILITY.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview descendant focusability pinned") {
        count(
            "webView.descendantFocusability =\n" +
                "            ViewGroup.FOCUS_BEFORE_DESCENDANTS",
        ) == 1
    }
    check("media webview descendant focusability helper once") {
        count(
            "private fun lockDownDescendantFocusability(",
        ) == 1 &&
            count("DescendantFocusability") == 3 &&
            count("import android.view.ViewGroup") == 1
    }
    check("media webview descendant focusability both webviews") {
        count("lockDownDescendantFocusability(webView)") == 1 &&
            count("lockDownDescendantFocusability(transport)") == 1
    }
    check("media webview descendant focusability before script") {
        val lock = src.indexOf(
            "lockDownDescendantFocusability(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview descendant focusability transport pinned") {
        count(
            "lockDownDescendantFocusability(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview descendant focusability after touchscreen") {
        count(
            "lockDownTouchscreenBlocksFocus(webView)\n" +
                "        // M6 step 637:",
        ) == 1 &&
            count(
                "lockDownTouchscreenBlocksFocus(transport)\n" +
                    "                // M6 step 637:",
            ) == 1
    }
    check("media webview descendant focusability prior pins stand") {
        count("lockDownTouchscreenBlocksFocus(webView)") == 1 &&
            count("lockDownTouchscreenBlocksFocus(transport)") == 1 &&
            count("lockDownMotionEventSplitting(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview descendant focusability script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
