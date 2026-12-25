package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 880 (M6 step 826)
 * lives in its own file, like sections
 * 332-879. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset window-focused state.
 * A fresh WebView is not attached to a
 * window and no state is ever restored
 * here, but onWindowFocusChanged was
 * unset anywhere in the media source
 * (0 hits in app/src, tools, docs), so
 * nothing refused a preset
 * window-focused state the wearer never
 * chose; the aggregated-visibility pin
 * (825) only covers aggregated
 * visibility, not window focus.
 * lockDownOnWindowFocusChanged reports
 * false before any page loads on the
 * standing WebView path and the
 * new-window transport path
 * (idempotent).
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-ON-WINDOW-FOCUS-CHANGED.md.
 */
internal fun mediaWebViewOnWindowFocusChangedChecks(
    seed: File,
) {
    // --- 880. M6, media WebView on
    // window focus changed lockdown,
    // step 826
    // (docs/M6-MEDIA-WEBVIEW-ON-WINDOW-FOCUS-CHANGED.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview window focus pinned") {
        count(".onWindowFocusChanged(") == 1 &&
            count("onWindowFocusChanged(") == 1
    }
    check("media webview window focus helper once") {
        count(
            "private fun lockDownOnWindowFocusChanged(",
        ) == 1 &&
            count("lockDownOnWindowFocusChanged(") == 3
    }
    check("media webview window focus both paths") {
        count(
            "lockDownOnWindowFocusChanged(webView)\n" +
                "        // M6 step 827:",
        ) == 1 &&
            count(
                "lockDownOnWindowFocusChanged(transport)\n" +
                    "                // M6 step 827:",
            ) == 1
    }
    check("media webview window focus before script") {
        val lock = src.indexOf(
            "lockDownOnWindowFocusChanged(webView)\n" +
                "        // M6 step 827:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview window focus transport pinned") {
        count(
            "lockDownOnVisibilityAggregated(transport)\n" +
                "                // M6 step 826:",
        ) == 1
    }
    check("media webview window focus after visibility") {
        count(
            "lockDownOnVisibilityAggregated(webView)\n" +
                "        // M6 step 826:",
        ) == 1 &&
            count(
                "lockDownOnVisibilityAggregated(transport)\n" +
                    "                // M6 step 826:",
            ) == 1
    }
    check("media webview window focus prior pins stand") {
        count("lockDownOnVisibilityAggregated(") == 3 &&
            count("lockDownRequestDisallowInterceptTouchEvent(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview window focus no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
