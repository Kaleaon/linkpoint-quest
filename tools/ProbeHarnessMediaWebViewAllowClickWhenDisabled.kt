package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 768 (M6 step 714)
 * lives in its own file, like sections
 * 332-767. UNVERIFIED-ON-DEVICE.
 *
 * Survey: click-when-disabled. It
 * was unset anywhere in the media
 * source, so a theme or platform
 * style setting
 * android:allowClickWhenDisabled
 * could let the container take
 * clicks while disabled in a way
 * the wearer never chose; the
 * click when disabled pin (713)
 * and the clickable / enabled pins
 * did not cover it. (First
 * candidate,
 * scrollbarAlwaysDrawHorizontalTrack,
 * has no public setter in the
 * API-34 android.jar verify
 * compiles against.)
 * lockDownAllowClickWhenDisabled
 * pins it off (the platform
 * default, API 31+) on the
 * standing WebView and the
 * new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-ALLOW-CLICK-WHEN-DISABLED.md.
 */
internal fun mediaWebViewAllowClickWhenDisabledChecks(seed: File) {
    // --- 768. M6, media WebView
    // click-when-disabled
    // lockdown, step 714
    // (docs/M6-MEDIA-WEBVIEW-ALLOW-CLICK-WHEN-DISABLED.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview click when disabled pinned") {
        count(
            "webView.setAllowClickWhenDisabled(\n" +
                "                false,",
        ) == 1 &&
            count("Build.VERSION_CODES.S\n") == 2
    }
    check("media webview click when disabled helper once") {
        count("private fun lockDownAllowClickWhenDisabled(") == 1 &&
            count("lockDownAllowClickWhenDisabled") == 3
    }
    check("media webview click when disabled both webviews") {
        count("lockDownAllowClickWhenDisabled(webView)") == 1 &&
            count("lockDownAllowClickWhenDisabled(transport)") == 1
    }
    check("media webview click when disabled before script") {
        val lock = src.indexOf(
            "lockDownAllowClickWhenDisabled(webView)\n" +
                "        // M6 step 715:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview click when disabled transport pinned") {
        count(
            "lockDownAllowClickWhenDisabled(transport)\n" +
                "                // M6 step 715:",
        ) == 1
    }
    check("media webview click when disabled after scroll capture hint") {
        count(
            "lockDownScrollCaptureHint(webView)\n" +
                "        // M6 step 714:",
        ) == 1 &&
            count(
                "lockDownScrollCaptureHint(transport)\n" +
                    "                // M6 step 714:",
            ) == 1
    }
    check("media webview click when disabled prior pins stand") {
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
            count("lockDownAccessibilityDataSensitive(webView)") == 1 &&
            count("lockDownScrollCaptureHint(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview click when disabled script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
