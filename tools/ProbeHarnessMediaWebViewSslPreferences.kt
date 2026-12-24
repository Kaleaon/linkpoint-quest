package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 843 (M6 step 789)
 * lives in its own file, like sections
 * 332-842. UNVERIFIED-ON-DEVICE.
 *
 * Survey: stored SSL preferences.
 * SSL errors are already cancelled,
 * never proceeded past (step 430),
 * but the adjacent stored SSL
 * preferences were unset anywhere
 * in the media source (0 hits for
 * clearSslPreferences /
 * SslPreferences), so nothing
 * refused preset stored decisions
 * to proceed past certificate
 * errors the wearer never chose to
 * keep; the geolocation permissions
 * pin (788) did not cover it.
 * lockDownSslPreferences clears
 * them on the standing WebView
 * path and the new-window
 * transport path (idempotent).
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-SSL-PREFERENCES.md.
 */
internal fun mediaWebViewSslPreferencesChecks(
    seed: File,
) {
    // --- 843. M6, media WebView stored
    // SSL preferences lockdown,
    // step 789
    // (docs/M6-MEDIA-WEBVIEW-SSL-PREFERENCES.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview ssl prefs pinned") {
        count("clearSslPreferences()") == 1
    }
    check("media webview ssl prefs helper once") {
        count(
            "private fun lockDownSslPreferences(",
        ) == 1 &&
            count("lockDownSslPreferences(") == 3
    }
    check("media webview ssl prefs both paths") {
        count(
            "lockDownSslPreferences(webView)\n" +
                "        // M6 step 790:",
        ) == 1 &&
            count(
                "lockDownSslPreferences(transport)\n" +
                    "                // M6 step 790:",
            ) == 1
    }
    check("media webview ssl prefs before script") {
        val lock = src.indexOf(
            "lockDownSslPreferences(webView)\n" +
                "        // M6 step 790:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview ssl prefs transport pinned") {
        count(
            "lockDownGeolocationPermissions()\n" +
                "                // M6 step 789:",
        ) == 1
    }
    check("media webview ssl prefs after geolocation") {
        count(
            "lockDownGeolocationPermissions()\n" +
                "        // M6 step 789:",
        ) == 1 &&
            count(
                "lockDownGeolocationPermissions()\n" +
                    "                // M6 step 789:",
            ) == 1
    }
    check("media webview ssl prefs prior pins stand") {
        count("lockDownGeolocationPermissions()") == 3 &&
            count("lockDownClientCertPreferences()") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview ssl prefs cancel stands") {
        count("onReceivedSslError") == 2 &&
            count("handler?.proceed") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
