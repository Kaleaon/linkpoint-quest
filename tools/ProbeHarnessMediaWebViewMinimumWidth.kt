package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 743 (M6 step 689)
 * lives in its own file, like sections
 * 332-742. UNVERIFIED-ON-DEVICE.
 *
 * Survey: minimum width. It was unset
 * anywhere in the media source, so a
 * theme or platform style setting
 * android:minWidth could size the
 * container wider than the face the
 * wearer never chose; the pointer icon
 * pin (688) did not cover it.
 * lockDownMinimumWidth pins it to
 * 0, the platform default, on the
 * standing WebView and the new-window
 * transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-MINIMUM-WIDTH.md.
 */
internal fun mediaWebViewMinimumWidthChecks(seed: File) {
    // --- 743. M6, media WebView minimum
    // width lockdown, step 689
    // (docs/M6-MEDIA-WEBVIEW-MINIMUM-WIDTH.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview minimum width pinned") {
        count("webView.minimumWidth = 0") == 1
    }
    check("media webview minimum width helper once") {
        count("private fun lockDownMinimumWidth(") == 1 &&
            count("lockDownMinimumWidth") == 3
    }
    check("media webview minimum width both webviews") {
        count("lockDownMinimumWidth(webView)") == 1 &&
            count("lockDownMinimumWidth(transport)") == 1
    }
    check("media webview minimum width before script") {
        val lock = src.indexOf(
            "lockDownMinimumWidth(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview minimum width transport pinned") {
        count(
            "lockDownMinimumWidth(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview minimum width after pointer icon") {
        count(
            "lockDownPointerIcon(webView)\n" +
                "        // M6 step 689:",
        ) == 1 &&
            count(
                "lockDownPointerIcon(transport)\n" +
                    "                // M6 step 689:",
            ) == 1
    }
    check("media webview minimum width prior pins stand") {
        count("lockDownBackgroundTintList(webView)") == 1 &&
            count("lockDownForegroundTintList(webView)") == 1 &&
            count("lockDownBackgroundTintMode(webView)") == 1 &&
            count("lockDownForegroundTintMode(webView)") == 1 &&
            count("lockDownOutlineAmbientShadowColor(webView)") == 1 &&
            count("lockDownOutlineSpotShadowColor(webView)") == 1 &&
            count("lockDownOutlineProvider(webView)") == 1 &&
            count("lockDownPointerIcon(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview minimum width script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
