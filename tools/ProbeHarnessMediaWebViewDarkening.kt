package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 661 (M6 step 607)
 * lives in its own file, like sections
 * 332-660. UNVERIFIED-ON-DEVICE.
 *
 * Survey: platform page darkening, the
 * remainder steps 591-606 left.
 * Algorithmic darkening / force-dark
 * rode its default, so a headset in
 * dark mode could recolor a light
 * media page its owner never asked to
 * darken. lockDownDarkening now pins
 * it off on the standing WebView and
 * the new-window transport; a page
 * that themes itself dark still does.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-DARKENING.md.
 */
internal fun mediaWebViewDarkeningChecks(seed: File) {
    // --- 661. M6, media WebView darkening
    // lockdown, step 607
    // (docs/M6-MEDIA-WEBVIEW-DARKENING.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview darkening refused") {
        count("setAlgorithmicDarkeningAllowed(false)") == 1 &&
            count("WebSettings.FORCE_DARK_OFF") == 1
    }
    check("media webview darkening never forced") {
        count("FORCE_DARK_ON") == 0 &&
            count("FORCE_DARK_AUTO") == 0 &&
            count("setAlgorithmicDarkeningAllowed(true)") == 0
    }
    check("media webview darkening helper once") {
        count("private fun lockDownDarkening(") == 1
    }
    check("media webview darkening both webviews") {
        count("lockDownDarkening(webView)") == 1 &&
            count("lockDownDarkening(transport)") == 1
    }
    check("media webview darkening before script") {
        val lock = src.indexOf(
            "lockDownDarkening(webView)",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview darkening api guard") {
        count("Build.VERSION_CODES.TIRAMISU") == 2
    }
    check("media webview darkening prior pins stand") {
        count("lockDownDragDrop(webView)") == 1 &&
            count("lockDownDragDrop(transport)") == 1 &&
            count("lockDownZoom(webView)") == 1
    }
    check("media webview darkening script unchanged") {
        count("settings.javaScriptEnabled = true") == 1 &&
            count("settings.domStorageEnabled = true") == 1 &&
            count("WebView(context)") == 2
    }
}
