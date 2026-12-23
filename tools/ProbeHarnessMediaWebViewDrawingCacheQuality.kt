package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 759 (M6 step 705)
 * lives in its own file, like sections
 * 332-758. UNVERIFIED-ON-DEVICE.
 *
 * Survey: drawing cache quality.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:drawingCacheQuality
 * could change container drawing
 * cache quality the wearer never
 * chose; the animation cache pin
 * (704) did not cover it.
 * lockDownDrawingCacheQuality pins
 * it to auto (the platform
 * default) on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-DRAWING-CACHE-QUALITY.md.
 */
internal fun mediaWebViewDrawingCacheQualityChecks(seed: File) {
    // --- 759. M6, media WebView
    // drawing cache quality
    // lockdown, step 705
    // (docs/M6-MEDIA-WEBVIEW-DRAWING-CACHE-QUALITY.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview drawing cache quality pinned") {
        count("webView.drawingCacheQuality = android.view.View.DRAWING_CACHE_QUALITY_AUTO") == 1
    }
    check("media webview drawing cache quality helper once") {
        count("private fun lockDownDrawingCacheQuality(") == 1 &&
            count("lockDownDrawingCacheQuality") == 3
    }
    check("media webview drawing cache quality both webviews") {
        count("lockDownDrawingCacheQuality(webView)") == 1 &&
            count("lockDownDrawingCacheQuality(transport)") == 1
    }
    check("media webview drawing cache quality before script") {
        val lock = src.indexOf(
            "lockDownDrawingCacheQuality(webView)\n" +
                "        // M6 step 706:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview drawing cache quality transport pinned") {
        count(
            "lockDownDrawingCacheQuality(transport)\n" +
                "                // M6 step 706:",
        ) == 1
    }
    check("media webview drawing cache quality after animation cache") {
        count(
            "lockDownAnimationCache(webView)\n" +
                "        // M6 step 705:",
        ) == 1 &&
            count(
                "lockDownAnimationCache(transport)\n" +
                    "                // M6 step 705:",
            ) == 1
    }
    check("media webview drawing cache quality prior pins stand") {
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
            count("WebView(context)") == 2
    }
    check("media webview drawing cache quality script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
