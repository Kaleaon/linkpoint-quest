package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 748 (M6 step 694)
 * lives in its own file, like sections
 * 332-747. UNVERIFIED-ON-DEVICE.
 *
 * Survey: prefer-keep-clear. It was
 * unset anywhere in the media source,
 * so a theme or platform style setting
 * android:preferKeepClearOnScreen
 * could ask the system to keep
 * floating windows clear of the
 * container in a way the wearer never
 * chose; the autofill hints pin (693)
 * did not cover it.
 * lockDownPreferKeepClear pins it off,
 * the platform default (API 33+), on
 * the standing WebView and the
 * new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-PREFER-KEEP-CLEAR.md.
 */
internal fun mediaWebViewPreferKeepClearChecks(seed: File) {
    // --- 748. M6, media WebView
    // prefer-keep-clear lockdown, step 694
    // (docs/M6-MEDIA-WEBVIEW-PREFER-KEEP-CLEAR.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview prefer keep clear pinned") {
        count("webView.setPreferKeepClear(false)") == 1
    }
    check("media webview prefer keep clear helper once") {
        count("private fun lockDownPreferKeepClear(") == 1 &&
            count("lockDownPreferKeepClear(") == 3
    }
    check("media webview prefer keep clear both webviews") {
        count("lockDownPreferKeepClear(webView)") == 1 &&
            count("lockDownPreferKeepClear(transport)") == 1
    }
    check("media webview prefer keep clear before script") {
        val lock = src.indexOf(
            "lockDownPreferKeepClear(webView)\n" +
                "        // M6 step 695:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview prefer keep clear transport pinned") {
        count(
            "lockDownPreferKeepClear(transport)\n" +
                "                // M6 step 695:",
        ) == 1
    }
    check("media webview prefer keep clear after autofill hints") {
        count(
            "lockDownAutofillHints(webView)\n" +
                "        // M6 step 694:",
        ) == 1 &&
            count(
                "lockDownAutofillHints(transport)\n" +
                    "                // M6 step 694:",
            ) == 1
    }
    check("media webview prefer keep clear prior pins stand") {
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
            count("WebView(context)") == 2
    }
    check("media webview prefer keep clear script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
