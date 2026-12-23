package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 753 (M6 step 699)
 * lives in its own file, like sections
 * 332-752. UNVERIFIED-ON-DEVICE.
 *
 * Survey: reveal-on-focus hint.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:revealOnFocusHint
 * could stop the container revealing
 * itself on focus in a way the wearer
 * never chose; the pivot-y pin (698)
 * did not cover it.
 * lockDownRevealOnFocusHint pins it
 * to true (the platform default) on
 * the standing
 * WebView and the new-window
 * transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-REVEAL-ON-FOCUS-HINT.md.
 */
internal fun mediaWebViewRevealOnFocusHintChecks(seed: File) {
    // --- 753. M6, media WebView
    // reveal-on-focus hint
    // lockdown, step 699
    // (docs/M6-MEDIA-WEBVIEW-REVEAL-ON-FOCUS-HINT.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview reveal on focus hint pinned") {
        count("webView.revealOnFocusHint = true") == 1
    }
    check("media webview reveal on focus hint helper once") {
        count("private fun lockDownRevealOnFocusHint(") == 1 &&
            count("lockDownRevealOnFocusHint") == 3
    }
    check("media webview reveal on focus hint both webviews") {
        count("lockDownRevealOnFocusHint(webView)") == 1 &&
            count("lockDownRevealOnFocusHint(transport)") == 1
    }
    check("media webview reveal on focus hint before script") {
        val lock = src.indexOf(
            "lockDownRevealOnFocusHint(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview reveal on focus hint transport pinned") {
        count(
            "lockDownRevealOnFocusHint(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview reveal on focus hint after pivot y") {
        count(
            "lockDownPivotY(webView)\n" +
                "        // M6 step 699:",
        ) == 1 &&
            count(
                "lockDownPivotY(transport)\n" +
                    "                // M6 step 699:",
            ) == 1
    }
    check("media webview reveal on focus hint prior pins stand") {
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
            count("lockDownPivotY(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview reveal on focus hint script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
