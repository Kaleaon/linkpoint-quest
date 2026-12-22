package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 719 (M6 step 665)
 * lives in its own file, like sections
 * 332-718. UNVERIFIED-ON-DEVICE.
 *
 * Survey: text direction.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:textDirection could
 * force the media container's text into
 * an LTR or RTL direction the wearer
 * never chose.
 * lockDownTextDirection pins
 * textDirection to
 * View.TEXT_DIRECTION_INHERIT on the
 * standing WebView and the new-window
 * transport; text direction inherits
 * from the viewer as authored.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-TEXT-DIRECTION.md.
 */
internal fun mediaWebViewTextDirectionChecks(seed: File) {
    // --- 719. M6, media WebView text
    // direction lockdown, step 665
    // (docs/M6-MEDIA-WEBVIEW-TEXT-DIRECTION.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview text direction pinned") {
        count("webView.textDirection =") == 1 &&
            count("View.TEXT_DIRECTION_INHERIT") == 1
    }
    check("media webview text direction helper once") {
        count("private fun lockDownTextDirection(") == 1 &&
            count("lockDownTextDirection") == 3
    }
    check("media webview text direction both webviews") {
        count("lockDownTextDirection(webView)") == 1 &&
            count("lockDownTextDirection(transport)") == 1
    }
    check("media webview text direction before script") {
        val lock = src.indexOf(
            "lockDownTextDirection(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview text direction transport pinned") {
        count(
            "lockDownTextDirection(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview text direction after layout direction") {
        count(
            "lockDownLayoutDirection(webView)\n" +
                "        // M6 step 665:",
        ) == 1 &&
            count(
                "lockDownLayoutDirection(transport)\n" +
                    "                // M6 step 665:",
            ) == 1
    }
    check("media webview text direction prior pins stand") {
        count("lockDownLayoutDirection(webView)") == 1 &&
            count("lockDownLayoutDirection(transport)") == 1 &&
            count("lockDownTag(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview text direction script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
