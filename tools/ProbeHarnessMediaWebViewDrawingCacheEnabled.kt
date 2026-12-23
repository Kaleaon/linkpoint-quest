package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 761 (M6 step 707)
 * lives in its own file, like sections
 * 332-760. UNVERIFIED-ON-DEVICE.
 *
 * Survey: drawing cache enabled.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:drawingCacheEnabled
 * could enable the container
 * drawing cache the wearer
 * never
 * chose; the drawing cache background
 * colour pin (706) did not cover it.
 * lockDownDrawingCacheEnabled
 * pins it disabled (the
 * platform default) on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-DRAWING-CACHE-ENABLED.md.
 */
internal fun mediaWebViewDrawingCacheEnabledChecks(seed: File) {
    // --- 761. M6, media WebView
    // drawing cache enabled lockdown, step 707
    // (docs/M6-MEDIA-WEBVIEW-DRAWING-CACHE-ENABLED.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview drawing cache enabled pinned") {
        count("webView.isDrawingCacheEnabled = false") == 1
    }
    check("media webview drawing cache enabled helper once") {
        count("private fun lockDownDrawingCacheEnabled(") == 1 &&
            count("lockDownDrawingCacheEnabled") == 3
    }
    check("media webview drawing cache enabled both webviews") {
        count("lockDownDrawingCacheEnabled(webView)") == 1 &&
            count("lockDownDrawingCacheEnabled(transport)") == 1
    }
    check("media webview drawing cache enabled before script") {
        val lock = src.indexOf(
            "lockDownDrawingCacheEnabled(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview drawing cache enabled transport pinned") {
        count(
            "lockDownDrawingCacheEnabled(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview drawing cache enabled after drawing cache background color") {
        count(
            "lockDownDrawingCacheBackgroundColor(webView)\n" +
                "        // M6 step 707:",
        ) == 1 &&
            count(
                "lockDownDrawingCacheBackgroundColor(transport)\n" +
                    "                // M6 step 707:",
            ) == 1
    }
    check("media webview drawing cache enabled prior pins stand") {
        count("lockDownAutofill(webView)") == 1 &&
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
            count("lockDownForegroundTintBlendMode(webView)") == 1 &&
            count("lockDownAutofillHints(webView)") == 1 &&
            count("lockDownPreferKeepClear(webView)") == 1 &&
            count("lockDownScrollX(webView)") == 1 &&
            count("lockDownScrollY(webView)") == 1 &&
            count("lockDownPivotX(webView)") == 1 &&
            count("lockDownPivotY(webView)") == 1 &&
            count("lockDownRevealOnFocusHint(webView)") == 1 &&
            count("lockDownTransitionGroup(webView)") == 1 &&
            count("lockDownLayoutAnimation(webView)") == 1 &&
            count("lockDownLayoutMode(webView)") == 1 &&
            count("lockDownPersistentDrawingCache(webView)") == 1 &&
            count("lockDownAnimationCache(webView)") == 1 &&
            count("lockDownDrawingCacheQuality(webView)") == 1 &&
            count("lockDownDrawingCacheBackgroundColor(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview drawing cache enabled script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
