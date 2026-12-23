package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 766 (M6 step 712)
 * lives in its own file, like sections
 * 332-765. UNVERIFIED-ON-DEVICE.
 *
 * Survey: accessibility data sensitive
 * mark. It was unset anywhere in the
 * media source, so a theme or platform
 * style setting
 * android:accessibilityDataSensitive
 * could mark the container's data
 * sensitive (or not) for accessibility
 * services in a way the wearer never
 * chose; the credential pin (711) and
 * the important-for-accessibility pin
 * did not cover it.
 * lockDownAccessibilityDataSensitive
 * pins it to AUTO (the platform
 * default, API 34+) on the standing
 * WebView and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-ACCESSIBILITY-DATA-SENSITIVE.md.
 */
internal fun mediaWebViewAccessibilityDataSensitiveChecks(seed: File) {
    // --- 766. M6, media WebView
    // accessibility data sensitive
    // lockdown, step 712
    // (docs/M6-MEDIA-WEBVIEW-ACCESSIBILITY-DATA-SENSITIVE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview accessibility data sensitive pinned") {
        count(
            "webView.setAccessibilityDataSensitive(\n" +
                "                View.ACCESSIBILITY_DATA_SENSITIVE_AUTO,",
        ) == 1 &&
            count("UPSIDE_DOWN_CAKE") >= 1
    }
    check("media webview accessibility data sensitive helper once") {
        count("private fun lockDownAccessibilityDataSensitive(") == 1 &&
            count("lockDownAccessibilityDataSensitive") == 3
    }
    check("media webview accessibility data sensitive both webviews") {
        count("lockDownAccessibilityDataSensitive(webView)") == 1 &&
            count("lockDownAccessibilityDataSensitive(transport)") == 1
    }
    check("media webview accessibility data sensitive before script") {
        val lock = src.indexOf(
            "lockDownAccessibilityDataSensitive(webView)\n" +
                "        // M6 step 713:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview accessibility data sensitive transport pinned") {
        count(
            "lockDownAccessibilityDataSensitive(transport)\n" +
                "                // M6 step 713:",
        ) == 1
    }
    check("media webview accessibility data sensitive after is credential") {
        count(
            "lockDownIsCredential(webView)\n" +
                "        // M6 step 712:",
        ) == 1 &&
            count(
                "lockDownIsCredential(transport)\n" +
                    "                // M6 step 712:",
            ) == 1
    }
    check("media webview accessibility data sensitive prior pins stand") {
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
            count("lockDownForegroundGravity(webView)") == 1 &&
            count("lockDownIsCredential(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview accessibility data sensitive script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
