package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 807 (M6 step 753)
 * lives in its own file, like sections
 * 332-806. UNVERIFIED-ON-DEVICE.
 *
 * Survey: initial scale. It was unset
 * anywhere in the media source, so
 * nothing refused a preset page scale
 * wearer never chose; the zoom pin
 * covered only the zoom controls, and
 * the layout animation listener pin
 * (752) did not cover it.
 * lockDownInitialScale pins it to zero
 * (the platform default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-INITIAL-SCALE.md.
 */
internal fun mediaWebViewInitialScaleChecks(seed: File) {
    // --- 807. M6, media WebView initial
    // scale lockdown, step 753
    // (docs/M6-MEDIA-WEBVIEW-INITIAL-SCALE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview initial scale pinned") {
        count("setInitialScale") == 1 &&
            count("webView.setInitialScale(0)") == 1
    }
    check("media webview initial scale helper once") {
        count("private fun lockDownInitialScale(") == 1 &&
            count("lockDownInitialScale") == 3
    }
    check("media webview initial scale both webviews") {
        count("lockDownInitialScale(webView)") == 1 &&
            count("lockDownInitialScale(transport)") == 1
    }
    check("media webview initial scale before script") {
        val lock = src.indexOf(
            "lockDownInitialScale(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview initial scale transport pinned") {
        count(
            "lockDownInitialScale(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview initial scale after layout animation listener") {
        count(
            "lockDownLayoutAnimationListener(webView)\n" +
                "        // M6 step 753:",
        ) == 1 &&
            count(
                "lockDownLayoutAnimationListener(transport)\n" +
                    "                // M6 step 753:",
            ) == 1
    }
    check("media webview initial scale prior pins stand") {
        count("lockDownLayoutAnimationListener(webView)") == 1 &&
            count("lockDownPreferKeepClearRects(webView)") == 1 &&
            count("lockDownAnimationMatrix(webView)") == 1 &&
            count("lockDownOnHierarchyChangeListener(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview initial scale script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
