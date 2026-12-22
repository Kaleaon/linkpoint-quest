package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 696 (M6 step 642)
 * lives in its own file, like sections
 * 332-695. UNVERIFIED-ON-DEVICE.
 *
 * Survey: focusable. It was only set
 * lazily in deliverKey, so a theme or
 * platform style turning it off would
 * leave a laser tap on a page field
 * unable to take focus until the first
 * key arrived. lockDownFocusable pins
 * isFocusable and isFocusableInTouchMode
 * on at creation on the standing WebView
 * and the new-window transport; taps,
 * drag-scroll and typing work as before.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-FOCUSABLE.md.
 */
internal fun mediaWebViewFocusableChecks(seed: File) {
    // --- 696. M6, media WebView
    // focusable lockdown, step 642
    // (docs/M6-MEDIA-WEBVIEW-FOCUSABLE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview focusable pinned") {
        count("\n        webView.isFocusable = true") == 1 &&
            count(
                "\n        webView.isFocusableInTouchMode = true",
            ) == 1
    }
    check("media webview focusable helper once") {
        count("private fun lockDownFocusable(") == 1 &&
            count("lockDownFocusable") == 3
    }
    check("media webview focusable both webviews") {
        count("lockDownFocusable(webView)") == 1 &&
            count("lockDownFocusable(transport)") == 1
    }
    check("media webview focusable before script") {
        val lock = src.indexOf(
            "lockDownFocusable(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview focusable transport pinned") {
        count(
            "lockDownFocusable(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview focusable after clickable") {
        count(
            "lockDownClickable(webView)\n" +
                "        // M6 step 642:",
        ) == 1 &&
            count(
                "lockDownClickable(transport)\n" +
                    "                // M6 step 642:",
            ) == 1
    }
    check("media webview focusable prior pins stand") {
        count("lockDownClickable(webView)") == 1 &&
            count("lockDownClickable(transport)") == 1 &&
            count("decoder.webView.isFocusable = true") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview focusable script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
