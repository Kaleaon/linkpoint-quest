package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 721 (M6 step 667)
 * lives in its own file, like sections
 * 332-720. UNVERIFIED-ON-DEVICE.
 *
 * Survey: state description.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:stateDescription
 * could make accessibility announce a
 * state for the media container the
 * wearer never chose.
 * lockDownStateDescription pins
 * stateDescription to null on the
 * standing WebView and the new-window
 * transport; no state is announced
 * for the container.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-STATE-DESCRIPTION.md.
 */
internal fun mediaWebViewStateDescriptionChecks(seed: File) {
    // --- 721. M6, media WebView state
    // description lockdown, step 667
    // (docs/M6-MEDIA-WEBVIEW-STATE-DESCRIPTION.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview state description pinned") {
        count("webView.stateDescription = null") == 1
    }
    check("media webview state description helper once") {
        count("private fun lockDownStateDescription(") == 1 &&
            count("lockDownStateDescription") == 3
    }
    check("media webview state description both webviews") {
        count("lockDownStateDescription(webView)") == 1 &&
            count("lockDownStateDescription(transport)") == 1
    }
    check("media webview state description before script") {
        val lock = src.indexOf(
            "lockDownStateDescription(webView)\n" +
                "        // M6 step 668:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview state description transport pinned") {
        count(
            "lockDownStateDescription(transport)\n" +
                "                // M6 step 668:",
        ) == 1
    }
    check("media webview state description after text alignment") {
        count(
            "lockDownTextAlignment(webView)\n" +
                "        // M6 step 667:",
        ) == 1 &&
            count(
                "lockDownTextAlignment(transport)\n" +
                    "                // M6 step 667:",
            ) == 1
    }
    check("media webview state description prior pins stand") {
        count("lockDownTextAlignment(webView)") == 1 &&
            count("lockDownTextAlignment(transport)") == 1 &&
            count("lockDownTextDirection(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview state description script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
