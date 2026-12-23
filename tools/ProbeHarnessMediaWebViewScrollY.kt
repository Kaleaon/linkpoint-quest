package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 750 (M6 step 696)
 * lives in its own file, like sections
 * 332-749. UNVERIFIED-ON-DEVICE.
 *
 * Survey: vertical scroll offset. It
 * was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:scrollY could shift
 * the container's content vertically
 * in a way the wearer never chose; the
 * scroll-x pin (695) did not cover it.
 * lockDownScrollY pins it to 0, the
 * platform default, on the standing
 * WebView and the new-window
 * transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-SCROLL-Y.md.
 */
internal fun mediaWebViewScrollYChecks(seed: File) {
    // --- 750. M6, media WebView
    // vertical scroll offset lockdown,
    // step 696
    // (docs/M6-MEDIA-WEBVIEW-SCROLL-Y.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview scroll y pinned") {
        count("webView.scrollY = 0") == 1
    }
    check("media webview scroll y helper once") {
        count("private fun lockDownScrollY(") == 1 &&
            count("lockDownScrollY") == 3
    }
    check("media webview scroll y both webviews") {
        count("lockDownScrollY(webView)") == 1 &&
            count("lockDownScrollY(transport)") == 1
    }
    check("media webview scroll y before script") {
        val lock = src.indexOf(
            "lockDownScrollY(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview scroll y transport pinned") {
        count(
            "lockDownScrollY(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview scroll y after scroll x") {
        count(
            "lockDownScrollX(webView)\n" +
                "        // M6 step 696:",
        ) == 1 &&
            count(
                "lockDownScrollX(transport)\n" +
                    "                // M6 step 696:",
            ) == 1
    }
    check("media webview scroll y prior pins stand") {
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
            count("lockDownScrollX(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview scroll y script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
