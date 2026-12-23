package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 737 (M6 step 683)
 * lives in its own file, like sections
 * 332-736. UNVERIFIED-ON-DEVICE.
 *
 * Survey: background tint mode. It was
 * unset anywhere in the media source,
 * so a theme or platform style setting
 * android:backgroundTintMode could
 * choose how a tint blends over the
 * media container the wearer never
 * chose, even though the background
 * and its tint list are pinned to
 * null. lockDownBackgroundTintMode
 * pins the tint mode to null on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-BACKGROUND-TINT-MODE.md.
 */
internal fun mediaWebViewBackgroundTintModeChecks(seed: File) {
    // --- 737. M6, media WebView background
    // tint mode lockdown, step 683
    // (docs/M6-MEDIA-WEBVIEW-BACKGROUND-TINT-MODE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview background tint mode pinned") {
        count("webView.backgroundTintMode = null") == 1
    }
    check("media webview background tint mode helper once") {
        count("private fun lockDownBackgroundTintMode(") == 1 &&
            count("lockDownBackgroundTintMode") == 3
    }
    check("media webview background tint mode both webviews") {
        count("lockDownBackgroundTintMode(webView)") == 1 &&
            count("lockDownBackgroundTintMode(transport)") == 1
    }
    check("media webview background tint mode before script") {
        val lock = src.indexOf(
            "lockDownBackgroundTintMode(webView)\n" +
                "        // M6 step 684:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview background tint mode transport pinned") {
        count(
            "lockDownBackgroundTintMode(transport)\n" +
                "                // M6 step 684:",
        ) == 1
    }
    check("media webview background tint mode after foreground tint") {
        count(
            "lockDownForegroundTintList(webView)\n" +
                "        // M6 step 683:",
        ) == 1 &&
            count(
                "lockDownForegroundTintList(transport)\n" +
                    "                // M6 step 683:",
            ) == 1
    }
    check("media webview background tint mode prior pins stand") {
        count("lockDownBackgroundTintList(webView)") == 1 &&
            count("lockDownBackgroundTintList(transport)") == 1 &&
            count("lockDownForegroundTintList(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview background tint mode script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
