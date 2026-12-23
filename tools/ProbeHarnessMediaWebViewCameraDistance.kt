package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 763 (M6 step 709)
 * lives in its own file, like sections
 * 332-762. UNVERIFIED-ON-DEVICE.
 *
 * Survey: camera distance.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:cameraDistance
 * could choose the container's
 * 3D transform perspective in a way
 * the wearer
 * never
 * chose; the always drawn with cache
 * pin (708) did not cover it.
 * lockDownCameraDistance
 * pins it at 1280 density
 * units on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-CAMERA-DISTANCE.md.
 */
internal fun mediaWebViewCameraDistanceChecks(seed: File) {
    // --- 763. M6, media WebView
    // camera distance lockdown, step 709
    // (docs/M6-MEDIA-WEBVIEW-CAMERA-DISTANCE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview camera distance pinned") {
        count("webView.cameraDistance =") == 1
    }
    check("media webview camera distance helper once") {
        count("private fun lockDownCameraDistance(") == 1 &&
            count("lockDownCameraDistance") == 3
    }
    check("media webview camera distance both webviews") {
        count("lockDownCameraDistance(webView)") == 1 &&
            count("lockDownCameraDistance(transport)") == 1
    }
    check("media webview camera distance before script") {
        val lock = src.indexOf(
            "lockDownCameraDistance(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview camera distance transport pinned") {
        count(
            "lockDownCameraDistance(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview camera distance after always drawn with cache") {
        count(
            "lockDownAlwaysDrawnWithCache(webView)\n" +
                "        // M6 step 709:",
        ) == 1 &&
            count(
                "lockDownAlwaysDrawnWithCache(transport)\n" +
                    "                // M6 step 709:",
            ) == 1
    }
    check("media webview camera distance prior pins stand") {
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
            count("WebView(context)") == 2
    }
    check("media webview camera distance script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
