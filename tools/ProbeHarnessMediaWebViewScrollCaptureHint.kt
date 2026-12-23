package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 767 (M6 step 713)
 * lives in its own file, like sections
 * 332-766. UNVERIFIED-ON-DEVICE.
 *
 * Survey: scroll capture hint. It
 * was unset anywhere in the media
 * source, so a theme or platform
 * style setting
 * android:scrollCaptureHint could
 * include or exclude the container
 * from scroll capture in a way the
 * wearer never chose; the
 * accessibility data sensitive pin
 * (712) and the scroll pins did not
 * cover it.
 * lockDownScrollCaptureHint pins it
 * to AUTO (the platform default,
 * API 31+) on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-SCROLL-CAPTURE-HINT.md.
 */
internal fun mediaWebViewScrollCaptureHintChecks(seed: File) {
    // --- 767. M6, media WebView
    // scroll capture hint
    // lockdown, step 713
    // (docs/M6-MEDIA-WEBVIEW-SCROLL-CAPTURE-HINT.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview scroll capture hint pinned") {
        count(
            "webView.setScrollCaptureHint(\n" +
                "                View.SCROLL_CAPTURE_HINT_AUTO,",
        ) == 1 &&
            count("Build.VERSION_CODES.S\n") == 1
    }
    check("media webview scroll capture hint helper once") {
        count("private fun lockDownScrollCaptureHint(") == 1 &&
            count("lockDownScrollCaptureHint") == 3
    }
    check("media webview scroll capture hint both webviews") {
        count("lockDownScrollCaptureHint(webView)") == 1 &&
            count("lockDownScrollCaptureHint(transport)") == 1
    }
    check("media webview scroll capture hint before script") {
        val lock = src.indexOf(
            "lockDownScrollCaptureHint(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview scroll capture hint transport pinned") {
        count(
            "lockDownScrollCaptureHint(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview scroll capture hint after accessibility data sensitive") {
        count(
            "lockDownAccessibilityDataSensitive(webView)\n" +
                "        // M6 step 713:",
        ) == 1 &&
            count(
                "lockDownAccessibilityDataSensitive(transport)\n" +
                    "                // M6 step 713:",
            ) == 1
    }
    check("media webview scroll capture hint prior pins stand") {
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
            count("WebView(context)") == 2
    }
    check("media webview scroll capture hint script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
