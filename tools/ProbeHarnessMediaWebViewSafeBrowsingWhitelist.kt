package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 838 (M6 step 784)
 * lives in its own file, like sections
 * 332-837. UNVERIFIED-ON-DEVICE.
 *
 * Survey: safe browsing whitelist. It
 * was unset anywhere in the media
 * source (0 hits for
 * setSafeBrowsingWhitelist), so nothing
 * refused a preset list of hosts
 * exempt from safe browsing the
 * wearer never chose; the background
 * colour pin (783) and the safe
 * browsing enabled pin did not cover
 * whitelist exemptions.
 * lockDownSafeBrowsingWhitelist pins
 * it empty (the platform default) on
 * the standing WebView path and the
 * new-window transport path
 * (app-global, idempotent).
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-SAFE-BROWSING-WHITELIST.md.
 */
internal fun mediaWebViewSafeBrowsingWhitelistChecks(
    seed: File,
) {
    // --- 838. M6, media WebView safe
    // browsing whitelist lockdown,
    // step 784
    // (docs/M6-MEDIA-WEBVIEW-SAFE-
    // BROWSING-WHITELIST.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview safe browsing whitelist pinned") {
        count(".setSafeBrowsingWhitelist(") == 1 &&
            count(
                "setSafeBrowsingWhitelist(\n" +
                    "            emptyList(),",
            ) == 1
    }
    check("media webview safe browsing whitelist helper once") {
        count(
            "private fun lockDownSafeBrowsingWhitelist(",
        ) == 1 &&
            count("lockDownSafeBrowsingWhitelist()") == 3
    }
    check("media webview safe browsing whitelist both paths") {
        count(
            "lockDownSafeBrowsingWhitelist()\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownSafeBrowsingWhitelist()\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview safe browsing whitelist before script") {
        val lock = src.indexOf(
            "lockDownSafeBrowsingWhitelist()\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview safe browsing whitelist transport pinned") {
        count(
            "lockDownBackgroundColor(transport)\n" +
                "                // M6 step 784:",
        ) == 1
    }
    check("media webview safe browsing whitelist after background color") {
        count(
            "lockDownBackgroundColor(webView)\n" +
                "        // M6 step 784:",
        ) == 1 &&
            count(
                "lockDownBackgroundColor(transport)\n" +
                    "                // M6 step 784:",
            ) == 1
    }
    check("media webview safe browsing whitelist prior pins stand") {
        count("lockDownBackgroundColor(") == 3 &&
            count("lockDownPaddingRelative(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview safe browsing whitelist script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
