package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 840 (M6 step 786)
 * lives in its own file, like sections
 * 332-839. UNVERIFIED-ON-DEVICE.
 *
 * Survey: stored WebView database
 * entries. Form-data and password
 * saving are already pinned off and
 * HTTP auth is refused, but the
 * adjacent app-global WebViewDatabase
 * was unset anywhere in the media
 * source (0 hits for WebViewDatabase,
 * clearFormData, clearUsernamePassword
 * and clearHttpAuthUsernamePassword),
 * so nothing refused preset stored
 * form data / credentials the wearer
 * never chose to keep; the tracing
 * pin (785) did not cover it.
 * lockDownWebViewDatabase clears them
 * on the standing WebView path and
 * the new-window transport path
 * (app-global, idempotent).
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-DATABASE.md.
 */
internal fun mediaWebViewDatabaseChecks(
    seed: File,
) {
    // --- 840. M6, media WebView stored
    // database lockdown, step 786
    // (docs/M6-MEDIA-WEBVIEW-DATABASE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview database pinned") {
        count("WebViewDatabase") == 5 &&
            count(
                "WebViewDatabase.getInstance(context)",
            ) == 1 &&
            count("database.clearFormData()") == 1 &&
            count(
                "database.clearUsernamePassword()",
            ) == 1 &&
            count(
                "database.clearHttpAuthUsernamePassword()",
            ) == 1
    }
    check("media webview database helper once") {
        count(
            "private fun lockDownWebViewDatabase(",
        ) == 1 &&
            count("lockDownWebViewDatabase()") == 3
    }
    check("media webview database both paths") {
        count(
            "lockDownWebViewDatabase()\n" +
                "        // M6 step 787:",
        ) == 1 &&
            count(
                "lockDownWebViewDatabase()\n" +
                    "                // M6 step 787:",
            ) == 1
    }
    check("media webview database before script") {
        val lock = src.indexOf(
            "lockDownWebViewDatabase()\n" +
                "        // M6 step 787:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview database transport pinned") {
        count(
            "lockDownTracing()\n" +
                "                // M6 step 786:",
        ) == 1
    }
    check("media webview database after tracing") {
        count(
            "lockDownTracing()\n" +
                "        // M6 step 786:",
        ) == 1 &&
            count(
                "lockDownTracing()\n" +
                    "                // M6 step 786:",
            ) == 1
    }
    check("media webview database prior pins stand") {
        count("lockDownTracing()") == 3 &&
            count("lockDownSafeBrowsingWhitelist()") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview database script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
