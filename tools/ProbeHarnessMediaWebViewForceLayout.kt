package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 860 (M6 step 806)
 * lives in its own file, like sections
 * 332-859. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset layout state. A
 * fresh WebView has no forced layout
 * need and no state is ever restored
 * here, but forceLayout was
 * unset anywhere in the media source
 * (0 hits in app/src, tools, docs),
 * so nothing refused a preset
 * layout state the wearer never
 * chose; the refresh drawable state pin
 * (805) did not cover it.
 * lockDownForceLayout
 * forces it before any page loads
 * on the standing WebView path and
 * the new-window transport path
 * (idempotent). Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-FORCE-LAYOUT.md.
 */
internal fun mediaWebViewForceLayoutChecks(
    seed: File,
) {
    // --- 860. M6, media WebView force
    // layout lockdown, step 806
    // (docs/M6-MEDIA-WEBVIEW-FORCE-LAYOUT.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview force layout pinned") {
        count("forceLayout()") == 1 &&
            count("forceLayout(") == 1
    }
    check("media webview force layout helper once") {
        count(
            "private fun lockDownForceLayout(",
        ) == 1 &&
            count("lockDownForceLayout(") == 3
    }
    check("media webview force layout both paths") {
        count(
            "lockDownForceLayout(webView)\n" +
                "        // M6 step 807:",
        ) == 1 &&
            count(
                "lockDownForceLayout(transport)\n" +
                    "                // M6 step 807:",
            ) == 1
    }
    check("media webview force layout before script") {
        val lock = src.indexOf(
            "lockDownForceLayout(webView)\n" +
                "        // M6 step 807:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview force layout transport pinned") {
        count(
            "lockDownRefreshDrawableState(transport)\n" +
                "                // M6 step 806:",
        ) == 1
    }
    check("media webview force layout after refresh drawable state") {
        count(
            "lockDownRefreshDrawableState(webView)\n" +
                "        // M6 step 806:",
        ) == 1 &&
            count(
                "lockDownRefreshDrawableState(transport)\n" +
                    "                // M6 step 806:",
            ) == 1
    }
    check("media webview force layout prior pins stand") {
        count("lockDownRefreshDrawableState(") == 3 &&
            count("lockDownRemoveAllViews(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview force layout no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
