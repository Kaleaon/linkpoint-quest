package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 822 (M6 step 768)
 * lives in its own file, like sections
 * 332-821. UNVERIFIED-ON-DEVICE.
 *
 * Survey: offscreen-pre-raster.
 * It was unset anywhere in the media
 * source, so nothing refused a preset
 * offscreen pre-rastering behaviour the
 * wearer never chose; the
 * block-network-image pin (767) and the
 * rendering pins did not cover it.
 * lockDownOffscreenPreRaster pins
 * it off (the platform default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-OFFSCREEN-PRE-RASTER.md.
 */
internal fun mediaWebViewOffscreenPreRasterChecks(seed: File) {
    // --- 822. M6, media WebView
    // offscreen-pre-raster lockdown,
    // step 768
    // (docs/M6-MEDIA-WEBVIEW-OFFSCREEN-PRE-RASTER.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview offscreen pre raster pinned") {
        count("settings.setOffscreenPreRaster(false)") == 1
    }
    check("media webview offscreen pre raster helper once") {
        count("private fun lockDownOffscreenPreRaster(") == 1 &&
            count("lockDownOffscreenPreRaster(") == 3
    }
    check("media webview offscreen pre raster both webviews") {
        count("lockDownOffscreenPreRaster(webView)") == 1 &&
            count("lockDownOffscreenPreRaster(transport)") == 1
    }
    check("media webview offscreen pre raster before script") {
        val lock = src.indexOf(
            "lockDownOffscreenPreRaster(webView)\n" +
                "        // M6 step 769:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview offscreen pre raster transport pinned") {
        count(
            "lockDownOffscreenPreRaster(transport)\n" +
                "                // M6 step 769:",
        ) == 1
    }
    check("media webview offscreen pre raster after block network image") {
        count(
            "lockDownBlockNetworkImage(webView)\n" +
                "        // M6 step 768:",
        ) == 1 &&
            count(
                "lockDownBlockNetworkImage(transport)\n" +
                    "                // M6 step 768:",
            ) == 1
    }
    check("media webview offscreen pre raster prior pins stand") {
        count("lockDownBlockNetworkImage(webView)") == 1 &&
            count("lockDownLoadsImagesAutomatically(webView)") == 1 &&
            count("lockDownNeedInitialFocus(webView)") == 1 &&
            count("lockDownAutofillId(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview offscreen pre raster script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
