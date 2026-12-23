package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 752 (M6 step 698)
 * lives in its own file, like sections
 * 332-751. UNVERIFIED-ON-DEVICE.
 *
 * Survey: vertical transform pivot.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:transformPivotY
 * could choose a rotation/scale centre
 * the wearer never chose; the pivot-x
 * pin (697) and the identity transform
 * pin did not cover it.
 * lockDownPivotY pins it to 0 (the
 * container transform is identity, so
 * the pivot cannot move the face) on
 * the standing
 * WebView and the new-window
 * transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-PIVOT-Y.md.
 */
internal fun mediaWebViewPivotYChecks(seed: File) {
    // --- 752. M6, media WebView
    // vertical transform pivot
    // lockdown, step 698
    // (docs/M6-MEDIA-WEBVIEW-PIVOT-Y.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview pivot y pinned") {
        count("webView.pivotY = 0f") == 1
    }
    check("media webview pivot y helper once") {
        count("private fun lockDownPivotY(") == 1 &&
            count("lockDownPivotY") == 3
    }
    check("media webview pivot y both webviews") {
        count("lockDownPivotY(webView)") == 1 &&
            count("lockDownPivotY(transport)") == 1
    }
    check("media webview pivot y before script") {
        val lock = src.indexOf(
            "lockDownPivotY(webView)\n" +
                "        // M6 step 699:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview pivot y transport pinned") {
        count(
            "lockDownPivotY(transport)\n" +
                "                // M6 step 699:",
        ) == 1
    }
    check("media webview pivot y after pivot x") {
        count(
            "lockDownPivotX(webView)\n" +
                "        // M6 step 698:",
        ) == 1 &&
            count(
                "lockDownPivotX(transport)\n" +
                    "                // M6 step 698:",
            ) == 1
    }
    check("media webview pivot y prior pins stand") {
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
            count("lockDownPivotX(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview pivot y script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
