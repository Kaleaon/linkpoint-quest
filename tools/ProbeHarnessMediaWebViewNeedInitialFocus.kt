package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 819 (M6 step 765)
 * lives in its own file, like sections
 * 332-818. UNVERIFIED-ON-DEVICE.
 *
 * Survey: need-initial-focus. It was
 * unset anywhere in the media source, so
 * nothing refused a preset initial-focus
 * behaviour the wearer never chose; the
 * autofill id pin (764) and the focusable
 * pins did not cover it.
 * lockDownNeedInitialFocus pins it on
 * (the platform default) on the standing
 * WebView and the new-window transport.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-NEED-INITIAL-FOCUS.md.
 */
internal fun mediaWebViewNeedInitialFocusChecks(seed: File) {
    // --- 819. M6, media WebView
    // need-initial-focus lockdown, step 765
    // (docs/M6-MEDIA-WEBVIEW-NEED-INITIAL-FOCUS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview need initial focus pinned") {
        count("settings.setNeedInitialFocus(true)") == 1
    }
    check("media webview need initial focus helper once") {
        count("private fun lockDownNeedInitialFocus(") == 1 &&
            count("lockDownNeedInitialFocus(") == 3
    }
    check("media webview need initial focus both webviews") {
        count("lockDownNeedInitialFocus(webView)") == 1 &&
            count("lockDownNeedInitialFocus(transport)") == 1
    }
    check("media webview need initial focus before script") {
        val lock = src.indexOf(
            "lockDownNeedInitialFocus(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview need initial focus transport pinned") {
        count(
            "lockDownNeedInitialFocus(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview need initial focus after autofill id") {
        count(
            "lockDownAutofillId(webView)\n" +
                "        // M6 step 765:",
        ) == 1 &&
            count(
                "lockDownAutofillId(transport)\n" +
                    "                // M6 step 765:",
            ) == 1
    }
    check("media webview need initial focus prior pins stand") {
        count("lockDownAutofillId(webView)") == 1 &&
            count("lockDownFitsSystemWindows(webView)") == 1 &&
            count("lockDownSystemUiVisibility(webView)") == 1 &&
            count("lockDownTransitionVisibility(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview need initial focus script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
