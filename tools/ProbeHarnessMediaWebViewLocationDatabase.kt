package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 648 (M6 step 594)
 * lives in its own file, like sections
 * 332-647. UNVERIFIED-ON-DEVICE.
 *
 * Survey: geolocation / database
 * platform switches, the remainder
 * step 593 left. The geolocation prompt
 * was already refused in the chrome
 * client, but the platform switch
 * itself was unpinned, and the Web SQL
 * database switch rode its default.
 * lockDownLocationDatabase now turns
 * both off on the standing WebView and
 * the new-window transport; DOM storage
 * and first-party cookies unchanged.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-LOCATION-DATABASE.md.
 */
internal fun mediaWebViewLocationDatabaseChecks(seed: File) {
    // --- 648. M6, media WebView location
    // / database lockdown, step 594
    // (docs/M6-MEDIA-WEBVIEW-LOCATION-DATABASE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview geolocation refused") {
        count("settings.setGeolocationEnabled(false)") == 1 &&
            count("setGeolocationEnabled(true)") == 0
    }
    check("media webview database refused") {
        count("settings.databaseEnabled = false") == 1 &&
            count("databaseEnabled = true") == 0
    }
    check("media webview location helper defined once") {
        count("private fun lockDownLocationDatabase(") == 1
    }
    check("media webview location lockdown both webviews") {
        count("lockDownLocationDatabase(webView)") == 1 &&
            count("lockDownLocationDatabase(transport)") == 1
    }
    check("media webview location lockdown before script") {
        val lock = src.indexOf(
            "lockDownLocationDatabase(webView)",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview location only two webviews created") {
        count("WebView(context)") == 2
    }
    check("media webview geolocation prompt still refused") {
        count("onGeolocationPermissionsShowPrompt") == 1 &&
            count("callback?.invoke(origin, false, false)") == 1
    }
    check("media webview script and storage unchanged") {
        count("settings.javaScriptEnabled = true") == 1 &&
            count("settings.domStorageEnabled = true") == 1
    }
}
