package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 770 (M6 step 716)
 * lives in its own file, like sections
 * 332-769. UNVERIFIED-ON-DEVICE.
 *
 * Survey: handwriting bounds offsets.
 * They were unset anywhere in the media
 * source, so a theme or platform style
 * setting
 * android:handwritingBoundsOffsetLeft
 * (or its top / right / bottom
 * siblings) could expand the
 * container's stylus handwriting area
 * beyond its bounds in a way the
 * wearer never chose; the
 * overlapping-rendering pin (715) and
 * the auto-handwriting pin (615) did
 * not cover it.
 * lockDownHandwritingBounds pins the
 * offsets to zero (the platform
 * default, API 34+) on the standing
 * WebView and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-HANDWRITING-BOUNDS.md.
 */
internal fun mediaWebViewHandwritingBoundsChecks(seed: File) {
    // --- 770. M6, media WebView
    // handwriting-bounds lockdown,
    // step 716
    // (docs/M6-MEDIA-WEBVIEW-HANDWRITING-BOUNDS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview handwriting bounds pinned") {
        count(
            "webView.setHandwritingBoundsOffsets(\n" +
                "                0f, 0f, 0f, 0f,",
        ) == 1 &&
            count("setHandwritingBoundsOffsets") == 1 &&
            count("UPSIDE_DOWN_CAKE") == 8
    }
    check("media webview handwriting bounds helper once") {
        count("private fun lockDownHandwritingBounds(") == 1 &&
            count("lockDownHandwritingBounds") == 3
    }
    check("media webview handwriting bounds both webviews") {
        count("lockDownHandwritingBounds(webView)") == 1 &&
            count("lockDownHandwritingBounds(transport)") == 1
    }
    check("media webview handwriting bounds before script") {
        val lock = src.indexOf(
            "lockDownHandwritingBounds(webView)\n" +
                "        // M6 step 717:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview handwriting bounds transport pinned") {
        count(
            "lockDownHandwritingBounds(transport)\n" +
                "                // M6 step 717:",
        ) == 1
    }
    check("media webview handwriting bounds after overlapping rendering") {
        count(
            "lockDownOverlappingRendering(webView)\n" +
                "        // M6 step 716:",
        ) == 1 &&
            count(
                "lockDownOverlappingRendering(transport)\n" +
                    "                // M6 step 716:",
            ) == 1
    }
    check("media webview handwriting bounds prior pins stand") {
        count("lockDownAutofill(webView)") == 1 &&
            count("lockDownHandwriting(webView)") == 1 &&
            count("lockDownAllowClickWhenDisabled(webView)") == 1 &&
            count("lockDownOverlappingRendering(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview handwriting bounds script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
