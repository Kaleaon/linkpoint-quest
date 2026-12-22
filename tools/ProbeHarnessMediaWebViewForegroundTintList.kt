package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 736 (M6 step 682)
 * lives in its own file, like sections
 * 332-735. UNVERIFIED-ON-DEVICE.
 *
 * Survey: foreground tint list. It was
 * unset anywhere in the media source,
 * so a theme or platform style setting
 * android:foregroundTint could tint
 * the media container the wearer
 * never chose, even though the
 * foreground itself is pinned to null.
 * lockDownForegroundTintList pins the
 * tint list to null on the standing
 * WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-FOREGROUND-TINT-LIST.md.
 */
internal fun mediaWebViewForegroundTintListChecks(seed: File) {
    // --- 736. M6, media WebView foreground
    // tint list lockdown, step 682
    // (docs/M6-MEDIA-WEBVIEW-FOREGROUND-TINT-LIST.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview foreground tint list pinned") {
        count("webView.foregroundTintList = null") == 1
    }
    check("media webview foreground tint list helper once") {
        count("private fun lockDownForegroundTintList(") == 1 &&
            count("lockDownForegroundTintList") == 3
    }
    check("media webview foreground tint list both webviews") {
        count("lockDownForegroundTintList(webView)") == 1 &&
            count("lockDownForegroundTintList(transport)") == 1
    }
    check("media webview foreground tint list before script") {
        val lock = src.indexOf(
            "lockDownForegroundTintList(webView)\n" +
                "        // M6 step 683:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview foreground tint list transport pinned") {
        count(
            "lockDownForegroundTintList(transport)\n" +
                "                // M6 step 683:",
        ) == 1
    }
    check("media webview foreground tint list after background tint") {
        count(
            "lockDownBackgroundTintList(webView)\n" +
                "        // M6 step 682:",
        ) == 1 &&
            count(
                "lockDownBackgroundTintList(transport)\n" +
                    "                // M6 step 682:",
            ) == 1
    }
    check("media webview foreground tint list prior pins stand") {
        count("lockDownBackgroundTintList(webView)") == 1 &&
            count("lockDownBackgroundTintList(transport)") == 1 &&
            count("lockDownForeground(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview foreground tint list script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
