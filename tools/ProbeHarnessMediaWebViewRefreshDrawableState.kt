package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 859 (M6 step 805)
 * lives in its own file, like sections
 * 332-858. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset drawable state. A
 * fresh WebView has no stale drawable
 * state and no state is ever restored
 * here, but refreshDrawableState was
 * unset anywhere in the media source
 * (0 hits in app/src, tools, docs),
 * so nothing refused a preset
 * drawable state the wearer never
 * chose; the remove all views pin
 * (804) did not cover it.
 * lockDownRefreshDrawableState
 * refreshes it before any page loads
 * on the standing WebView path and
 * the new-window transport path
 * (idempotent). Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-REFRESH-DRAWABLE-STATE.md.
 */
internal fun mediaWebViewRefreshDrawableStateChecks(
    seed: File,
) {
    // --- 859. M6, media WebView refresh
    // drawable state lockdown, step 805
    // (docs/M6-MEDIA-WEBVIEW-REFRESH-DRAWABLE-STATE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview refresh drawable state pinned") {
        count("refreshDrawableState()") == 1 &&
            count("refreshDrawableState(") == 1
    }
    check("media webview refresh drawable state helper once") {
        count(
            "private fun lockDownRefreshDrawableState(",
        ) == 1 &&
            count("lockDownRefreshDrawableState(") == 3
    }
    check("media webview refresh drawable state both paths") {
        count(
            "lockDownRefreshDrawableState(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownRefreshDrawableState(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview refresh drawable state before script") {
        val lock = src.indexOf(
            "lockDownRefreshDrawableState(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview refresh drawable state transport pinned") {
        count(
            "lockDownRemoveAllViews(transport)\n" +
                "                // M6 step 805:",
        ) == 1
    }
    check("media webview refresh drawable state after remove all views") {
        count(
            "lockDownRemoveAllViews(webView)\n" +
                "        // M6 step 805:",
        ) == 1 &&
            count(
                "lockDownRemoveAllViews(transport)\n" +
                    "                // M6 step 805:",
            ) == 1
    }
    check("media webview refresh drawable state prior pins stand") {
        count("lockDownRemoveAllViews(") == 3 &&
            count("lockDownStopNestedScroll(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview refresh drawable state no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
