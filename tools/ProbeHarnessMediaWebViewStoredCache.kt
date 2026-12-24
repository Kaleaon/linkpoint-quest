package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 844 (M6 step 790)
 * lives in its own file, like sections
 * 332-843. UNVERIFIED-ON-DEVICE.
 *
 * Survey: stored WebView cache.
 * Page and service-worker cache
 * modes are already LOAD_NO_CACHE,
 * but the adjacent stored cache
 * was unset anywhere in the media
 * source (0 hits for clearCache),
 * so nothing refused preset
 * stored cached responses the
 * wearer never chose to keep;
 * the SSL preferences pin (789)
 * did not cover it.
 * lockDownStoredCache clears it
 * (disk files included) on the
 * standing WebView path and the
 * new-window transport path
 * (idempotent). Cookies and DOM
 * storage untouched: cookie
 * removal and WebStorage
 * deleteAllData rejected, they
 * would break media sessions.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-STORED-CACHE.md.
 */
internal fun mediaWebViewStoredCacheChecks(
    seed: File,
) {
    // --- 844. M6, media WebView stored
    // cache lockdown, step 790
    // (docs/M6-MEDIA-WEBVIEW-STORED-CACHE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview stored cache pinned") {
        count("clearCache(true)") == 1 &&
            count("clearCache(") == 1
    }
    check("media webview stored cache helper once") {
        count(
            "private fun lockDownStoredCache(",
        ) == 1 &&
            count("lockDownStoredCache(") == 3
    }
    check("media webview stored cache both paths") {
        count(
            "lockDownStoredCache(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownStoredCache(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview stored cache before script") {
        val lock = src.indexOf(
            "lockDownStoredCache(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview stored cache transport pinned") {
        count(
            "lockDownSslPreferences(transport)\n" +
                "                // M6 step 790:",
        ) == 1
    }
    check("media webview stored cache after ssl") {
        count(
            "lockDownSslPreferences(webView)\n" +
                "        // M6 step 790:",
        ) == 1 &&
            count(
                "lockDownSslPreferences(transport)\n" +
                    "                // M6 step 790:",
            ) == 1
    }
    check("media webview stored cache prior pins stand") {
        count("lockDownSslPreferences(") == 3 &&
            count("lockDownGeolocationPermissions()") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview stored cache sessions stand") {
        count("WebSettings.LOAD_NO_CACHE") == 2 &&
            count("removeAllCookies") == 0 &&
            count("removeSessionCookies") == 0 &&
            count("deleteAllData") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
