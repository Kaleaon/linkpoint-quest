package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 738 (M6 step 684)
 * lives in its own file, like sections
 * 332-737. UNVERIFIED-ON-DEVICE.
 *
 * Survey: foreground tint mode. It was
 * unset anywhere in the media source,
 * so a theme or platform style setting
 * android:foregroundTintMode could
 * choose how a tint blends over the
 * media container the wearer never
 * chose, even though the foreground
 * and its tint list are pinned to
 * null. lockDownForegroundTintMode
 * pins the tint mode to null on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-FOREGROUND-TINT-MODE.md.
 */
internal fun mediaWebViewForegroundTintModeChecks(seed: File) {
    // --- 738. M6, media WebView foreground
    // tint mode lockdown, step 684
    // (docs/M6-MEDIA-WEBVIEW-FOREGROUND-TINT-MODE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview foreground tint mode pinned") {
        count("webView.foregroundTintMode = null") == 1
    }
    check("media webview foreground tint mode helper once") {
        count("private fun lockDownForegroundTintMode(") == 1 &&
            count("lockDownForegroundTintMode") == 3
    }
    check("media webview foreground tint mode both webviews") {
        count("lockDownForegroundTintMode(webView)") == 1 &&
            count("lockDownForegroundTintMode(transport)") == 1
    }
    check("media webview foreground tint mode before script") {
        val lock = src.indexOf(
            "lockDownForegroundTintMode(webView)\n" +
                "        // M6 step 685:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview foreground tint mode transport pinned") {
        count(
            "lockDownForegroundTintMode(transport)\n" +
                "                // M6 step 685:",
        ) == 1
    }
    check("media webview foreground tint mode after background tint mode") {
        count(
            "lockDownBackgroundTintMode(webView)\n" +
                "        // M6 step 684:",
        ) == 1 &&
            count(
                "lockDownBackgroundTintMode(transport)\n" +
                    "                // M6 step 684:",
            ) == 1
    }
    check("media webview foreground tint mode prior pins stand") {
        count("lockDownBackgroundTintList(webView)") == 1 &&
            count("lockDownForegroundTintList(webView)") == 1 &&
            count("lockDownBackgroundTintMode(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview foreground tint mode script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
