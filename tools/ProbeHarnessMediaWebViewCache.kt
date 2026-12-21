package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 649 (M6 step 595)
 * lives in its own file, like sections
 * 332-648. UNVERIFIED-ON-DEVICE.
 *
 * Survey: cache mode / app cache
 * switches, the remainder step 594
 * left. The app-cache switch is gone
 * from the platform stub; cacheMode
 * rode its LOAD_DEFAULT, so an
 * object-owner page's resources could
 * persist in the WebView HTTP cache
 * across faces. lockDownCache now pins
 * LOAD_NO_CACHE on the standing
 * WebView and the new-window
 * transport; script, DOM storage and
 * first-party cookies unchanged.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-CACHE.md.
 */
internal fun mediaWebViewCacheChecks(seed: File) {
    // --- 649. M6, media WebView cache
    // lockdown, step 595
    // (docs/M6-MEDIA-WEBVIEW-CACHE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview cache refused") {
        count("WebSettings.LOAD_NO_CACHE") == 1 &&
            count("LOAD_DEFAULT") == 0 &&
            count("LOAD_CACHE") == 0
    }
    check("media webview cache mode set once") {
        count("settings.cacheMode =") == 1
    }
    check("media webview cache helper defined once") {
        count("private fun lockDownCache(") == 1
    }
    check("media webview cache lockdown both webviews") {
        count("lockDownCache(webView)") == 1 &&
            count("lockDownCache(transport)") == 1
    }
    check("media webview cache lockdown before script") {
        val lock = src.indexOf(
            "lockDownCache(webView)",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview cache only two webviews created") {
        count("WebView(context)") == 2
    }
    check("media webview cache no app cache switch") {
        count("ppCache") == 0
    }
    check("media webview cache script and storage unchanged") {
        count("settings.javaScriptEnabled = true") == 1 &&
            count("settings.domStorageEnabled = true") == 1
    }
}
