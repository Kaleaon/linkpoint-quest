package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 741 (M6 step 687)
 * lives in its own file, like sections
 * 332-740. UNVERIFIED-ON-DEVICE.
 *
 * Survey: outline provider. It was
 * unset anywhere in the media source,
 * so a theme or platform style could
 * supply a custom outline shaping the
 * container's shadow and clip the
 * wearer never chose; the shadow-color
 * pins (685-686) did not cover it.
 * lockDownOutlineProvider pins it to
 * the background provider, the platform
 * default, on the standing WebView and
 * the new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-OUTLINE-PROVIDER.md.
 */
internal fun mediaWebViewOutlineProviderChecks(seed: File) {
    // --- 741. M6, media WebView outline
    // provider lockdown, step 687
    // (docs/M6-MEDIA-WEBVIEW-OUTLINE-PROVIDER.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview outline provider pinned") {
        count(
            "webView.outlineProvider =\n" +
                "            android.view.ViewOutlineProvider.BACKGROUND",
        ) == 1
    }
    check("media webview outline provider helper once") {
        count("private fun lockDownOutlineProvider(") == 1 &&
            count("lockDownOutlineProvider") == 3
    }
    check("media webview outline provider both webviews") {
        count("lockDownOutlineProvider(webView)") == 1 &&
            count("lockDownOutlineProvider(transport)") == 1
    }
    check("media webview outline provider before script") {
        val lock = src.indexOf(
            "lockDownOutlineProvider(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview outline provider transport pinned") {
        count(
            "lockDownOutlineProvider(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview outline provider after outline spot shadow color") {
        count(
            "lockDownOutlineSpotShadowColor(webView)\n" +
                "        // M6 step 687:",
        ) == 1 &&
            count(
                "lockDownOutlineSpotShadowColor(transport)\n" +
                    "                // M6 step 687:",
            ) == 1
    }
    check("media webview outline provider prior pins stand") {
        count("lockDownBackgroundTintList(webView)") == 1 &&
            count("lockDownForegroundTintList(webView)") == 1 &&
            count("lockDownBackgroundTintMode(webView)") == 1 &&
            count("lockDownForegroundTintMode(webView)") == 1 &&
            count("lockDownOutlineAmbientShadowColor(webView)") == 1 &&
            count("lockDownOutlineSpotShadowColor(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview outline provider script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
