package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 821 (M6 step 767)
 * lives in its own file, like sections
 * 332-820. UNVERIFIED-ON-DEVICE.
 *
 * Survey: block-network-image.
 * It was unset anywhere in the media
 * source, so nothing refused a preset
 * network-image blocking behaviour the
 * wearer never chose; the
 * loads-images-automatically pin (766)
 * and the network pins did not cover it.
 * lockDownBlockNetworkImage pins
 * it off (the platform default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-BLOCK-NETWORK-IMAGE.md.
 */
internal fun mediaWebViewBlockNetworkImageChecks(seed: File) {
    // --- 821. M6, media WebView
    // block-network-image lockdown,
    // step 767
    // (docs/M6-MEDIA-WEBVIEW-BLOCK-NETWORK-IMAGE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview block network image pinned") {
        count("settings.setBlockNetworkImage(false)") == 1
    }
    check("media webview block network image helper once") {
        count("private fun lockDownBlockNetworkImage(") == 1 &&
            count("lockDownBlockNetworkImage(") == 3
    }
    check("media webview block network image both webviews") {
        count("lockDownBlockNetworkImage(webView)") == 1 &&
            count("lockDownBlockNetworkImage(transport)") == 1
    }
    check("media webview block network image before script") {
        val lock = src.indexOf(
            "lockDownBlockNetworkImage(webView)\n" +
                "        // M6 step 768:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview block network image transport pinned") {
        count(
            "lockDownBlockNetworkImage(transport)\n" +
                "                // M6 step 768:",
        ) == 1
    }
    check("media webview block network image after loads images automatically") {
        count(
            "lockDownLoadsImagesAutomatically(webView)\n" +
                "        // M6 step 767:",
        ) == 1 &&
            count(
                "lockDownLoadsImagesAutomatically(transport)\n" +
                    "                // M6 step 767:",
            ) == 1
    }
    check("media webview block network image prior pins stand") {
        count("lockDownLoadsImagesAutomatically(webView)") == 1 &&
            count("lockDownNeedInitialFocus(webView)") == 1 &&
            count("lockDownAutofillId(webView)") == 1 &&
            count("lockDownFitsSystemWindows(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview block network image script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
