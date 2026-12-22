package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 731 (M6 step 677)
 * lives in its own file, like sections
 * 332-730. UNVERIFIED-ON-DEVICE.
 *
 * Survey: vertical scrollbar thumb
 * drawable. It was unset anywhere in
 * the media source, so a theme or
 * platform style setting
 * android:scrollbarThumbVertical could
 * draw a thumb over the media page
 * edge the wearer never chose, even
 * though ScrollBarDefaultDelayBeforeFade
 * (676) pinned the fade delay to zero.
 * lockDownVerticalScrollbarThumbDrawable
 * pins the thumb drawable to null on
 * the standing WebView and the
 * new-window transport. Shell-owned,
 * no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-VERTICAL-SCROLLBAR-THUMB-DRAWABLE.md.
 */
internal fun mediaWebViewVerticalScrollbarThumbDrawableChecks(seed: File) {
    // --- 731. M6, media WebView vertical
    // scrollbar thumb drawable lockdown,
    // step 677
    // (docs/M6-MEDIA-WEBVIEW-VERTICAL-SCROLLBAR-THUMB-DRAWABLE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview vertical scrollbar thumb drawable pinned") {
        count("webView.setVerticalScrollbarThumbDrawable(null)") == 1
    }
    check("media webview vertical scrollbar thumb drawable helper once") {
        count("private fun lockDownVerticalScrollbarThumbDrawable(") == 1 &&
            count("lockDownVerticalScrollbarThumbDrawable") == 3
    }
    check("media webview vertical scrollbar thumb drawable both webviews") {
        count("lockDownVerticalScrollbarThumbDrawable(webView)") == 1 &&
            count("lockDownVerticalScrollbarThumbDrawable(transport)") == 1
    }
    check("media webview vertical scrollbar thumb drawable before script") {
        val lock = src.indexOf(
            "lockDownVerticalScrollbarThumbDrawable(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview vertical scrollbar thumb drawable transport pinned") {
        count(
            "lockDownVerticalScrollbarThumbDrawable(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview vertical scrollbar thumb drawable after default delay") {
        count(
            "lockDownScrollBarDefaultDelayBeforeFade(webView)\n" +
                "        // M6 step 677:",
        ) == 1 &&
            count(
                "lockDownScrollBarDefaultDelayBeforeFade(transport)\n" +
                    "                // M6 step 677:",
            ) == 1
    }
    check("media webview vertical scrollbar thumb drawable prior pins stand") {
        count("lockDownScrollBarDefaultDelayBeforeFade(webView)") == 1 &&
            count("lockDownScrollBarDefaultDelayBeforeFade(transport)") == 1 &&
            count("lockDownScrollChrome(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview vertical scrollbar thumb drawable script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
