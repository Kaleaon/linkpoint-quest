package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 764 (M6 step 710)
 * lives in its own file, like sections
 * 332-763. UNVERIFIED-ON-DEVICE.
 *
 * Survey: foreground gravity.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:foregroundGravity
 * could place the container's
 * foreground drawable in a way the
 * wearer never chose; the camera
 * distance pin (709) and the
 * foreground pin did not cover it.
 * lockDownForegroundGravity
 * pins it to FILL (the platform
 * default) on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-FOREGROUND-GRAVITY.md.
 */
internal fun mediaWebViewForegroundGravityChecks(seed: File) {
    // --- 764. M6, media WebView
    // foreground gravity lockdown, step 710
    // (docs/M6-MEDIA-WEBVIEW-FOREGROUND-GRAVITY.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview foreground gravity pinned") {
        count("webView.foregroundGravity =") == 1
    }
    check("media webview foreground gravity helper once") {
        count("private fun lockDownForegroundGravity(") == 1 &&
            count("lockDownForegroundGravity") == 3
    }
    check("media webview foreground gravity both webviews") {
        count("lockDownForegroundGravity(webView)") == 1 &&
            count("lockDownForegroundGravity(transport)") == 1
    }
    check("media webview foreground gravity before script") {
        val lock = src.indexOf(
            "lockDownForegroundGravity(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview foreground gravity transport pinned") {
        count(
            "lockDownForegroundGravity(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview foreground gravity after camera distance") {
        count(
            "lockDownCameraDistance(webView)\n" +
                "        // M6 step 710:",
        ) == 1 &&
            count(
                "lockDownCameraDistance(transport)\n" +
                    "                // M6 step 710:",
            ) == 1
    }
    check("media webview foreground gravity prior pins stand") {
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
            count("lockDownAlwaysDrawnWithCache(webView)") == 1 &&
            count("lockDownCameraDistance(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview foreground gravity script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
