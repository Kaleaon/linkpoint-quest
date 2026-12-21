package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 645 (M6 step 591)
 * lives in its own file, like sections
 * 332-644. UNVERIFIED-ON-DEVICE.
 *
 * Survey: page subresource loads, the
 * remainder step 590 left. Entry URLs
 * refuse file:/content: and navigation
 * refuses non-http(s), but the standing
 * media WebView never turned off the
 * platform's file/content access
 * defaults, so a standing http(s)/data:
 * page's subresources could still reach
 * local files and content providers.
 * lockDownLocalAccess now disables file
 * access, content access, and both
 * file-URL origin relaxations on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-LOCAL-ACCESS.md.
 */
internal fun mediaWebViewLocalAccessChecks(seed: File) {
    // --- 645. M6, media WebView local
    // access lockdown, step 591
    // (docs/M6-MEDIA-WEBVIEW-LOCAL-ACCESS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview file access off") {
        count("settings.allowFileAccess = false") == 1 &&
            count("allowFileAccess = true") == 0
    }
    check("media webview content access off") {
        count("settings.allowContentAccess = false") == 1 &&
            count("allowContentAccess = true") == 0
    }
    check("media webview file url origin access off") {
        count("allowFileAccessFromFileURLs") == 1 &&
            count("allowUniversalAccessFromFileURLs") == 1 &&
            "allowFileAccessFromFileURLs =\n            false" in src &&
            ".allowUniversalAccessFromFileURLs = false" in src
    }
    check("media webview lockdown helper defined once") {
        count("private fun lockDownLocalAccess(") == 1
    }
    check("media webview lockdown on standing and transport") {
        count("lockDownLocalAccess(webView)") == 1 &&
            count("lockDownLocalAccess(transport)") == 1
    }
    check("media webview lockdown before script enabled") {
        val lock = src.indexOf("lockDownLocalAccess(webView)")
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview only two webviews created") {
        count("WebView(context)") == 2
    }
    check("media webview script and dom storage unchanged") {
        count("settings.javaScriptEnabled = true") == 1 &&
            count("settings.domStorageEnabled = true") == 1
    }
}
