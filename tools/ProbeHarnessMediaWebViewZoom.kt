package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 651 (M6 step 597)
 * lives in its own file, like sections
 * 332-650. UNVERIFIED-ON-DEVICE.
 *
 * Survey: page zoom, the remainder
 * steps 591-596 left. setSupportZoom
 * defaults on, so a synthesised
 * double-tap could zoom the face page
 * and shift laser clicks off target.
 * lockDownZoom now pins zoom and its
 * controls off on the standing
 * WebView and the new-window
 * transport; script, DOM storage and
 * first-party cookies unchanged.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-ZOOM.md.
 */
internal fun mediaWebViewZoomChecks(seed: File) {
    // --- 651. M6, media WebView zoom
    // lockdown, step 597
    // (docs/M6-MEDIA-WEBVIEW-ZOOM.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview zoom support off") {
        count("settings.setSupportZoom(false)") == 1 &&
            count("setSupportZoom(true)") == 0
    }
    check("media webview zoom controls off") {
        count("settings.builtInZoomControls = false") == 1 &&
            count("settings.displayZoomControls = false") == 1 &&
            count("builtInZoomControls = true") == 0 &&
            count("displayZoomControls = true") == 0
    }
    check("media webview zoom helper defined once") {
        count("private fun lockDownZoom(") == 1
    }
    check("media webview zoom both webviews") {
        count("lockDownZoom(webView)") == 1 &&
            count("lockDownZoom(transport)") == 1
    }
    check("media webview zoom before script") {
        val lock = src.indexOf(
            "lockDownZoom(webView)",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview zoom only two webviews") {
        count("WebView(context)") == 2
    }
    check("media webview zoom viewport stands") {
        count("settings.loadWithOverviewMode = true") == 1 &&
            count("settings.useWideViewPort = true") == 1
    }
    check("media webview zoom script unchanged") {
        count("settings.javaScriptEnabled = true") == 1 &&
            count("settings.domStorageEnabled = true") == 1
    }
}
