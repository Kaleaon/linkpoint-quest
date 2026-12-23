package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 783 (M6 step 729)
 * lives in its own file, like sections
 * 332-782. UNVERIFIED-ON-DEVICE.
 *
 * Survey: focus change listener. It was
 * unset anywhere in the media
 * source, so nothing refused a
 * listener that would receive the
 * container's focus changes for code
 * the wearer never chose; the key
 * listener pin (728) and the
 * focusable pin did not cover
 * it. lockDownOnFocusChangeListener pins
 * it to null (the default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-ON-FOCUS-CHANGE-LISTENER.md.
 */
internal fun mediaWebViewOnFocusChangeListenerChecks(seed: File) {
    // --- 783. M6, media WebView
    // on-focus-change-listener lockdown,
    // step 729
    // (docs/M6-MEDIA-WEBVIEW-ON-FOCUS-CHANGE-LISTENER.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview focus change listener pinned") {
        count("webView.setOnFocusChangeListener(null)") == 1 &&
            count("setOnFocusChangeListener") == 1
    }
    check("media webview focus change listener helper once") {
        count("private fun lockDownOnFocusChangeListener(") == 1 &&
            count("lockDownOnFocusChangeListener") == 3
    }
    check("media webview focus change listener both webviews") {
        count("lockDownOnFocusChangeListener(webView)") == 1 &&
            count("lockDownOnFocusChangeListener(transport)") == 1
    }
    check("media webview focus change listener before script") {
        val lock = src.indexOf(
            "lockDownOnFocusChangeListener(webView)\n" +
                "        // M6 step 730:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview focus change listener transport pinned") {
        count(
            "lockDownOnFocusChangeListener(transport)\n" +
                "                // M6 step 730:",
        ) == 1
    }
    check("media webview focus change listener after key") {
        count(
            "lockDownOnKeyListener(webView)\n" +
                "        // M6 step 729:",
        ) == 1 &&
            count(
                "lockDownOnKeyListener(transport)\n" +
                    "                // M6 step 729:",
            ) == 1
    }
    check("media webview focus change listener prior pins stand") {
        count("lockDownOnKeyListener(webView)") == 1 &&
            count("lockDownOnClickListener(webView)") == 1 &&
            count("lockDownFocusable(webView)") == 1 &&
            count("lockDownAutofill(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview focus change listener script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
