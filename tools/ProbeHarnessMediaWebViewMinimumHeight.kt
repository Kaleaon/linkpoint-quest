package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 744 (M6 step 690)
 * lives in its own file, like sections
 * 332-743. UNVERIFIED-ON-DEVICE.
 *
 * Survey: minimum height. It was unset
 * anywhere in the media source, so a
 * theme or platform style setting
 * android:minHeight could size the
 * container taller than the face the
 * wearer never chose; the minimum width
 * pin (689) did not cover it.
 * lockDownMinimumHeight pins it to
 * 0, the platform default, on the
 * standing WebView and the new-window
 * transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-MINIMUM-HEIGHT.md.
 */
internal fun mediaWebViewMinimumHeightChecks(seed: File) {
    // --- 744. M6, media WebView minimum
    // height lockdown, step 690
    // (docs/M6-MEDIA-WEBVIEW-MINIMUM-HEIGHT.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview minimum height pinned") {
        count("webView.minimumHeight = 0") == 1
    }
    check("media webview minimum height helper once") {
        count("private fun lockDownMinimumHeight(") == 1 &&
            count("lockDownMinimumHeight") == 3
    }
    check("media webview minimum height both webviews") {
        count("lockDownMinimumHeight(webView)") == 1 &&
            count("lockDownMinimumHeight(transport)") == 1
    }
    check("media webview minimum height before script") {
        val lock = src.indexOf(
            "lockDownMinimumHeight(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview minimum height transport pinned") {
        count(
            "lockDownMinimumHeight(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview minimum height after minimum width") {
        count(
            "lockDownMinimumWidth(webView)\n" +
                "        // M6 step 690:",
        ) == 1 &&
            count(
                "lockDownMinimumWidth(transport)\n" +
                    "                // M6 step 690:",
            ) == 1
    }
    check("media webview minimum height prior pins stand") {
        count("lockDownBackgroundTintList(webView)") == 1 &&
            count("lockDownForegroundTintList(webView)") == 1 &&
            count("lockDownBackgroundTintMode(webView)") == 1 &&
            count("lockDownForegroundTintMode(webView)") == 1 &&
            count("lockDownOutlineAmbientShadowColor(webView)") == 1 &&
            count("lockDownOutlineSpotShadowColor(webView)") == 1 &&
            count("lockDownOutlineProvider(webView)") == 1 &&
            count("lockDownPointerIcon(webView)") == 1 &&
            count("lockDownMinimumWidth(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview minimum height script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
