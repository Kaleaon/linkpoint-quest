package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 722 (M6 step 668)
 * lives in its own file, like sections
 * 332-721. UNVERIFIED-ON-DEVICE.
 *
 * Survey: layer type.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:layerType could
 * force the media container into a
 * software or hardware layer the
 * wearer never chose, changing how
 * the page composites.
 * lockDownLayerType pins the layer
 * type to View.LAYER_TYPE_NONE on
 * the standing WebView and the
 * new-window transport; no extra
 * layer is forced on the page.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-LAYER-TYPE.md.
 */
internal fun mediaWebViewLayerTypeChecks(seed: File) {
    // --- 722. M6, media WebView layer
    // type lockdown, step 668
    // (docs/M6-MEDIA-WEBVIEW-LAYER-TYPE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview layer type pinned") {
        count("webView.setLayerType(") == 1 &&
            count("View.LAYER_TYPE_NONE") == 1
    }
    check("media webview layer type helper once") {
        count("private fun lockDownLayerType(") == 1 &&
            count("lockDownLayerType") == 3
    }
    check("media webview layer type both webviews") {
        count("lockDownLayerType(webView)") == 1 &&
            count("lockDownLayerType(transport)") == 1
    }
    check("media webview layer type before script") {
        val lock = src.indexOf(
            "lockDownLayerType(webView)\n" +
                "        // M6 step 669:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview layer type transport pinned") {
        count(
            "lockDownLayerType(transport)\n" +
                "                // M6 step 669:",
        ) == 1
    }
    check("media webview layer type after state description") {
        count(
            "lockDownStateDescription(webView)\n" +
                "        // M6 step 668:",
        ) == 1 &&
            count(
                "lockDownStateDescription(transport)\n" +
                    "                // M6 step 668:",
            ) == 1
    }
    check("media webview layer type prior pins stand") {
        count("lockDownStateDescription(webView)") == 1 &&
            count("lockDownStateDescription(transport)") == 1 &&
            count("lockDownTextAlignment(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview layer type script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
