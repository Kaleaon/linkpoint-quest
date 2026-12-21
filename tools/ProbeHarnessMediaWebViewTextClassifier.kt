package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 657 (M6 step 603)
 * lives in its own file, like sections
 * 332-656. UNVERIFIED-ON-DEVICE.
 *
 * Survey: platform text classifier, the
 * remainder step 602 left. That step
 * removed the action-mode menu items,
 * but the text classifier is a separate
 * reader: on selection it receives the
 * selected page or typed text (and
 * surrounding context) to classify
 * entities and suggest actions, outside
 * the page and outside VR.
 * lockDownTextClassifier now pins
 * TextClassifier.NO_OP on the standing
 * WebView and the new-window transport;
 * selection, taps, drag and typing
 * unchanged, with no smart-selection
 * suggestions. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-TEXT-CLASSIFIER.md.
 */
internal fun mediaWebViewTextClassifierChecks(seed: File) {
    // --- 657. M6, media WebView text
    // classifier lockdown, step 603
    // (docs/M6-MEDIA-WEBVIEW-TEXT-CLASSIFIER.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview text classifier noop pinned") {
        count("setTextClassifier(TextClassifier.NO_OP)") == 1
    }
    check("media webview text classifier import once") {
        count(
            "import android.view.textclassifier.TextClassifier",
        ) == 1
    }
    check("media webview text classifier never default") {
        count("getTextClassifier") == 0 &&
            count("TextClassifierManager") == 0
    }
    check("media webview text classifier helper once") {
        count("private fun lockDownTextClassifier(") == 1
    }
    check("media webview text classifier both webviews") {
        count("lockDownTextClassifier(webView)") == 1 &&
            count("lockDownTextClassifier(transport)") == 1
    }
    check("media webview text classifier before script") {
        val lock = src.indexOf(
            "lockDownTextClassifier(webView)",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview text classifier prior pins stand") {
        count("lockDownActionModeMenu(webView)") == 1 &&
            count("lockDownActionModeMenu(transport)") == 1 &&
            count("lockDownLongPress(webView)") == 1
    }
    check("media webview text classifier script unchanged") {
        count("settings.javaScriptEnabled = true") == 1 &&
            count("settings.domStorageEnabled = true") == 1 &&
            count("WebView(context)") == 2
    }
}
