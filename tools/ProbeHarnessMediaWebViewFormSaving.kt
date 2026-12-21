package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 647 (M6 step 593)
 * lives in its own file, like sections
 * 332-646. UNVERIFIED-ON-DEVICE.
 *
 * Survey: saved form data / passwords,
 * the remainder step 592 left. The
 * standing media WebView kept the
 * platform saving defaults, so what
 * the wearer typed into an
 * object-owner page's form could be
 * saved by the WebView and suggested
 * back on a later face or page.
 * lockDownFormSaving now turns form
 * saving and password saving off on
 * the standing WebView and the
 * new-window transport; typing and
 * submitting work as before.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-FORM-SAVING.md.
 */
internal fun mediaWebViewFormSavingChecks(seed: File) {
    // --- 647. M6, media WebView form
    // saving lockdown, step 593
    // (docs/M6-MEDIA-WEBVIEW-FORM-SAVING.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview form saving refused") {
        count("settings.saveFormData = false") == 1 &&
            count("saveFormData = true") == 0
    }
    check("media webview password saving refused") {
        count("settings.savePassword = false") == 1 &&
            count("savePassword = true") == 0
    }
    check("media webview form helper defined once") {
        count("private fun lockDownFormSaving(") == 1
    }
    check("media webview form lockdown both webviews") {
        count("lockDownFormSaving(webView)") == 1 &&
            count("lockDownFormSaving(transport)") == 1
    }
    check("media webview form lockdown before script") {
        val lock = src.indexOf("lockDownFormSaving(webView)")
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview form only two webviews created") {
        count("WebView(context)") == 2
    }
    check("media webview typing dispatch unchanged") {
        count("decoder.webView.dispatchKeyEvent(event)") == 1
    }
    check("media webview script and storage unchanged") {
        count("settings.javaScriptEnabled = true") == 1 &&
            count("settings.domStorageEnabled = true") == 1
    }
}
