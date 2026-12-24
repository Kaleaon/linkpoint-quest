package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 804 (M6 step 750)
 * lives in its own file, like sections
 * 332-803. UNVERIFIED-ON-DEVICE.
 *
 * Survey: animation matrix. It was
 * unset anywhere in the media source,
 * so nothing refused a matrix
 * transforming the container wearer
 * never chose; the hierarchy change
 * listener pin (749) and the
 * transition-alpha pin (748) did not
 * cover it. lockDownAnimationMatrix
 * pins it to none (the platform
 * default) on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-ANIMATION-MATRIX.md.
 */
internal fun mediaWebViewAnimationMatrixChecks(seed: File) {
    // --- 804. M6, media WebView
    // animation-matrix lockdown,
    // step 750
    // (docs/M6-MEDIA-WEBVIEW-ANIMATION-MATRIX.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview animation matrix pinned") {
        count("setAnimationMatrix") == 1 &&
            count("webView.setAnimationMatrix(null)") == 1
    }
    check("media webview animation matrix helper once") {
        count(
            "private fun lockDownAnimationMatrix(",
        ) == 1 &&
            count("lockDownAnimationMatrix") == 3
    }
    check("media webview animation matrix both webviews") {
        count("lockDownAnimationMatrix(webView)") == 1 &&
            count("lockDownAnimationMatrix(transport)") == 1
    }
    check("media webview animation matrix before script") {
        val lock = src.indexOf(
            "lockDownAnimationMatrix(webView)\n" +
                "        // M6 step 751:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview animation matrix transport pinned") {
        count(
            "lockDownAnimationMatrix(transport)\n" +
                "                // M6 step 751:",
        ) == 1
    }
    check("media webview animation matrix after hierarchy listener") {
        count(
            "lockDownOnHierarchyChangeListener(webView)\n" +
                "        // M6 step 750:",
        ) == 1 &&
            count(
                "lockDownOnHierarchyChangeListener(transport)\n" +
                    "                // M6 step 750:",
            ) == 1
    }
    check("media webview animation matrix prior pins stand") {
        count("lockDownOnHierarchyChangeListener(webView)") == 1 &&
            count("lockDownTransitionAlpha(webView)") == 1 &&
            count("lockDownRenderEffect(webView)") == 1 &&
            count("lockDownMapTrackballToArrowKeys(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview animation matrix script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
