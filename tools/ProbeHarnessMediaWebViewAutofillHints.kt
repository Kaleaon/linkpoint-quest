package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 747 (M6 step 693)
 * lives in its own file, like sections
 * 332-746. UNVERIFIED-ON-DEVICE.
 *
 * Survey: autofill hints. They were
 * unset anywhere in the media source,
 * so a theme or platform style setting
 * android:autofillHints could label
 * the container for an autofill
 * service the wearer never chose; the
 * autofill pin (600) excluded the
 * container but did not clear the
 * hints themselves.
 * lockDownAutofillHints pins them
 * empty, the platform default, on the
 * standing WebView and the new-window
 * transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-AUTOFILL-HINTS.md.
 */
internal fun mediaWebViewAutofillHintsChecks(seed: File) {
    // --- 747. M6, media WebView autofill
    // hints lockdown, step 693
    // (docs/M6-MEDIA-WEBVIEW-AUTOFILL-HINTS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview autofill hints pinned") {
        count("webView.setAutofillHints()") == 1
    }
    check("media webview autofill hints helper once") {
        count("private fun lockDownAutofillHints(") == 1 &&
            count("lockDownAutofillHints") == 3
    }
    check("media webview autofill hints both webviews") {
        count("lockDownAutofillHints(webView)") == 1 &&
            count("lockDownAutofillHints(transport)") == 1
    }
    check("media webview autofill hints before script") {
        val lock = src.indexOf(
            "lockDownAutofillHints(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview autofill hints transport pinned") {
        count(
            "lockDownAutofillHints(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview autofill hints after foreground blend") {
        count(
            "lockDownForegroundTintBlendMode(webView)\n" +
                "        // M6 step 693:",
        ) == 1 &&
            count(
                "lockDownForegroundTintBlendMode(transport)\n" +
                    "                // M6 step 693:",
            ) == 1
    }
    check("media webview autofill hints prior pins stand") {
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
            count("WebView(context)") == 2
    }
    check("media webview autofill hints script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
