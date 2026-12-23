package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 745 (M6 step 691)
 * lives in its own file, like sections
 * 332-744. UNVERIFIED-ON-DEVICE.
 *
 * Survey: background tint blend mode.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:backgroundTintBlendMode
 * could blend the container tint in a
 * mode the wearer never chose; the tint
 * mode pin (683) covered only the
 * PorterDuff mode.
 * lockDownBackgroundTintBlendMode pins
 * it to SRC_ATOP, the platform default,
 * on the standing WebView and the
 * new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-BACKGROUND-TINT-BLEND-MODE.md.
 */
internal fun mediaWebViewBackgroundTintBlendModeChecks(seed: File) {
    // --- 745. M6, media WebView background
    // tint blend mode lockdown, step 691
    // (docs/M6-MEDIA-WEBVIEW-BACKGROUND-TINT-BLEND-MODE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview background tint blend mode pinned") {
        count("android.graphics.BlendMode.SRC_ATOP") == 1
    }
    check("media webview background tint blend mode helper once") {
        count("private fun lockDownBackgroundTintBlendMode(") == 1 &&
            count("lockDownBackgroundTintBlendMode") == 3
    }
    check("media webview background tint blend mode both webviews") {
        count("lockDownBackgroundTintBlendMode(webView)") == 1 &&
            count("lockDownBackgroundTintBlendMode(transport)") == 1
    }
    check("media webview background tint blend mode before script") {
        val lock = src.indexOf(
            "lockDownBackgroundTintBlendMode(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview background tint blend mode transport pinned") {
        count(
            "lockDownBackgroundTintBlendMode(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview background tint blend mode after minimum height") {
        count(
            "lockDownMinimumHeight(webView)\n" +
                "        // M6 step 691:",
        ) == 1 &&
            count(
                "lockDownMinimumHeight(transport)\n" +
                    "                // M6 step 691:",
            ) == 1
    }
    check("media webview background tint blend mode prior pins stand") {
        count("lockDownBackgroundTintList(webView)") == 1 &&
            count("lockDownForegroundTintList(webView)") == 1 &&
            count("lockDownBackgroundTintMode(webView)") == 1 &&
            count("lockDownForegroundTintMode(webView)") == 1 &&
            count("lockDownOutlineAmbientShadowColor(webView)") == 1 &&
            count("lockDownOutlineSpotShadowColor(webView)") == 1 &&
            count("lockDownOutlineProvider(webView)") == 1 &&
            count("lockDownPointerIcon(webView)") == 1 &&
            count("lockDownMinimumWidth(webView)") == 1 &&
            count("lockDownMinimumHeight(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview background tint blend mode script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
