package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 646 (M6 step 592)
 * lives in its own file, like sections
 * 332-645. UNVERIFIED-ON-DEVICE.
 *
 * Survey: mixed content / third-party
 * cookies, the remainder step 591 left.
 * The standing media WebView kept the
 * platform defaults, so an https
 * object-owner page could pull cleartext
 * subresources and embedded third
 * parties could set/read cookies through
 * the wearer's viewer.
 * lockDownNetworkPrivacy now pins
 * MIXED_CONTENT_NEVER_ALLOW and refuses
 * third-party cookies on the standing
 * WebView and the new-window transport;
 * first-party cookies and http pages
 * load as before. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-NETWORK-PRIVACY.md.
 */
internal fun mediaWebViewNetworkPrivacyChecks(seed: File) {
    // --- 646. M6, media WebView network
    // privacy lockdown, step 592
    // (docs/M6-MEDIA-WEBVIEW-NETWORK-PRIVACY.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview mixed content never allowed") {
        count("settings.mixedContentMode =") == 1 &&
            count("MIXED_CONTENT_NEVER_ALLOW") == 1 &&
            count("MIXED_CONTENT_ALWAYS_ALLOW") == 0 &&
            count("MIXED_CONTENT_COMPATIBILITY_MODE") == 0
    }
    check("media webview third party cookies refused") {
        count("setAcceptThirdPartyCookies(webView, false)") == 1 &&
            count("setAcceptThirdPartyCookies") == 1
    }
    check("media webview network privacy imports") {
        count("import android.webkit.CookieManager") == 1 &&
            count("import android.webkit.WebSettings") == 1
    }
    check("media webview network helper defined once") {
        count("private fun lockDownNetworkPrivacy(") == 1
    }
    check("media webview network lockdown both webviews") {
        count("lockDownNetworkPrivacy(webView)") == 1 &&
            count("lockDownNetworkPrivacy(transport)") == 1
    }
    check("media webview network lockdown before script") {
        val lock = src.indexOf("lockDownNetworkPrivacy(webView)")
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview only two webviews created") {
        count("WebView(context)") == 2
    }
    check("media webview first party and script unchanged") {
        count("setAcceptCookie(true)") == 1 &&
            count("settings.javaScriptEnabled = true") == 1 &&
            count("settings.domStorageEnabled = true") == 1
    }
}
