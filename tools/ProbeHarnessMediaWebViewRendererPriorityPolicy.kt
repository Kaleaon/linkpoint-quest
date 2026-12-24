package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 812 (M6 step 758)
 * lives in its own file, like sections
 * 332-811. UNVERIFIED-ON-DEVICE.
 *
 * Survey: renderer priority policy. It
 * was unset anywhere in the media
 * source, so nothing refused a preset
 * renderer priority the wearer never
 * chose; the network availability pin
 * (757) did not cover it.
 * lockDownRendererPriorityPolicy pins
 * it to important, not waived when
 * hidden (the platform default) on
 * the standing WebView and the
 * new-window transport. Shell-owned,
 * no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-RENDERER-PRIORITY-POLICY.md.
 */
internal fun mediaWebViewRendererPriorityPolicyChecks(seed: File) {
    // --- 812. M6, media WebView
    // renderer priority policy lockdown,
    // step 758
    // (docs/M6-MEDIA-WEBVIEW-RENDERER-PRIORITY-POLICY.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview renderer priority policy pinned") {
        count("setRendererPriorityPolicy(") == 1 &&
            count("WebView.RENDERER_PRIORITY_IMPORTANT") == 1
    }
    check("media webview renderer priority policy helper once") {
        count("private fun lockDownRendererPriorityPolicy(") == 1 &&
            count("lockDownRendererPriorityPolicy(") == 3
    }
    check("media webview renderer priority policy both webviews") {
        count("lockDownRendererPriorityPolicy(webView)") == 1 &&
            count("lockDownRendererPriorityPolicy(transport)") == 1
    }
    check("media webview renderer priority policy before script") {
        val lock = src.indexOf(
            "lockDownRendererPriorityPolicy(webView)\n" +
                "        // M6 step 759:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview renderer priority policy transport pinned") {
        count(
            "lockDownRendererPriorityPolicy(transport)\n" +
                "                // M6 step 759:",
        ) == 1
    }
    check("media webview renderer priority policy after network available") {
        count(
            "lockDownNetworkAvailable(webView)\n" +
                "        // M6 step 758:",
        ) == 1 &&
            count(
                "lockDownNetworkAvailable(transport)\n" +
                    "                // M6 step 758:",
            ) == 1
    }
    check("media webview renderer priority policy prior pins stand") {
        count("lockDownNetworkAvailable(webView)") == 1 &&
            count("lockDownLayerPaint(webView)") == 1 &&
            count("lockDownAnimation(webView)") == 1 &&
            count("lockDownCertificate(webView)") == 1 &&
            count("lockDownInitialScale(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview renderer priority policy script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
