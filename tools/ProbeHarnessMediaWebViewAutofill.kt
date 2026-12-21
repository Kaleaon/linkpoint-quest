package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 654 (M6 step 600)
 * lives in its own file, like sections
 * 332-653. UNVERIFIED-ON-DEVICE.
 *
 * Survey: Android Autofill, the
 * remainder step 593 left. That step
 * turned off the WebView's own form /
 * password saving, but the platform
 * Autofill framework is a separate
 * path that can offer to fill, and
 * ask to save, what the wearer types
 * into an object-owner page via the
 * VR keyboard. lockDownAutofill now
 * pins the whole subtree out of
 * Autofill on the standing WebView
 * and the new-window transport;
 * typing and submitting unchanged.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-AUTOFILL.md.
 */
internal fun mediaWebViewAutofillChecks(seed: File) {
    // --- 654. M6, media WebView
    // Autofill lockdown, step 600
    // (docs/M6-MEDIA-WEBVIEW-AUTOFILL.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview autofill excluded") {
        count(
            "View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS",
        ) == 1 &&
            count("importantForAutofill =") == 1
    }
    check("media webview autofill never auto") {
        count("IMPORTANT_FOR_AUTOFILL_AUTO") == 0 &&
            count("IMPORTANT_FOR_AUTOFILL_YES") == 0
    }
    check("media webview autofill helper once") {
        count("private fun lockDownAutofill(") == 1
    }
    check("media webview autofill both webviews") {
        count("lockDownAutofill(webView)") == 1 &&
            count("lockDownAutofill(transport)") == 1
    }
    check("media webview autofill before script") {
        val lock = src.indexOf(
            "lockDownAutofill(webView)",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview autofill only two webviews") {
        count("WebView(context)") == 2
    }
    check("media webview autofill keyboard stands") {
        count("settings.saveFormData = false") == 1 &&
            count("settings.savePassword = false") == 1
    }
    check("media webview autofill script unchanged") {
        count("settings.javaScriptEnabled = true") == 1 &&
            count("settings.domStorageEnabled = true") == 1
    }
}
