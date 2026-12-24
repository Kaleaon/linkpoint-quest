package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 817 (M6 step 763)
 * lives in its own file, like sections
 * 332-816. UNVERIFIED-ON-DEVICE.
 *
 * Survey: fits-system-windows. It was
 * unset anywhere in the media source, so
 * nothing refused a preset
 * system-window insets fitting the
 * wearer never chose; the system UI
 * visibility pin (762) and the
 * window-insets listener pin did not
 * cover it.
 * lockDownFitsSystemWindows pins it off
 * (the platform default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-FITS-SYSTEM-WINDOWS.md.
 */
internal fun mediaWebViewFitsSystemWindowsChecks(seed: File) {
    // --- 817. M6, media WebView
    // fits-system-windows lockdown, step
    // 763
    // (docs/M6-MEDIA-WEBVIEW-FITS-SYSTEM-WINDOWS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview fits system windows pinned") {
        count("setFitsSystemWindows(false)") == 1
    }
    check("media webview fits system windows helper once") {
        count("private fun lockDownFitsSystemWindows(") == 1 &&
            count("lockDownFitsSystemWindows(") == 3
    }
    check("media webview fits system windows both webviews") {
        count("lockDownFitsSystemWindows(webView)") == 1 &&
            count("lockDownFitsSystemWindows(transport)") == 1
    }
    check("media webview fits system windows before script") {
        val lock = src.indexOf(
            "lockDownFitsSystemWindows(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview fits system windows transport pinned") {
        count(
            "lockDownFitsSystemWindows(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview fits system windows after system ui visibility") {
        count(
            "lockDownSystemUiVisibility(webView)\n" +
                "        // M6 step 763:",
        ) == 1 &&
            count(
                "lockDownSystemUiVisibility(transport)\n" +
                    "                // M6 step 763:",
            ) == 1
    }
    check("media webview fits system windows prior pins stand") {
        count("lockDownSystemUiVisibility(webView)") == 1 &&
            count("lockDownTransitionVisibility(webView)") == 1 &&
            count("lockDownVerticalScrollbarOverlay(webView)") == 1 &&
            count("lockDownHorizontalScrollbarOverlay(webView)") == 1 &&
            count("lockDownRendererPriorityPolicy(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview fits system windows script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
