package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 879 (M6 step 825)
 * lives in its own file, like sections
 * 332-878. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset aggregated-invisible
 * state. A fresh WebView is visible
 * and no state is ever restored here,
 * but onVisibilityAggregated was unset
 * anywhere in the media source (0 hits
 * in app/src, tools, docs), so nothing
 * refused a preset aggregated-invisible
 * state the wearer never chose; the
 * disallow-intercept pin (824) only
 * covers touch interception, not
 * aggregated visibility.
 * lockDownOnVisibilityAggregated
 * reports true before any page loads
 * on the standing WebView path and the
 * new-window transport path
 * (idempotent).
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-ON-VISIBILITY-AGGREGATED.md.
 */
internal fun mediaWebViewOnVisibilityAggregatedChecks(
    seed: File,
) {
    // --- 879. M6, media WebView on
    // visibility aggregated lockdown,
    // step 825
    // (docs/M6-MEDIA-WEBVIEW-ON-VISIBILITY-AGGREGATED.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview visibility aggregated pinned") {
        count(".onVisibilityAggregated(") == 1 &&
            count("onVisibilityAggregated(") == 1
    }
    check("media webview visibility aggregated helper once") {
        count(
            "private fun lockDownOnVisibilityAggregated(",
        ) == 1 &&
            count("lockDownOnVisibilityAggregated(") == 3
    }
    check("media webview visibility aggregated both paths") {
        count(
            "lockDownOnVisibilityAggregated(webView)\n" +
                "        // M6 step 826:",
        ) == 1 &&
            count(
                "lockDownOnVisibilityAggregated(transport)\n" +
                    "                // M6 step 826:",
            ) == 1
    }
    check("media webview visibility aggregated before script") {
        val lock = src.indexOf(
            "lockDownOnVisibilityAggregated(webView)\n" +
                "        // M6 step 826:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview visibility aggregated transport pinned") {
        count(
            "lockDownRequestDisallowInterceptTouchEvent(transport)\n" +
                "                // M6 step 825:",
        ) == 1
    }
    check("media webview visibility aggregated after disallow") {
        count(
            "lockDownRequestDisallowInterceptTouchEvent(webView)\n" +
                "        // M6 step 825:",
        ) == 1 &&
            count(
                "lockDownRequestDisallowInterceptTouchEvent(transport)\n" +
                    "                // M6 step 825:",
            ) == 1
    }
    check("media webview visibility aggregated prior pins stand") {
        count("lockDownRequestDisallowInterceptTouchEvent(") == 3 &&
            count("lockDownOnHoverChanged(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview visibility aggregated no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
