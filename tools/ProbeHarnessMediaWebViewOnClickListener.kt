package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 781 (M6 step 727)
 * lives in its own file, like sections
 * 332-780. UNVERIFIED-ON-DEVICE.
 *
 * Survey: click listener. It was
 * unset anywhere in the media
 * source, so nothing refused a
 * listener that would receive the
 * container's clicks for code the
 * wearer never chose; the touch
 * listener pin (726) and the
 * clickable pin did not cover
 * it. lockDownOnClickListener pins
 * it to null (the default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-ON-CLICK-LISTENER.md.
 */
internal fun mediaWebViewOnClickListenerChecks(seed: File) {
    // --- 781. M6, media WebView
    // on-click-listener lockdown,
    // step 727
    // (docs/M6-MEDIA-WEBVIEW-ON-CLICK-LISTENER.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview click listener pinned") {
        count("webView.setOnClickListener(null)") == 1 &&
            count("setOnClickListener") == 1
    }
    check("media webview click listener helper once") {
        count("private fun lockDownOnClickListener(") == 1 &&
            count("lockDownOnClickListener") == 3
    }
    check("media webview click listener both webviews") {
        count("lockDownOnClickListener(webView)") == 1 &&
            count("lockDownOnClickListener(transport)") == 1
    }
    check("media webview click listener before script") {
        val lock = src.indexOf(
            "lockDownOnClickListener(webView)\n" +
                "        // M6 step 728:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview click listener transport pinned") {
        count(
            "lockDownOnClickListener(transport)\n" +
                "                // M6 step 728:",
        ) == 1
    }
    check("media webview click listener after touch") {
        count(
            "lockDownOnTouchListener(webView)\n" +
                "        // M6 step 727:",
        ) == 1 &&
            count(
                "lockDownOnTouchListener(transport)\n" +
                    "                // M6 step 727:",
            ) == 1
    }
    check("media webview click listener prior pins stand") {
        count("lockDownOnTouchListener(webView)") == 1 &&
            count("lockDownOnScrollChangeListener(webView)") == 1 &&
            count("lockDownClickable(webView)") == 1 &&
            count("lockDownAutofill(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview click listener script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
