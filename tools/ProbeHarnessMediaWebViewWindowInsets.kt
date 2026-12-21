package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 675 (M6 step 621)
 * lives in its own file, like sections
 * 332-674. UNVERIFIED-ON-DEVICE.
 *
 * Survey: window insets, the flat-chrome
 * path steps 617-620 left. Scroll-
 * container panning and flat pointer
 * motion are refused, but window insets
 * are a separate platform path: a flat
 * window's status-bar or IME insets
 * could pad the page inside its prim
 * face — chrome geometry the wearer
 * never asked for, since no flat window
 * frames this view.
 * lockDownWindowInsets now refuses
 * system-window fitting and passes
 * insets through unapplied on the
 * standing WebView and the new-window
 * transport; taps, drag-scroll and
 * typing work as before. Shell-owned,
 * no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-WINDOW-INSETS.md.
 */
internal fun mediaWebViewWindowInsetsChecks(seed: File) {
    // --- 675. M6, media WebView window
    // insets lockdown, step 621
    // (docs/M6-MEDIA-WEBVIEW-WINDOW-INSETS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview window insets refused") {
        count("webView.fitsSystemWindows = false") == 1 &&
            count(
                "webView.setOnApplyWindowInsetsListener { _, insets -> insets }",
            ) == 1
    }
    check("media webview window insets never fitted") {
        count("fitsSystemWindows") == 1 &&
            count("setOnApplyWindowInsetsListener") == 1
    }
    check("media webview window insets helper once") {
        count("private fun lockDownWindowInsets(") == 1
    }
    check("media webview window insets both webviews") {
        count("lockDownWindowInsets(webView)") == 1 &&
            count("lockDownWindowInsets(transport)") == 1
    }
    check("media webview window insets before script") {
        val lock = src.indexOf(
            "lockDownWindowInsets(webView)\n" +
                "        // M6 step 622:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview window insets transport pinned") {
        count(
            "lockDownWindowInsets(transport)\n" +
                "                // M6 step 622:",
        ) == 1
    }
    check("media webview window insets prior pins stand") {
        count("lockDownCapturedPointer(webView)") == 1 &&
            count("lockDownCapturedPointer(transport)") == 1 &&
            count("lockDownHover(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview window insets script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
