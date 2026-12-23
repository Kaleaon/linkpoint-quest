package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 760 (M6 step 706)
 * lives in its own file, like sections
 * 332-759. UNVERIFIED-ON-DEVICE.
 *
 * Survey: drawing cache background
 * colour.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:drawingCacheBackgroundColor
 * could change container drawing
 * cache background colour the
 * wearer never
 * chose; the drawing cache background color pin
 * (705) did not cover it.
 * lockDownDrawingCacheBackgroundColor
 * pins it to transparent (the
 * platform default) on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-DRAWING-CACHE-BACKGROUND-COLOR.md.
 */
internal fun mediaWebViewDrawingCacheBackgroundColorChecks(seed: File) {
    // --- 760. M6, media WebView
    // drawing cache background
    // colour lockdown, step 706
    // (docs/M6-MEDIA-WEBVIEW-DRAWING-CACHE-BACKGROUND-COLOR.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview drawing cache background color pinned") {
        count("webView.drawingCacheBackgroundColor = 0") == 1
    }
    check("media webview drawing cache background color helper once") {
        count("private fun lockDownDrawingCacheBackgroundColor(") == 1 &&
            count("lockDownDrawingCacheBackgroundColor") == 3
    }
    check("media webview drawing cache background color both webviews") {
        count("lockDownDrawingCacheBackgroundColor(webView)") == 1 &&
            count("lockDownDrawingCacheBackgroundColor(transport)") == 1
    }
    check("media webview drawing cache background color before script") {
        val lock = src.indexOf(
            "lockDownDrawingCacheBackgroundColor(webView)\n" +
                "        // M6 step 707:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview drawing cache background color transport pinned") {
        count(
            "lockDownDrawingCacheBackgroundColor(transport)\n" +
                "                // M6 step 707:",
        ) == 1
    }
    check("media webview drawing cache background color after drawing cache quality") {
        count(
            "lockDownDrawingCacheQuality(webView)\n" +
                "        // M6 step 706:",
        ) == 1 &&
            count(
                "lockDownDrawingCacheQuality(transport)\n" +
                    "                // M6 step 706:",
            ) == 1
    }
    check("media webview drawing cache background color prior pins stand") {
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
            count("WebView(context)") == 2
    }
    check("media webview drawing cache background color script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
