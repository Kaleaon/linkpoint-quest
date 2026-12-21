package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 679 (M6 step 625)
 * lives in its own file, like sections
 * 332-678. UNVERIFIED-ON-DEVICE.
 *
 * Survey: view elevation, the
 * compositing path step 624 left. Alpha
 * is pinned opaque, but elevation is a
 * separate path: any elevation or
 * translationZ the theme or platform
 * style carries would raise the view in
 * Z and cast a platform drop shadow
 * around the page inside its prim face,
 * flat chrome over the pixels the
 * wearer aims at, since the face
 * texture is the page at 1:1 (step 597).
 * lockDownElevation now pins both to
 * zero on the standing WebView and the
 * new-window transport; taps,
 * drag-scroll and typing work as
 * before. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-ELEVATION.md.
 */
internal fun mediaWebViewElevationChecks(seed: File) {
    // --- 679. M6, media WebView elevation
    // lockdown, step 625
    // (docs/M6-MEDIA-WEBVIEW-ELEVATION.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview elevation zero") {
        count("webView.elevation = 0f") == 1
    }
    check("media webview translationz zero") {
        count("webView.translationZ = 0f") == 1 &&
            count(".translationZ") == 1
    }
    check("media webview elevation helper once") {
        count("private fun lockDownElevation(") == 1 &&
            count(".elevation") == 1
    }
    check("media webview elevation both webviews") {
        count("lockDownElevation(webView)") == 1 &&
            count("lockDownElevation(transport)") == 1
    }
    check("media webview elevation before script") {
        val lock = src.indexOf(
            "lockDownElevation(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview elevation transport pinned") {
        count(
            "lockDownElevation(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview elevation prior pins stand") {
        count("lockDownAlpha(webView)") == 1 &&
            count("lockDownAlpha(transport)") == 1 &&
            count("lockDownForeground(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview elevation script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
