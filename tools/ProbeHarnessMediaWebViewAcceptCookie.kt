package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 835 (M6 step 781)
 * lives in its own file, like sections
 * 332-834. UNVERIFIED-ON-DEVICE.
 *
 * Survey: first-party cookie acceptance.
 * It was unset anywhere in the media
 * source, so nothing refused a preset
 * disabling of it the wearer never
 * chose; the file-scheme cookie pin
 * (780) and the third-party cookie pin
 * (592) did not cover it, and step 592
 * already relies on first-party cookies
 * working. lockDownAcceptCookie pins it
 * to true (the documented platform
 * default) on the standing WebView path
 * and the new-window transport path
 * (app-global, idempotent). Section 646's
 * first-party check now expects the pin.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-ACCEPT-COOKIE.md.
 */
internal fun mediaWebViewAcceptCookieChecks(
    seed: File,
) {
    // --- 835. M6, media WebView first-
    // party cookie acceptance lockdown,
    // step 781 (docs/M6-MEDIA-WEBVIEW-
    // ACCEPT-COOKIE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview accept cookie pinned") {
        count(".setAcceptCookie(true)") == 1 &&
            count("setAcceptCookie(false)") == 0
    }
    check("media webview accept cookie helper once") {
        count(
            "private fun lockDownAcceptCookie(",
        ) == 1 &&
            count("lockDownAcceptCookie(") == 3
    }
    check("media webview accept cookie both paths") {
        count(
            "lockDownAcceptCookie()\n" +
                "        // M6 step 782:",
        ) == 1 &&
            count(
                "lockDownAcceptCookie()\n" +
                    "                // M6 step 782:",
            ) == 1
    }
    check("media webview accept cookie before script") {
        val lock = src.indexOf(
            "lockDownAcceptCookie()\n" +
                "        // M6 step 782:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview accept cookie transport pinned") {
        count(
            "lockDownFileSchemeCookies()\n" +
                "                // M6 step 781:",
        ) == 1
    }
    check("media webview accept cookie after file scheme") {
        count(
            "lockDownFileSchemeCookies()\n" +
                "        // M6 step 781:",
        ) == 1 &&
            count(
                "lockDownFileSchemeCookies()\n" +
                    "                // M6 step 781:",
            ) == 1
    }
    check("media webview accept cookie prior pins stand") {
        count("lockDownFileSchemeCookies()") == 3 &&
            count("lockDownLightTouch(webView)") == 1 &&
            count(
                "setAcceptThirdPartyCookies(webView, false)",
            ) == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview accept cookie script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
