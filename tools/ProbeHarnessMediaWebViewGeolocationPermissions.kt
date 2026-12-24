package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 842 (M6 step 788)
 * lives in its own file, like sections
 * 332-841. UNVERIFIED-ON-DEVICE.
 *
 * Survey: stored geolocation
 * permissions. Geolocation is
 * already pinned off (step 594) and
 * the prompt callback refuses
 * without retaining, but the
 * adjacent app-global stored
 * geolocation permissions were
 * unset anywhere in the media
 * source (0 hits for
 * GeolocationPermissions.getInstance
 * / clearAll), so nothing refused
 * preset stored allowed origins the
 * wearer never chose to keep; the
 * client-cert preferences pin (787)
 * did not cover it.
 * lockDownGeolocationPermissions
 * clears them on the standing
 * WebView path and the new-window
 * transport path (app-global,
 * idempotent). Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-GEOLOCATION-PERMISSIONS.md.
 */
internal fun mediaWebViewGeolocationPermissionsChecks(
    seed: File,
) {
    // --- 842. M6, media WebView stored
    // geolocation permissions lockdown,
    // step 788
    // (docs/M6-MEDIA-WEBVIEW-GEOLOCATION-PERMISSIONS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview geolocation perms pinned") {
        count(
            "GeolocationPermissions.getInstance()",
        ) == 1 &&
            count("clearAll()") == 1
    }
    check("media webview geolocation perms helper once") {
        count(
            "private fun lockDownGeolocationPermissions(",
        ) == 1 &&
            count("lockDownGeolocationPermissions()") == 3
    }
    check("media webview geolocation perms both paths") {
        count(
            "lockDownGeolocationPermissions()\n" +
                "        // M6 step 789:",
        ) == 1 &&
            count(
                "lockDownGeolocationPermissions()\n" +
                    "                // M6 step 789:",
            ) == 1
    }
    check("media webview geolocation perms before script") {
        val lock = src.indexOf(
            "lockDownGeolocationPermissions()\n" +
                "        // M6 step 789:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview geolocation perms transport pinned") {
        count(
            "lockDownClientCertPreferences()\n" +
                "                // M6 step 788:",
        ) == 1
    }
    check("media webview geolocation perms after client cert") {
        count(
            "lockDownClientCertPreferences()\n" +
                "        // M6 step 788:",
        ) == 1 &&
            count(
                "lockDownClientCertPreferences()\n" +
                    "                // M6 step 788:",
            ) == 1
    }
    check("media webview geolocation perms prior pins stand") {
        count("lockDownClientCertPreferences()") == 3 &&
            count("lockDownWebViewDatabase()") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview geolocation perms off stands") {
        count("settings.javaScriptEnabled = true") == 1 &&
            count("settings.setGeolocationEnabled(false)") == 1
    }
}
