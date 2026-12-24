package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 810 (M6 step 756)
 * lives in its own file, like sections
 * 332-809. UNVERIFIED-ON-DEVICE.
 *
 * Survey: layer paint. It was unset
 * anywhere in the media source, so
 * nothing refused a preset layer
 * paint wearer never chose; the
 * animation pin (755) and the
 * layer-type pin did not cover it.
 * lockDownLayerPaint pins it to none
 * (the platform default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-LAYER-PAINT.md.
 */
internal fun mediaWebViewLayerPaintChecks(seed: File) {
    // --- 810. M6, media WebView
    // layer paint lockdown, step 756
    // (docs/M6-MEDIA-WEBVIEW-LAYER-PAINT.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview layer paint pinned") {
        count("setLayerPaint(") == 1 &&
            count("webView.setLayerPaint(null)") == 1
    }
    check("media webview layer paint helper once") {
        count("private fun lockDownLayerPaint(") == 1 &&
            count("lockDownLayerPaint(") == 3
    }
    check("media webview layer paint both webviews") {
        count("lockDownLayerPaint(webView)") == 1 &&
            count("lockDownLayerPaint(transport)") == 1
    }
    check("media webview layer paint before script") {
        val lock = src.indexOf(
            "lockDownLayerPaint(webView)\n" +
                "        // M6 step 757:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview layer paint transport pinned") {
        count(
            "lockDownLayerPaint(transport)\n" +
                "                // M6 step 757:",
        ) == 1
    }
    check("media webview layer paint after animation") {
        count(
            "lockDownAnimation(webView)\n" +
                "        // M6 step 756:",
        ) == 1 &&
            count(
                "lockDownAnimation(transport)\n" +
                    "                // M6 step 756:",
            ) == 1
    }
    check("media webview layer paint prior pins stand") {
        count("lockDownAnimation(webView)") == 1 &&
            count("lockDownCertificate(webView)") == 1 &&
            count("lockDownInitialScale(webView)") == 1 &&
            count("lockDownLayoutAnimationListener(webView)") == 1 &&
            count("lockDownAnimationMatrix(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview layer paint script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
