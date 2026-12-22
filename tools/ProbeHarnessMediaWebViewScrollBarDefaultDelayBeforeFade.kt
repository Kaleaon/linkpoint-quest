package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 730 (M6 step 676)
 * lives in its own file, like sections
 * 332-729. UNVERIFIED-ON-DEVICE.
 *
 * Survey: scroll bar default delay
 * before fade. It was unset anywhere
 * in the media source, so a theme or
 * platform style setting
 * android:scrollbarDefaultDelayBeforeFade
 * could hold a bar over the media
 * page edge the wearer never chose,
 * even though ScrollBarFadeDuration
 * (675) pinned the fade itself to
 * zero.
 * lockDownScrollBarDefaultDelayBeforeFade
 * pins the delay to zero on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-SCROLL-BAR-DEFAULT-DELAY-BEFORE-FADE.md.
 */
internal fun mediaWebViewScrollBarDefaultDelayBeforeFadeChecks(seed: File) {
    // --- 730. M6, media WebView scroll bar
    // default delay before fade lockdown,
    // step 676
    // (docs/M6-MEDIA-WEBVIEW-SCROLL-BAR-DEFAULT-DELAY-BEFORE-FADE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview scroll bar default delay before fade pinned") {
        count("webView.setScrollBarDefaultDelayBeforeFade(0)") == 1
    }
    check("media webview scroll bar default delay before fade helper once") {
        count("private fun lockDownScrollBarDefaultDelayBeforeFade(") == 1 &&
            count("lockDownScrollBarDefaultDelayBeforeFade") == 3
    }
    check("media webview scroll bar default delay before fade both webviews") {
        count("lockDownScrollBarDefaultDelayBeforeFade(webView)") == 1 &&
            count("lockDownScrollBarDefaultDelayBeforeFade(transport)") == 1
    }
    check("media webview scroll bar default delay before fade before script") {
        val lock = src.indexOf(
            "lockDownScrollBarDefaultDelayBeforeFade(webView)\n" +
                "        // M6 step 677:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview scroll bar default delay before fade transport pinned") {
        count(
            "lockDownScrollBarDefaultDelayBeforeFade(transport)\n" +
                "                // M6 step 677:",
        ) == 1
    }
    check("media webview scroll bar default delay before fade after fade duration") {
        count(
            "lockDownScrollBarFadeDuration(webView)\n" +
                "        // M6 step 676:",
        ) == 1 &&
            count(
                "lockDownScrollBarFadeDuration(transport)\n" +
                    "                // M6 step 676:",
            ) == 1
    }
    check("media webview scroll bar default delay before fade prior pins stand") {
        count("lockDownScrollBarFadeDuration(webView)") == 1 &&
            count("lockDownScrollBarFadeDuration(transport)") == 1 &&
            count("lockDownScrollChrome(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview scroll bar default delay before fade script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
