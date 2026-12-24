package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 820 (M6 step 766)
 * lives in its own file, like sections
 * 332-819. UNVERIFIED-ON-DEVICE.
 *
 * Survey: loads-images-automatically.
 * It was unset anywhere in the media
 * source, so nothing refused a preset
 * image-loading behaviour the wearer
 * never chose; the need-initial-focus
 * pin (765) and the network pins did
 * not cover it.
 * lockDownLoadsImagesAutomatically pins
 * it on (the platform default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-LOADS-IMAGES-AUTOMATICALLY.md.
 */
internal fun mediaWebViewLoadsImagesAutomaticallyChecks(seed: File) {
    // --- 820. M6, media WebView
    // loads-images-automatically lockdown,
    // step 766
    // (docs/M6-MEDIA-WEBVIEW-LOADS-IMAGES-AUTOMATICALLY.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview loads images automatically pinned") {
        count("settings.setLoadsImagesAutomatically(true)") == 1
    }
    check("media webview loads images automatically helper once") {
        count("private fun lockDownLoadsImagesAutomatically(") == 1 &&
            count("lockDownLoadsImagesAutomatically(") == 3
    }
    check("media webview loads images automatically both webviews") {
        count("lockDownLoadsImagesAutomatically(webView)") == 1 &&
            count("lockDownLoadsImagesAutomatically(transport)") == 1
    }
    check("media webview loads images automatically before script") {
        val lock = src.indexOf(
            "lockDownLoadsImagesAutomatically(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview loads images automatically transport pinned") {
        count(
            "lockDownLoadsImagesAutomatically(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview loads images automatically after need initial focus") {
        count(
            "lockDownNeedInitialFocus(webView)\n" +
                "        // M6 step 766:",
        ) == 1 &&
            count(
                "lockDownNeedInitialFocus(transport)\n" +
                    "                // M6 step 766:",
            ) == 1
    }
    check("media webview loads images automatically prior pins stand") {
        count("lockDownNeedInitialFocus(webView)") == 1 &&
            count("lockDownAutofillId(webView)") == 1 &&
            count("lockDownFitsSystemWindows(webView)") == 1 &&
            count("lockDownSystemUiVisibility(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview loads images automatically script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
