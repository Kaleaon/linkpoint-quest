package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 769 (M6 step 715)
 * lives in its own file, like sections
 * 332-768. UNVERIFIED-ON-DEVICE.
 *
 * Survey: overlapping rendering. It
 * was unset anywhere in the media
 * source, so a theme or platform
 * style setting
 * android:forceHasOverlappingRendering
 * could force the container to
 * composite as if nothing in it
 * overlaps, changing alpha blending
 * in a way the wearer never chose;
 * the click-when-disabled pin (714)
 * and the alpha / layer-type pins
 * did not cover it.
 * lockDownOverlappingRendering
 * pins it on (the platform
 * default) on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-OVERLAPPING-RENDERING.md.
 */
internal fun mediaWebViewOverlappingRenderingChecks(seed: File) {
    // --- 769. M6, media WebView
    // overlapping-rendering
    // lockdown, step 715
    // (docs/M6-MEDIA-WEBVIEW-OVERLAPPING-RENDERING.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview overlapping rendering pinned") {
        count(
            "webView.forceHasOverlappingRendering(\n" +
                "            true,",
        ) == 1 &&
            count("forceHasOverlappingRendering") == 2
    }
    check("media webview overlapping rendering helper once") {
        count("private fun lockDownOverlappingRendering(") == 1 &&
            count("lockDownOverlappingRendering") == 3
    }
    check("media webview overlapping rendering both webviews") {
        count("lockDownOverlappingRendering(webView)") == 1 &&
            count("lockDownOverlappingRendering(transport)") == 1
    }
    check("media webview overlapping rendering before script") {
        val lock = src.indexOf(
            "lockDownOverlappingRendering(webView)\n" +
                "        // M6 step 716:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview overlapping rendering transport pinned") {
        count(
            "lockDownOverlappingRendering(transport)\n" +
                "                // M6 step 716:",
        ) == 1
    }
    check("media webview overlapping rendering after click when disabled") {
        count(
            "lockDownAllowClickWhenDisabled(webView)\n" +
                "        // M6 step 715:",
        ) == 1 &&
            count(
                "lockDownAllowClickWhenDisabled(transport)\n" +
                    "                // M6 step 715:",
            ) == 1
    }
    check("media webview overlapping rendering prior pins stand") {
        count("lockDownAutofill(webView)") == 1 &&
            count("lockDownAlpha(webView)") == 1 &&
            count("lockDownLayerType(webView)") == 1 &&
            count("lockDownScrollCaptureHint(webView)") == 1 &&
            count("lockDownAllowClickWhenDisabled(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview overlapping rendering script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
