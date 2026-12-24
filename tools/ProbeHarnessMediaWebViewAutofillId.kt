package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 818 (M6 step 764)
 * lives in its own file, like sections
 * 332-817. UNVERIFIED-ON-DEVICE.
 *
 * Survey: autofill id. It was unset
 * anywhere in the media source, so
 * nothing refused a preset autofill
 * identity the wearer never chose; the
 * fits-system-windows pin (763) and the
 * autofill importance pin did not cover
 * it. lockDownAutofillId pins it null
 * (the platform default) on the standing
 * WebView and the new-window transport.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-AUTOFILL-ID.md.
 */
internal fun mediaWebViewAutofillIdChecks(seed: File) {
    // --- 818. M6, media WebView autofill
    // id lockdown, step 764
    // (docs/M6-MEDIA-WEBVIEW-AUTOFILL-ID.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview autofill id pinned") {
        count("setAutofillId(null)") == 1
    }
    check("media webview autofill id helper once") {
        count("private fun lockDownAutofillId(") == 1 &&
            count("lockDownAutofillId(") == 3
    }
    check("media webview autofill id both webviews") {
        count("lockDownAutofillId(webView)") == 1 &&
            count("lockDownAutofillId(transport)") == 1
    }
    check("media webview autofill id before script") {
        val lock = src.indexOf(
            "lockDownAutofillId(webView)\n" +
                "        // M6 step 765:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview autofill id transport pinned") {
        count(
            "lockDownAutofillId(transport)\n" +
                "                // M6 step 765:",
        ) == 1
    }
    check("media webview autofill id after fits system windows") {
        count(
            "lockDownFitsSystemWindows(webView)\n" +
                "        // M6 step 764:",
        ) == 1 &&
            count(
                "lockDownFitsSystemWindows(transport)\n" +
                    "                // M6 step 764:",
            ) == 1
    }
    check("media webview autofill id prior pins stand") {
        count("lockDownFitsSystemWindows(webView)") == 1 &&
            count("lockDownSystemUiVisibility(webView)") == 1 &&
            count("lockDownTransitionVisibility(webView)") == 1 &&
            count("lockDownVerticalScrollbarOverlay(webView)") == 1 &&
            count("lockDownHorizontalScrollbarOverlay(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview autofill id script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
