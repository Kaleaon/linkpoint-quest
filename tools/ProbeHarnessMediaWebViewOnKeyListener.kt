package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 782 (M6 step 728)
 * lives in its own file, like sections
 * 332-781. UNVERIFIED-ON-DEVICE.
 *
 * Survey: key listener. It was
 * unset anywhere in the media
 * source, so nothing refused a
 * listener that would receive the
 * container's key events for code
 * the wearer never chose; the click
 * listener pin (727) and the
 * focusable pin did not cover
 * it. lockDownOnKeyListener pins
 * it to null (the default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-ON-KEY-LISTENER.md.
 */
internal fun mediaWebViewOnKeyListenerChecks(seed: File) {
    // --- 782. M6, media WebView
    // on-key-listener lockdown,
    // step 728
    // (docs/M6-MEDIA-WEBVIEW-ON-KEY-LISTENER.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview key listener pinned") {
        count("webView.setOnKeyListener(null)") == 1 &&
            count("setOnKeyListener") == 1
    }
    check("media webview key listener helper once") {
        count("private fun lockDownOnKeyListener(") == 1 &&
            count("lockDownOnKeyListener") == 3
    }
    check("media webview key listener both webviews") {
        count("lockDownOnKeyListener(webView)") == 1 &&
            count("lockDownOnKeyListener(transport)") == 1
    }
    check("media webview key listener before script") {
        val lock = src.indexOf(
            "lockDownOnKeyListener(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview key listener transport pinned") {
        count(
            "lockDownOnKeyListener(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview key listener after click") {
        count(
            "lockDownOnClickListener(webView)\n" +
                "        // M6 step 728:",
        ) == 1 &&
            count(
                "lockDownOnClickListener(transport)\n" +
                    "                // M6 step 728:",
            ) == 1
    }
    check("media webview key listener prior pins stand") {
        count("lockDownOnClickListener(webView)") == 1 &&
            count("lockDownOnTouchListener(webView)") == 1 &&
            count("lockDownFocusable(webView)") == 1 &&
            count("lockDownAutofill(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview key listener script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
