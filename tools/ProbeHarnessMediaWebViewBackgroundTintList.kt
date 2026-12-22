package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 735 (M6 step 681)
 * lives in its own file, like sections
 * 332-734. UNVERIFIED-ON-DEVICE.
 *
 * Survey: background tint list. It was
 * unset anywhere in the media source,
 * so a theme or platform style setting
 * android:backgroundTint could tint
 * the media container the wearer
 * never chose, even though the
 * background itself is pinned to null.
 * lockDownBackgroundTintList pins the
 * tint list to null on the standing
 * WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-BACKGROUND-TINT-LIST.md.
 */
internal fun mediaWebViewBackgroundTintListChecks(seed: File) {
    // --- 735. M6, media WebView background
    // tint list lockdown, step 681
    // (docs/M6-MEDIA-WEBVIEW-BACKGROUND-TINT-LIST.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview background tint list pinned") {
        count("webView.backgroundTintList = null") == 1
    }
    check("media webview background tint list helper once") {
        count("private fun lockDownBackgroundTintList(") == 1 &&
            count("lockDownBackgroundTintList") == 3
    }
    check("media webview background tint list both webviews") {
        count("lockDownBackgroundTintList(webView)") == 1 &&
            count("lockDownBackgroundTintList(transport)") == 1
    }
    check("media webview background tint list before script") {
        val lock = src.indexOf(
            "lockDownBackgroundTintList(webView)\n" +
                "        // M6 step 682:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview background tint list transport pinned") {
        count(
            "lockDownBackgroundTintList(transport)\n" +
                "                // M6 step 682:",
        ) == 1
    }
    check("media webview background tint list after horizontal track") {
        count(
            "lockDownHorizontalScrollbarTrackDrawable(webView)\n" +
                "        // M6 step 681:",
        ) == 1 &&
            count(
                "lockDownHorizontalScrollbarTrackDrawable(transport)\n" +
                    "                // M6 step 681:",
            ) == 1
    }
    check("media webview background tint list prior pins stand") {
        count("lockDownHorizontalScrollbarTrackDrawable(webView)") == 1 &&
            count("lockDownHorizontalScrollbarTrackDrawable(transport)") == 1 &&
            count("lockDownBackground(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview background tint list script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
