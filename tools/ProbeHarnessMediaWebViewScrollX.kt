package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 749 (M6 step 695)
 * lives in its own file, like sections
 * 332-748. UNVERIFIED-ON-DEVICE.
 *
 * Survey: horizontal scroll offset. It
 * was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:scrollX could shift
 * the container's content sideways in
 * a way the wearer never chose; the
 * prefer-keep-clear pin (694) did not
 * cover it.
 * lockDownScrollX pins it to 0, the
 * platform default, on the standing
 * WebView and the new-window
 * transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-SCROLL-X.md.
 */
internal fun mediaWebViewScrollXChecks(seed: File) {
    // --- 749. M6, media WebView
    // horizontal scroll offset lockdown,
    // step 695
    // (docs/M6-MEDIA-WEBVIEW-SCROLL-X.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview scroll x pinned") {
        count("webView.scrollX = 0") == 1
    }
    check("media webview scroll x helper once") {
        count("private fun lockDownScrollX(") == 1 &&
            count("lockDownScrollX") == 3
    }
    check("media webview scroll x both webviews") {
        count("lockDownScrollX(webView)") == 1 &&
            count("lockDownScrollX(transport)") == 1
    }
    check("media webview scroll x before script") {
        val lock = src.indexOf(
            "lockDownScrollX(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview scroll x transport pinned") {
        count(
            "lockDownScrollX(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview scroll x after prefer keep clear") {
        count(
            "lockDownPreferKeepClear(webView)\n" +
                "        // M6 step 695:",
        ) == 1 &&
            count(
                "lockDownPreferKeepClear(transport)\n" +
                    "                // M6 step 695:",
            ) == 1
    }
    check("media webview scroll x prior pins stand") {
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
            count("WebView(context)") == 2
    }
    check("media webview scroll x script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
