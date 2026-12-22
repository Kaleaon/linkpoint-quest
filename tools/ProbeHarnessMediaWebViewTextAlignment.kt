package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 720 (M6 step 666)
 * lives in its own file, like sections
 * 332-719. UNVERIFIED-ON-DEVICE.
 *
 * Survey: text alignment.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:textAlignment could
 * force the media container's text into
 * an alignment the wearer never chose.
 * lockDownTextAlignment pins
 * textAlignment to
 * View.TEXT_ALIGNMENT_INHERIT on the
 * standing WebView and the new-window
 * transport; alignment inherits from
 * the viewer as authored.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-TEXT-ALIGNMENT.md.
 */
internal fun mediaWebViewTextAlignmentChecks(seed: File) {
    // --- 720. M6, media WebView text
    // alignment lockdown, step 666
    // (docs/M6-MEDIA-WEBVIEW-TEXT-ALIGNMENT.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview text alignment pinned") {
        count("webView.textAlignment =") == 1 &&
            count("View.TEXT_ALIGNMENT_INHERIT") == 1
    }
    check("media webview text alignment helper once") {
        count("private fun lockDownTextAlignment(") == 1 &&
            count("lockDownTextAlignment") == 3
    }
    check("media webview text alignment both webviews") {
        count("lockDownTextAlignment(webView)") == 1 &&
            count("lockDownTextAlignment(transport)") == 1
    }
    check("media webview text alignment before script") {
        val lock = src.indexOf(
            "lockDownTextAlignment(webView)\n" +
                "        // M6 step 667:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview text alignment transport pinned") {
        count(
            "lockDownTextAlignment(transport)\n" +
                "                // M6 step 667:",
        ) == 1
    }
    check("media webview text alignment after text direction") {
        count(
            "lockDownTextDirection(webView)\n" +
                "        // M6 step 666:",
        ) == 1 &&
            count(
                "lockDownTextDirection(transport)\n" +
                    "                // M6 step 666:",
            ) == 1
    }
    check("media webview text alignment prior pins stand") {
        count("lockDownTextDirection(webView)") == 1 &&
            count("lockDownTextDirection(transport)") == 1 &&
            count("lockDownLayoutDirection(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview text alignment script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
