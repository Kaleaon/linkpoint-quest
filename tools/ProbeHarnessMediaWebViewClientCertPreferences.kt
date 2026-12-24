package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 841 (M6 step 787)
 * lives in its own file, like sections
 * 332-840. UNVERIFIED-ON-DEVICE.
 *
 * Survey: stored client-cert
 * preferences. Client-cert requests
 * are already cancelled, but the
 * adjacent app-global stored
 * client-cert preferences were unset
 * anywhere in the media source
 * (0 hits for
 * clearClientCertPreferences), so
 * nothing refused preset stored
 * client-cert choices the wearer
 * never chose to keep; the stored
 * database pin (786) did not cover
 * it. lockDownClientCertPreferences
 * clears them on the standing
 * WebView path and the new-window
 * transport path (app-global,
 * idempotent). Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-CLIENT-CERT-PREFERENCES.md.
 */
internal fun mediaWebViewClientCertPreferencesChecks(
    seed: File,
) {
    // --- 841. M6, media WebView stored
    // client-cert preferences lockdown,
    // step 787
    // (docs/M6-MEDIA-WEBVIEW-CLIENT-CERT-PREFERENCES.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview client cert prefs pinned") {
        count("clearClientCertPreferences") == 1 &&
            count(
                "WebView.clearClientCertPreferences(null)",
            ) == 1
    }
    check("media webview client cert prefs helper once") {
        count(
            "private fun lockDownClientCertPreferences(",
        ) == 1 &&
            count("lockDownClientCertPreferences()") == 3
    }
    check("media webview client cert prefs both paths") {
        count(
            "lockDownClientCertPreferences()\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownClientCertPreferences()\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview client cert prefs before script") {
        val lock = src.indexOf(
            "lockDownClientCertPreferences()\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview client cert prefs transport pinned") {
        count(
            "lockDownWebViewDatabase()\n" +
                "                // M6 step 787:",
        ) == 1
    }
    check("media webview client cert prefs after database") {
        count(
            "lockDownWebViewDatabase()\n" +
                "        // M6 step 787:",
        ) == 1 &&
            count(
                "lockDownWebViewDatabase()\n" +
                    "                // M6 step 787:",
            ) == 1
    }
    check("media webview client cert prefs prior pins stand") {
        count("lockDownWebViewDatabase()") == 3 &&
            count("lockDownTracing()") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview client cert prefs script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
