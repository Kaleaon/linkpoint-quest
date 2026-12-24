package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 837 (M6 step 783)
 * lives in its own file, like sections
 * 332-836. UNVERIFIED-ON-DEVICE.
 *
 * Survey: background colour. It was
 * unset anywhere in the media source
 * (0 hits for setBackgroundColor), so
 * nothing refused a preset background
 * colour the wearer never chose; the
 * relative padding pin (782), the
 * background drawable pin (627) and
 * the drawing-cache background colour
 * pin did not cover the WebView's own
 * base background colour.
 * lockDownBackgroundColor pins it to
 * white (the platform default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-BACKGROUND-COLOR.md.
 */
internal fun mediaWebViewBackgroundColorChecks(
    seed: File,
) {
    // --- 837. M6, media WebView background
    // colour lockdown, step 783
    // (docs/M6-MEDIA-WEBVIEW-BACKGROUND-
    // COLOR.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview background color pinned") {
        count(".setBackgroundColor(") == 1 &&
            count("android.graphics.Color.WHITE") == 1
    }
    check("media webview background color helper once") {
        count(
            "private fun lockDownBackgroundColor(",
        ) == 1 &&
            count("lockDownBackgroundColor(") == 3
    }
    check("media webview background color both paths") {
        count(
            "lockDownBackgroundColor(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownBackgroundColor(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview background color before script") {
        val lock = src.indexOf(
            "lockDownBackgroundColor(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview background color transport pinned") {
        count(
            "lockDownPaddingRelative(transport)\n" +
                "                // M6 step 783:",
        ) == 1
    }
    check("media webview background color after padding relative") {
        count(
            "lockDownPaddingRelative(webView)\n" +
                "        // M6 step 783:",
        ) == 1 &&
            count(
                "lockDownPaddingRelative(transport)\n" +
                    "                // M6 step 783:",
            ) == 1
    }
    check("media webview background color prior pins stand") {
        count("lockDownPaddingRelative(") == 3 &&
            count("lockDownAcceptCookie()") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview background color script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
