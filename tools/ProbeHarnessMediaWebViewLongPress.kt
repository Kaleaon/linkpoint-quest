package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 652 (M6 step 598)
 * lives in its own file, like sections
 * 332-651. UNVERIFIED-ON-DEVICE.
 *
 * Survey: long-press, the remainder
 * steps 591-597 left. A held trigger
 * is a held touch, and past the
 * platform timeout that is a
 * long-press: text selection and a
 * flat action mode the wearer cannot
 * dismiss. lockDownLongPress now
 * pins long-click off and consumes
 * any routed long-click on the
 * standing WebView and the
 * new-window transport; taps,
 * drag-scroll and typing unchanged.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-LONG-PRESS.md.
 */
internal fun mediaWebViewLongPressChecks(seed: File) {
    // --- 652. M6, media WebView
    // long-press lockdown, step 598
    // (docs/M6-MEDIA-WEBVIEW-LONG-PRESS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview long press off") {
        count("isLongClickable = false") == 1 &&
            count("isLongClickable = true") == 0
    }
    check("media webview long press consumed") {
        count("setOnLongClickListener { true }") == 1
    }
    check("media webview long press helper once") {
        count("private fun lockDownLongPress(") == 1
    }
    check("media webview long press both webviews") {
        count("lockDownLongPress(webView)") == 1 &&
            count("lockDownLongPress(transport)") == 1
    }
    check("media webview long press before script") {
        val lock = src.indexOf(
            "lockDownLongPress(webView)",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview long press only two webviews") {
        count("WebView(context)") == 2
    }
    check("media webview long press touch stands") {
        count("decoder.webView.dispatchTouchEvent(event)") == 1
    }
    check("media webview long press script unchanged") {
        count("settings.javaScriptEnabled = true") == 1 &&
            count("settings.domStorageEnabled = true") == 1
    }
}
