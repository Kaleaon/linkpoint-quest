package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 826 (M6 step 772)
 * lives in its own file, like sections
 * 332-825. UNVERIFIED-ON-DEVICE.
 *
 * Survey: smooth transition. It was unset
 * anywhere in the media source, so
 * nothing refused a preset smooth-
 * transition behaviour the wearer never
 * chose; the render priority pin (771)
 * and the transition pins did not cover
 * it. lockDownEnableSmoothTransition
 * pins it off (the platform default) on
 * the standing WebView and the
 * new-window transport. Shell-owned,
 * no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-ENABLE-SMOOTH-TRANSITION.md.
 */
internal fun mediaWebViewEnableSmoothTransitionChecks(
    seed: File,
) {
    // --- 826. M6, media WebView
    // smooth transition lockdown, step 772
    // (docs/M6-MEDIA-WEBVIEW-ENABLE-SMOOTH-TRANSITION.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview smooth transition pinned") {
        count(".setEnableSmoothTransition(false)") == 1
    }
    check("media webview smooth transition helper once") {
        count(
            "private fun lockDownEnableSmoothTransition(",
        ) == 1 &&
            count("lockDownEnableSmoothTransition(") == 3
    }
    check("media webview smooth transition both webviews") {
        count("lockDownEnableSmoothTransition(webView)") == 1 &&
            count(
                "lockDownEnableSmoothTransition(transport)",
            ) == 1
    }
    check("media webview smooth transition before script") {
        val lock = src.indexOf(
            "lockDownEnableSmoothTransition(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview smooth transition transport pinned") {
        count(
            "lockDownEnableSmoothTransition(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview smooth transition after render priority") {
        count(
            "lockDownRenderPriority" +
                "(webView)\n" +
                "        // M6 step 772:",
        ) == 1 &&
            count(
                "lockDownRenderPriority" +
                    "(transport)\n" +
                    "                // M6 step 772:",
            ) == 1
    }
    check("media webview smooth transition prior pins stand") {
        count(
            "lockDownRenderPriority(webView)",
        ) == 1 &&
            count("lockDownUserAgentString" +
                "(webView)") == 1 &&
            count("lockDownAllowUniversalAccessFromFileURLs(webView)") == 1 &&
            count(
                "lockDownOffscreenPreRaster(webView)",
            ) == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview smooth transition script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
