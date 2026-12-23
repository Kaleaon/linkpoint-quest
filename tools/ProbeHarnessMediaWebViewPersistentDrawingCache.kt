package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 757 (M6 step 703)
 * lives in its own file, like sections
 * 332-756. UNVERIFIED-ON-DEVICE.
 *
 * Survey: persistent drawing cache.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:persistentDrawingCache
 * could keep container drawing caches
 * the wearer never chose; the layout
 * mode pin (702) did not cover it.
 * lockDownPersistentDrawingCache pins
 * it to scrolling cache (the platform
 * default) on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-PERSISTENT-DRAWING-CACHE.md.
 */
internal fun mediaWebViewPersistentDrawingCacheChecks(seed: File) {
    // --- 757. M6, media WebView
    // persistent drawing cache
    // lockdown, step 703
    // (docs/M6-MEDIA-WEBVIEW-PERSISTENT-DRAWING-CACHE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview persistent drawing cache pinned") {
        count("webView.persistentDrawingCache = android.view.ViewGroup.PERSISTENT_SCROLLING_CACHE") == 1
    }
    check("media webview persistent drawing cache helper once") {
        count("private fun lockDownPersistentDrawingCache(") == 1 &&
            count("lockDownPersistentDrawingCache") == 3
    }
    check("media webview persistent drawing cache both webviews") {
        count("lockDownPersistentDrawingCache(webView)") == 1 &&
            count("lockDownPersistentDrawingCache(transport)") == 1
    }
    check("media webview persistent drawing cache before script") {
        val lock = src.indexOf(
            "lockDownPersistentDrawingCache(webView)\n" +
                "        // M6 step 704:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview persistent drawing cache transport pinned") {
        count(
            "lockDownPersistentDrawingCache(transport)\n" +
                "                // M6 step 704:",
        ) == 1
    }
    check("media webview persistent drawing cache after layout mode") {
        count(
            "lockDownLayoutMode(webView)\n" +
                "        // M6 step 703:",
        ) == 1 &&
            count(
                "lockDownLayoutMode(transport)\n" +
                    "                // M6 step 703:",
            ) == 1
    }
    check("media webview persistent drawing cache prior pins stand") {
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
            count("WebView(context)") == 2
    }
    check("media webview persistent drawing cache script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
