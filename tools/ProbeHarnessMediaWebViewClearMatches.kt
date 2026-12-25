package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 848 (M6 step 794)
 * lives in its own file, like sections
 * 332-847. UNVERIFIED-ON-DEVICE.
 *
 * Survey: find-in-page match
 * highlights. A fresh WebView has
 * no matches and no state is ever
 * restored here, but clearMatches
 * was unset anywhere in the media
 * source (0 hits in app/src), so
 * nothing refused preset highlights
 * the wearer never chose; the
 * clear focus pin (793) did not
 * cover it. lockDownClearMatches
 * clears them before any page
 * loads on the standing WebView
 * path and the new-window
 * transport path (idempotent);
 * matches a later find produces
 * stand. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-CLEAR-MATCHES.md.
 */
internal fun mediaWebViewClearMatchesChecks(
    seed: File,
) {
    // --- 848. M6, media WebView clear
    // matches lockdown, step 794
    // (docs/M6-MEDIA-WEBVIEW-CLEAR-MATCHES.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview clear matches pinned") {
        count("clearMatches()") == 1 &&
            count("clearMatches(") == 1
    }
    check("media webview clear matches helper once") {
        count(
            "private fun lockDownClearMatches(",
        ) == 1 &&
            count("lockDownClearMatches(") == 3
    }
    check("media webview clear matches both paths") {
        count(
            "lockDownClearMatches(webView)\n" +
                "        // M6 step 795:",
        ) == 1 &&
            count(
                "lockDownClearMatches(transport)\n" +
                    "                // M6 step 795:",
            ) == 1
    }
    check("media webview clear matches before script") {
        val lock = src.indexOf(
            "lockDownClearMatches(webView)\n" +
                "        // M6 step 795:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview clear matches transport pinned") {
        count(
            "lockDownClearFocus(transport)\n" +
                "                // M6 step 794:",
        ) == 1
    }
    check("media webview clear matches after clear focus") {
        count(
            "lockDownClearFocus(webView)\n" +
                "        // M6 step 794:",
        ) == 1 &&
            count(
                "lockDownClearFocus(transport)\n" +
                    "                // M6 step 794:",
            ) == 1
    }
    check("media webview clear matches prior pins stand") {
        count("lockDownClearFocus(") == 3 &&
            count("lockDownClearView(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview clear matches later find stands") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
