package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 695 (M6 step 641)
 * lives in its own file, like sections
 * 332-694. UNVERIFIED-ON-DEVICE.
 *
 * Survey: clickable. It was unset
 * anywhere in the media source, so a
 * theme or platform style turning it
 * off would leave the view not
 * consuming the laser tap's touch
 * sequence as a click. lockDownClickable
 * pins isClickable=true on the standing
 * WebView and the new-window transport;
 * taps, drag-scroll and typing work as
 * before. Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-CLICKABLE.md.
 */
internal fun mediaWebViewClickableChecks(seed: File) {
    // --- 695. M6, media WebView
    // clickable lockdown, step 641
    // (docs/M6-MEDIA-WEBVIEW-CLICKABLE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview clickable pinned") {
        count("webView.isClickable = true") == 1
    }
    check("media webview clickable helper once") {
        count("private fun lockDownClickable(") == 1 &&
            count("lockDownClickable") == 3
    }
    check("media webview clickable both webviews") {
        count("lockDownClickable(webView)") == 1 &&
            count("lockDownClickable(transport)") == 1
    }
    check("media webview clickable before script") {
        val lock = src.indexOf(
            "lockDownClickable(webView)\n" +
                "        // M6 step 642:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview clickable transport pinned") {
        count(
            "lockDownClickable(transport)\n" +
                "                // M6 step 642:",
        ) == 1
    }
    check("media webview clickable after state animator") {
        count(
            "lockDownStateListAnimator(webView)\n" +
                "        // M6 step 641:",
        ) == 1 &&
            count(
                "lockDownStateListAnimator(transport)\n" +
                    "                // M6 step 641:",
            ) == 1
    }
    check("media webview clickable prior pins stand") {
        count("lockDownStateListAnimator(webView)") == 1 &&
            count("lockDownStateListAnimator(transport)") == 1 &&
            count("lockDownVisibility(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview clickable script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
