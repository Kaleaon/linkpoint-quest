package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 762 (M6 step 708)
 * lives in its own file, like sections
 * 332-761. UNVERIFIED-ON-DEVICE.
 *
 * Survey: always drawn with cache.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:alwaysDrawnWithCache
 * could stop the container always
 * drawing its children with their
 * drawing cache the wearer
 * never
 * chose; the drawing cache
 * enabled pin (707) did not cover it.
 * lockDownAlwaysDrawnWithCache
 * pins it enabled (the
 * platform default) on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-ALWAYS-DRAWN-WITH-CACHE.md.
 */
internal fun mediaWebViewAlwaysDrawnWithCacheChecks(seed: File) {
    // --- 762. M6, media WebView
    // always drawn with cache lockdown, step 708
    // (docs/M6-MEDIA-WEBVIEW-ALWAYS-DRAWN-WITH-CACHE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview always drawn with cache pinned") {
        count("webView.isAlwaysDrawnWithCacheEnabled = true") == 1
    }
    check("media webview always drawn with cache helper once") {
        count("private fun lockDownAlwaysDrawnWithCache(") == 1 &&
            count("lockDownAlwaysDrawnWithCache") == 3
    }
    check("media webview always drawn with cache both webviews") {
        count("lockDownAlwaysDrawnWithCache(webView)") == 1 &&
            count("lockDownAlwaysDrawnWithCache(transport)") == 1
    }
    check("media webview always drawn with cache before script") {
        val lock = src.indexOf(
            "lockDownAlwaysDrawnWithCache(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview always drawn with cache transport pinned") {
        count(
            "lockDownAlwaysDrawnWithCache(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview always drawn with cache after drawing cache enabled") {
        count(
            "lockDownDrawingCacheEnabled(webView)\n" +
                "        // M6 step 708:",
        ) == 1 &&
            count(
                "lockDownDrawingCacheEnabled(transport)\n" +
                    "                // M6 step 708:",
            ) == 1
    }
    check("media webview always drawn with cache prior pins stand") {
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
            count("lockDownDrawingCacheEnabled(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview always drawn with cache script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
