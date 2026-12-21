package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 658 (M6 step 604)
 * lives in its own file, like sections
 * 332-657. UNVERIFIED-ON-DEVICE.
 *
 * Survey: platform click sound and
 * haptic feedback, the remainder steps
 * 598-603 left. A laser tap reaches the
 * media WebView as a synthesised touch,
 * and the platform view defaults answer
 * touches with a click sound and haptic
 * feedback — flat-device feedback for a
 * controller-ray interaction.
 * lockDownFeedback now pins both off on
 * the standing WebView and the
 * new-window transport; taps, drag,
 * typing and page audio unchanged.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-FEEDBACK.md.
 */
internal fun mediaWebViewFeedbackChecks(seed: File) {
    // --- 658. M6, media WebView feedback
    // lockdown, step 604
    // (docs/M6-MEDIA-WEBVIEW-FEEDBACK.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview feedback sound off pinned") {
        count("isSoundEffectsEnabled = false") == 1
    }
    check("media webview feedback haptic off pinned") {
        count("isHapticFeedbackEnabled = false") == 1
    }
    check("media webview feedback never re-enabled") {
        count("isSoundEffectsEnabled = true") == 0 &&
            count("isHapticFeedbackEnabled = true") == 0 &&
            count("playSoundEffect") == 0 &&
            count("performHapticFeedback") == 0
    }
    check("media webview feedback helper once") {
        count("private fun lockDownFeedback(") == 1
    }
    check("media webview feedback both webviews") {
        count("lockDownFeedback(webView)") == 1 &&
            count("lockDownFeedback(transport)") == 1
    }
    check("media webview feedback before script") {
        val lock = src.indexOf(
            "lockDownFeedback(webView)",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview feedback prior pins stand") {
        count("lockDownTextClassifier(webView)") == 1 &&
            count("lockDownTextClassifier(transport)") == 1 &&
            count("lockDownLongPress(webView)") == 1
    }
    check("media webview feedback script unchanged") {
        count("settings.javaScriptEnabled = true") == 1 &&
            count("settings.domStorageEnabled = true") == 1 &&
            count("WebView(context)") == 2
    }
}
