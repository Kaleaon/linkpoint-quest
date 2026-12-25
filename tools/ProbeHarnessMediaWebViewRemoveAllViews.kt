package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 858 (M6 step 804)
 * lives in its own file, like sections
 * 332-857. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset child views. A
 * fresh WebView has no child views
 * and no state is ever restored
 * here, but removeAllViews was unset
 * anywhere in the media source (0 hits
 * in app/src and tools; docs mention
 * it only as a surveyed alternative),
 * so nothing refused a preset child
 * view the wearer never chose; the
 * stop nested scroll pin (803) did
 * not cover it. lockDownRemoveAllViews
 * removes them before any page loads on
 * the standing WebView path and the
 * new-window transport path
 * (idempotent). Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-REMOVE-ALL-VIEWS.md.
 */
internal fun mediaWebViewRemoveAllViewsChecks(
    seed: File,
) {
    // --- 858. M6, media WebView remove
    // all views lockdown, step 804
    // (docs/M6-MEDIA-WEBVIEW-REMOVE-ALL-VIEWS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview remove all views pinned") {
        count("removeAllViews()") == 1 &&
            count("removeAllViews(") == 1
    }
    check("media webview remove all views helper once") {
        count(
            "private fun lockDownRemoveAllViews(",
        ) == 1 &&
            count("lockDownRemoveAllViews(") == 3
    }
    check("media webview remove all views both paths") {
        count(
            "lockDownRemoveAllViews(webView)\n" +
                "        // M6 step 805:",
        ) == 1 &&
            count(
                "lockDownRemoveAllViews(transport)\n" +
                    "                // M6 step 805:",
            ) == 1
    }
    check("media webview remove all views before script") {
        val lock = src.indexOf(
            "lockDownRemoveAllViews(webView)\n" +
                "        // M6 step 805:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview remove all views transport pinned") {
        count(
            "lockDownStopNestedScroll(transport)\n" +
                "                // M6 step 804:",
        ) == 1
    }
    check("media webview remove all views after stop nested scroll") {
        count(
            "lockDownStopNestedScroll(webView)\n" +
                "        // M6 step 804:",
        ) == 1 &&
            count(
                "lockDownStopNestedScroll(transport)\n" +
                    "                // M6 step 804:",
            ) == 1
    }
    check("media webview remove all views prior pins stand") {
        count("lockDownStopNestedScroll(") == 3 &&
            count("lockDownJumpDrawables(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview remove all views no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
