package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 834 (M6 step 780)
 * lives in its own file, like sections
 * 332-833. UNVERIFIED-ON-DEVICE.
 *
 * Survey: file-scheme cookies. They
 * were unset anywhere in the media
 * source, so nothing refused a preset
 * file-scheme cookie behaviour the
 * wearer never chose; the light touch
 * pin (779) and the cookie pins did
 * not cover it. WebSettings setters
 * are otherwise exhausted bar font
 * families/sizes and blockNetworkLoads
 * (Joe's call) and database paths
 * (implementation-managed).
 * lockDownFileSchemeCookies pins it to
 * false (the documented platform
 * default; setAcceptFileSchemeCookies
 * is deprecated since API 21 and file
 * access is already refused) on the
 * standing WebView path and the
 * new-window transport path
 * (app-global, idempotent).
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-FILE-SCHEME-
 * COOKIES.md.
 */
internal fun mediaWebViewFileSchemeCookiesChecks(
    seed: File,
) {
    // --- 834. M6, media WebView file-
    // scheme cookie lockdown, step 780
    // (docs/M6-MEDIA-WEBVIEW-FILE-
    // SCHEME-COOKIES.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview file scheme cookies pinned") {
        count(".setAcceptFileSchemeCookies(") == 1 &&
            count(
                "setAcceptFileSchemeCookies(\n" +
                    "            false,",
            ) == 1
    }
    check("media webview file scheme cookies helper once") {
        count(
            "private fun lockDownFileSchemeCookies(",
        ) == 1 &&
            count("lockDownFileSchemeCookies(") == 3
    }
    check("media webview file scheme cookies both paths") {
        count(
            "lockDownFileSchemeCookies()\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownFileSchemeCookies()\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview file scheme cookies before script") {
        val lock = src.indexOf(
            "lockDownFileSchemeCookies()\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview file scheme cookies transport pinned") {
        count(
            "lockDownLightTouch(transport)\n" +
                "                // M6 step 780:",
        ) == 1
    }
    check("media webview file scheme cookies after light touch") {
        count(
            "lockDownLightTouch(webView)\n" +
                "        // M6 step 780:",
        ) == 1 &&
            count(
                "lockDownLightTouch(transport)\n" +
                    "                // M6 step 780:",
            ) == 1
    }
    check("media webview file scheme cookies prior pins stand") {
        count("lockDownLightTouch(webView)") == 1 &&
            count("lockDownTextSize(webView)") == 1 &&
            count(
                "lockDownLayoutAlgorithm(webView)",
            ) == 1 &&
            count("lockDownDefaultZoom(webView)") == 1 &&
            count("lockDownTextZoom(webView)") == 1 &&
            count("lockDownPluginState(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview file scheme cookies script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
