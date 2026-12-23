package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 771 (M6 step 717)
 * lives in its own file, like sections
 * 332-770. UNVERIFIED-ON-DEVICE.
 *
 * Survey: allowed handwriting delegate
 * package. It was unset anywhere in
 * the media source, so a theme or
 * platform style setting
 * android:allowedHandwritingDelegatePackage
 * could name a package allowed to act
 * as the container's stylus
 * handwriting delegate in a way the
 * wearer never chose; the
 * handwriting-bounds pin (716) and
 * the auto-handwriting pin (615) did
 * not cover it.
 * lockDownAllowedHandwritingDelegatePackage
 * pins it to null (the platform
 * default, API 34+) on the standing
 * WebView and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-ALLOWED-HANDWRITING-DELEGATE-PACKAGE.md.
 */
internal fun mediaWebViewAllowedHandwritingDelegatePackageChecks(seed: File) {
    // --- 771. M6, media WebView
    // allowed-handwriting-delegate-package
    // lockdown, step 717
    // (docs/M6-MEDIA-WEBVIEW-ALLOWED-HANDWRITING-DELEGATE-PACKAGE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview allowed handwriting delegate package pinned") {
        count(
            "webView.setAllowedHandwritingDelegatePackage(\n" +
                "                null,",
        ) == 1 &&
            count("setAllowedHandwritingDelegatePackage") == 1 &&
            count("UPSIDE_DOWN_CAKE") == 4
    }
    check("media webview allowed handwriting delegate package helper once") {
        count("private fun lockDownAllowedHandwritingDelegatePackage(") == 1 &&
            count("lockDownAllowedHandwritingDelegatePackage") == 3
    }
    check("media webview allowed handwriting delegate package both webviews") {
        count("lockDownAllowedHandwritingDelegatePackage(webView)") == 1 &&
            count("lockDownAllowedHandwritingDelegatePackage(transport)") == 1
    }
    check("media webview allowed handwriting delegate package before script") {
        val lock = src.indexOf(
            "lockDownAllowedHandwritingDelegatePackage(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview allowed handwriting delegate package transport pinned") {
        count(
            "lockDownAllowedHandwritingDelegatePackage(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview allowed handwriting delegate package after handwriting bounds") {
        count(
            "lockDownHandwritingBounds(webView)\n" +
                "        // M6 step 717:",
        ) == 1 &&
            count(
                "lockDownHandwritingBounds(transport)\n" +
                    "                // M6 step 717:",
            ) == 1
    }
    check("media webview allowed handwriting delegate package prior pins stand") {
        count("lockDownAutofill(webView)") == 1 &&
            count("lockDownHandwriting(webView)") == 1 &&
            count("lockDownOverlappingRendering(webView)") == 1 &&
            count("lockDownHandwritingBounds(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview allowed handwriting delegate package script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
