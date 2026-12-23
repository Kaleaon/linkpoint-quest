package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 746 (M6 step 692)
 * lives in its own file, like sections
 * 332-745. UNVERIFIED-ON-DEVICE.
 *
 * Survey: foreground tint blend mode.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:foregroundTintBlendMode
 * could blend the container tint in a
 * mode the wearer never chose; the
 * background blend pin (691) did not
 * cover it.
 * lockDownForegroundTintBlendMode pins
 * it to SRC_ATOP, the platform default,
 * on the standing WebView and the
 * new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-FOREGROUND-TINT-BLEND-MODE.md.
 */
internal fun mediaWebViewForegroundTintBlendModeChecks(seed: File) {
    // --- 746. M6, media WebView foreground
    // tint blend mode lockdown, step 692
    // (docs/M6-MEDIA-WEBVIEW-FOREGROUND-TINT-BLEND-MODE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview foreground tint blend mode pinned") {
        count("webView.foregroundTintBlendMode =") == 1 &&
            count("android.graphics.BlendMode.SRC_ATOP") == 2
    }
    check("media webview foreground tint blend mode helper once") {
        count("private fun lockDownForegroundTintBlendMode(") == 1 &&
            count("lockDownForegroundTintBlendMode") == 3
    }
    check("media webview foreground tint blend mode both webviews") {
        count("lockDownForegroundTintBlendMode(webView)") == 1 &&
            count("lockDownForegroundTintBlendMode(transport)") == 1
    }
    check("media webview foreground tint blend mode before script") {
        val lock = src.indexOf(
            "lockDownForegroundTintBlendMode(webView)\n" +
                "        // M6 step 693:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview foreground tint blend mode transport pinned") {
        count(
            "lockDownForegroundTintBlendMode(transport)\n" +
                "                // M6 step 693:",
        ) == 1
    }
    check("media webview foreground tint blend mode after background blend") {
        count(
            "lockDownBackgroundTintBlendMode(webView)\n" +
                "        // M6 step 692:",
        ) == 1 &&
            count(
                "lockDownBackgroundTintBlendMode(transport)\n" +
                    "                // M6 step 692:",
            ) == 1
    }
    check("media webview foreground tint blend mode prior pins stand") {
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
            count("lockDownBackgroundTintBlendMode(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview foreground tint blend mode script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
