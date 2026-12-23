package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 758 (M6 step 704)
 * lives in its own file, like sections
 * 332-757. UNVERIFIED-ON-DEVICE.
 *
 * Survey: animation cache.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:animationCache
 * could change container child
 * animation caching the wearer never
 * chose; the persistent drawing
 * cache pin (703) did not cover it.
 * lockDownAnimationCache pins
 * it on (the platform
 * default) on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-ANIMATION-CACHE.md.
 */
internal fun mediaWebViewAnimationCacheChecks(seed: File) {
    // --- 758. M6, media WebView
    // animation cache
    // lockdown, step 704
    // (docs/M6-MEDIA-WEBVIEW-ANIMATION-CACHE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview animation cache pinned") {
        count("webView.isAnimationCacheEnabled = true") == 1
    }
    check("media webview animation cache helper once") {
        count("private fun lockDownAnimationCache(") == 1 &&
            count("lockDownAnimationCache") == 3
    }
    check("media webview animation cache both webviews") {
        count("lockDownAnimationCache(webView)") == 1 &&
            count("lockDownAnimationCache(transport)") == 1
    }
    check("media webview animation cache before script") {
        val lock = src.indexOf(
            "lockDownAnimationCache(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview animation cache transport pinned") {
        count(
            "lockDownAnimationCache(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview animation cache after persistent drawing cache") {
        count(
            "lockDownPersistentDrawingCache(webView)\n" +
                "        // M6 step 704:",
        ) == 1 &&
            count(
                "lockDownPersistentDrawingCache(transport)\n" +
                    "                // M6 step 704:",
            ) == 1
    }
    check("media webview animation cache prior pins stand") {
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
            count("WebView(context)") == 2
    }
    check("media webview animation cache script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
