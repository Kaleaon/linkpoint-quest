package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 773 (M6 step 719)
 * lives in its own file, like sections
 * 332-772. UNVERIFIED-ON-DEVICE.
 *
 * Survey: allowed handwriting
 * delegator package. It was unset
 * anywhere in the media source, so a
 * theme or platform style setting
 * android:allowedHandwritingDelegatorPackage
 * could name a package allowed to
 * delegate stylus handwriting to the
 * container in a way the wearer
 * never chose; the handwriting-
 * delegate mark pin (718) and the
 * allowed-delegate-package pin (717)
 * did not cover it.
 * lockDownAllowedHandwritingDelegatorPackage
 * pins it to null (the platform
 * default, API 34+) on the standing
 * WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-ALLOWED-HANDWRITING-DELEGATOR-PACKAGE.md.
 */
internal fun mediaWebViewAllowedHandwritingDelegatorPackageChecks(seed: File) {
    // --- 773. M6, media WebView
    // allowed-handwriting-delegator-
    // package lockdown, step 719
    // (docs/M6-MEDIA-WEBVIEW-ALLOWED-HANDWRITING-DELEGATOR-PACKAGE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview allowed handwriting delegator package pinned") {
        count(
            "webView.setAllowedHandwritingDelegatorPackage(\n" +
                "                null,",
        ) == 1 &&
            count("setAllowedHandwritingDelegatorPackage") == 1 &&
            count("UPSIDE_DOWN_CAKE") == 8
    }
    check("media webview allowed handwriting delegator package helper once") {
        count("private fun lockDownAllowedHandwritingDelegatorPackage(") == 1 &&
            count("lockDownAllowedHandwritingDelegatorPackage") == 3
    }
    check("media webview allowed handwriting delegator package both webviews") {
        count("lockDownAllowedHandwritingDelegatorPackage(webView)") == 1 &&
            count("lockDownAllowedHandwritingDelegatorPackage(transport)") == 1
    }
    check("media webview allowed handwriting delegator package before script") {
        val lock = src.indexOf(
            "lockDownAllowedHandwritingDelegatorPackage(webView)\n" +
                "        // M6 step 720:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview allowed handwriting delegator package transport pinned") {
        count(
            "lockDownAllowedHandwritingDelegatorPackage(transport)\n" +
                "                // M6 step 720:",
        ) == 1
    }
    check("media webview allowed handwriting delegator package after delegate mark") {
        count(
            "lockDownIsHandwritingDelegate(webView)\n" +
                "        // M6 step 719:",
        ) == 1 &&
            count(
                "lockDownIsHandwritingDelegate(transport)\n" +
                    "                // M6 step 719:",
            ) == 1
    }
    check("media webview allowed handwriting delegator package prior pins stand") {
        count("lockDownAutofill(webView)") == 1 &&
            count("lockDownHandwriting(webView)") == 1 &&
            count("lockDownHandwritingBounds(webView)") == 1 &&
            count("lockDownAllowedHandwritingDelegatePackage(webView)") == 1 &&
            count("lockDownIsHandwritingDelegate(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview allowed handwriting delegator package script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
