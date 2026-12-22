package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 732 (M6 step 678)
 * lives in its own file, like sections
 * 332-731. UNVERIFIED-ON-DEVICE.
 *
 * Survey: horizontal scrollbar thumb
 * drawable. It was unset anywhere in
 * the media source, so a theme or
 * platform style setting
 * android:scrollbarThumbHorizontal could
 * draw a thumb over the media page
 * edge the wearer never chose, even
 * though VerticalScrollbarThumbDrawable
 * (677) pinned the vertical thumb to null.
 * lockDownHorizontalScrollbarThumbDrawable
 * pins the thumb drawable to null on
 * the standing WebView and the
 * new-window transport. Shell-owned,
 * no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-HORIZONTAL-SCROLLBAR-THUMB-DRAWABLE.md.
 */
internal fun mediaWebViewHorizontalScrollbarThumbDrawableChecks(seed: File) {
    // --- 732. M6, media WebView horizontal
    // scrollbar thumb drawable lockdown,
    // step 678
    // (docs/M6-MEDIA-WEBVIEW-HORIZONTAL-SCROLLBAR-THUMB-DRAWABLE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview horizontal scrollbar thumb drawable pinned") {
        count("webView.setHorizontalScrollbarThumbDrawable(null)") == 1
    }
    check("media webview horizontal scrollbar thumb drawable helper once") {
        count("private fun lockDownHorizontalScrollbarThumbDrawable(") == 1 &&
            count("lockDownHorizontalScrollbarThumbDrawable") == 3
    }
    check("media webview horizontal scrollbar thumb drawable both webviews") {
        count("lockDownHorizontalScrollbarThumbDrawable(webView)") == 1 &&
            count("lockDownHorizontalScrollbarThumbDrawable(transport)") == 1
    }
    check("media webview horizontal scrollbar thumb drawable before script") {
        val lock = src.indexOf(
            "lockDownHorizontalScrollbarThumbDrawable(webView)\n" +
                "        // M6 step 679:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview horizontal scrollbar thumb drawable transport pinned") {
        count(
            "lockDownHorizontalScrollbarThumbDrawable(transport)\n" +
                "                // M6 step 679:",
        ) == 1
    }
    check("media webview horizontal scrollbar thumb drawable after vertical thumb") {
        count(
            "lockDownVerticalScrollbarThumbDrawable(webView)\n" +
                "        // M6 step 678:",
        ) == 1 &&
            count(
                "lockDownVerticalScrollbarThumbDrawable(transport)\n" +
                    "                // M6 step 678:",
            ) == 1
    }
    check("media webview horizontal scrollbar thumb drawable prior pins stand") {
        count("lockDownVerticalScrollbarThumbDrawable(webView)") == 1 &&
            count("lockDownVerticalScrollbarThumbDrawable(transport)") == 1 &&
            count("lockDownScrollChrome(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview horizontal scrollbar thumb drawable script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
