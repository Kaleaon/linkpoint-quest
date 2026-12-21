package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 668 (M6 step 614)
 * lives in its own file, like sections
 * 332-667. UNVERIFIED-ON-DEVICE.
 *
 * Survey: view-level force dark, the
 * remainder step 607 left. That step
 * pinned the WebSettings darkening
 * switches (algorithmic darkening /
 * force dark) off, but the View-level
 * force-dark allowance
 * (isForceDarkAllowed, default allowed)
 * is a separate platform switch that
 * can let the system darken this
 * view's rendering on a headset in
 * dark mode — recoloring a light page
 * its owner never asked to darken, on
 * a face everyone nearby sees.
 * lockDownForceDark now pins it off
 * for the standing WebView and the
 * new-window transport; a page that
 * themes itself dark still does.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-FORCE-DARK.md.
 */
internal fun mediaWebViewForceDarkChecks(seed: File) {
    // --- 668. M6, media WebView force-dark
    // lockdown, step 614
    // (docs/M6-MEDIA-WEBVIEW-FORCE-DARK.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview force dark refused") {
        count(
            "webView.isForceDarkAllowed = false",
        ) == 1
    }
    check("media webview force dark never allowed") {
        count("isForceDarkAllowed = true") == 0
    }
    check("media webview force dark helper once") {
        count("private fun lockDownForceDark(") == 1
    }
    check("media webview force dark both webviews") {
        count("lockDownForceDark(webView)") == 1 &&
            count("lockDownForceDark(transport)") == 1
    }
    check("media webview force dark before script") {
        val lock = src.indexOf(
            "lockDownForceDark(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview force dark transport pinned") {
        count(
            "lockDownForceDark(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview force dark prior pins stand") {
        count("lockDownObscuredTouches(webView)") == 1 &&
            count("lockDownObscuredTouches(transport)") == 1 &&
            count("lockDownDarkening(webView)") == 1 &&
            count("lockDownDarkening(transport)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview force dark settings pin stands") {
        count("setAlgorithmicDarkeningAllowed(false)") == 1 &&
            count("WebSettings.FORCE_DARK_OFF") == 1 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
