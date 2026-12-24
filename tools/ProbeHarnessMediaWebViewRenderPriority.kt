package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 825 (M6 step 771)
 * lives in its own file, like sections
 * 332-824. UNVERIFIED-ON-DEVICE.
 *
 * Survey: render priority. It was unset
 * anywhere in the media source, so
 * nothing refused a preset rendering
 * priority the wearer never chose; the
 * user-agent string pin (770) and the
 * rendering pins did not cover it.
 * lockDownRenderPriority pins it to
 * NORMAL (the platform default) on
 * the standing WebView and the
 * new-window transport. Shell-owned,
 * no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-RENDER-PRIORITY.md.
 */
internal fun mediaWebViewRenderPriorityChecks(
    seed: File,
) {
    // --- 825. M6, media WebView
    // render priority lockdown, step 771
    // (docs/M6-MEDIA-WEBVIEW-RENDER-PRIORITY.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview render priority pinned") {
        count("WebSettings.RenderPriority.NORMAL") == 1 &&
            count(".setRenderPriority(") == 1
    }
    check("media webview render priority helper once") {
        count(
            "private fun lockDownRenderPriority(",
        ) == 1 &&
            count("lockDownRenderPriority(") == 3
    }
    check("media webview render priority both webviews") {
        count("lockDownRenderPriority(webView)") == 1 &&
            count(
                "lockDownRenderPriority(transport)",
            ) == 1
    }
    check("media webview render priority before script") {
        val lock = src.indexOf(
            "lockDownRenderPriority(webView)\n" +
                "        // M6 step 772:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview render priority transport pinned") {
        count(
            "lockDownRenderPriority(transport)\n" +
                "                // M6 step 772:",
        ) == 1
    }
    check("media webview render priority after user agent") {
        count(
            "lockDownUserAgentString" +
                "(webView)\n" +
                "        // M6 step 771:",
        ) == 1 &&
            count(
                "lockDownUserAgentString" +
                    "(transport)\n" +
                    "                // M6 step 771:",
            ) == 1
    }
    check("media webview render priority prior pins stand") {
        count(
            "lockDownUserAgentString(webView)",
        ) == 1 &&
            count("lockDownAllowUniversalAccessFromFileURLs" +
                "(webView)") == 1 &&
            count("lockDownBlockNetworkImage(webView)") == 1 &&
            count(
                "lockDownLoadsImagesAutomatically(webView)",
            ) == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview render priority script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
