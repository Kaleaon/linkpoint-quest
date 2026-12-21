package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 650 (M6 step 596)
 * lives in its own file, like sections
 * 332-649. UNVERIFIED-ON-DEVICE.
 *
 * Survey: the Safe Browsing switch,
 * the remainder steps 591-595 left.
 * The onSafeBrowsingHit handler
 * (step 432) only fires while
 * safeBrowsingEnabled is on, and it
 * rode its default, which an
 * app-wide manifest meta-data entry
 * can turn off. lockDownSafeBrowsing
 * now pins it true on the standing
 * WebView and the new-window
 * transport; script, DOM storage and
 * first-party cookies unchanged.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-SAFE-BROWSING.md.
 */
internal fun mediaWebViewSafeBrowsingChecks(seed: File) {
    // --- 650. M6, media WebView Safe
    // Browsing pin, step 596
    // (docs/M6-MEDIA-WEBVIEW-SAFE-BROWSING.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    val manifest = File(
        seed,
        "app/src/main/AndroidManifest.xml",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview safe browsing pinned on") {
        count("settings.safeBrowsingEnabled =") == 1 &&
            src.contains(
                "settings.safeBrowsingEnabled =\n" +
                    "            true",
            )
    }
    check("media webview safe browsing never off") {
        count("safeBrowsingEnabled = false") == 0 &&
            count("EnableSafeBrowsing") == 0 &&
            !manifest.contains("EnableSafeBrowsing")
    }
    check("media webview safe browsing helper defined once") {
        count("private fun lockDownSafeBrowsing(") == 1
    }
    check("media webview safe browsing both webviews") {
        count("lockDownSafeBrowsing(webView)") == 1 &&
            count("lockDownSafeBrowsing(transport)") == 1
    }
    check("media webview safe browsing before script") {
        val lock = src.indexOf(
            "lockDownSafeBrowsing(webView)",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview safe browsing only two webviews") {
        count("WebView(context)") == 2
    }
    check("media webview safe browsing handler stands") {
        count("override fun onSafeBrowsingHit(") == 2
    }
    check("media webview safe browsing script unchanged") {
        count("settings.javaScriptEnabled = true") == 1 &&
            count("settings.domStorageEnabled = true") == 1
    }
}
