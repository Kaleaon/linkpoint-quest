package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 751 (M6 step 697)
 * lives in its own file, like sections
 * 332-750. UNVERIFIED-ON-DEVICE.
 *
 * Survey: horizontal transform pivot.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:transformPivotX
 * could choose a rotation/scale centre
 * the wearer never chose; the scroll-y
 * pin (696) and the identity transform
 * pin did not cover it.
 * lockDownPivotX pins it to 0 (the
 * container transform is identity, so
 * the pivot cannot move the face) on
 * the standing
 * WebView and the new-window
 * transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-PIVOT-X.md.
 */
internal fun mediaWebViewPivotXChecks(seed: File) {
    // --- 751. M6, media WebView
    // horizontal transform pivot
    // lockdown, step 697
    // (docs/M6-MEDIA-WEBVIEW-PIVOT-X.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview pivot x pinned") {
        count("webView.pivotX = 0f") == 1
    }
    check("media webview pivot x helper once") {
        count("private fun lockDownPivotX(") == 1 &&
            count("lockDownPivotX") == 3
    }
    check("media webview pivot x both webviews") {
        count("lockDownPivotX(webView)") == 1 &&
            count("lockDownPivotX(transport)") == 1
    }
    check("media webview pivot x before script") {
        val lock = src.indexOf(
            "lockDownPivotX(webView)\n" +
                "        // M6 step 698:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview pivot x transport pinned") {
        count(
            "lockDownPivotX(transport)\n" +
                "                // M6 step 698:",
        ) == 1
    }
    check("media webview pivot x after scroll y") {
        count(
            "lockDownScrollY(webView)\n" +
                "        // M6 step 697:",
        ) == 1 &&
            count(
                "lockDownScrollY(transport)\n" +
                    "                // M6 step 697:",
            ) == 1
    }
    check("media webview pivot x prior pins stand") {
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
            count("lockDownScrollY(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview pivot x script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
