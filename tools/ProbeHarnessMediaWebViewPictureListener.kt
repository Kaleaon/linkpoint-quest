package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 789 (M6 step 735)
 * lives in its own file, like sections
 * 332-788. UNVERIFIED-ON-DEVICE.
 *
 * Survey: picture listener. It was unset
 * anywhere in the media source, so
 * nothing refused a listener that would
 * report a new picture for the container
 * to code the wearer never chose; the
 * find listener pin (734) and the system
 * UI visibility pin (733) did not cover
 * it. lockDownPictureListener pins it to
 * null (the default) on the standing
 * WebView and the new-window transport.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-PICTURE-LISTENER.md.
 */
internal fun mediaWebViewPictureListenerChecks(seed: File) {
    // --- 789. M6, media WebView picture
    // listener lockdown, step 735
    // (docs/M6-MEDIA-WEBVIEW-PICTURE-LISTENER.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview picture listener pinned") {
        count("webView.setPictureListener(null)") == 1 &&
            count("setPictureListener") == 1
    }
    check("media webview picture listener helper once") {
        count("private fun lockDownPictureListener(") == 1 &&
            count("lockDownPictureListener") == 3
    }
    check("media webview picture listener both webviews") {
        count("lockDownPictureListener(webView)") == 1 &&
            count("lockDownPictureListener(transport)") == 1
    }
    check("media webview picture listener before script") {
        val lock = src.indexOf(
            "lockDownPictureListener(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview picture listener transport pinned") {
        count(
            "lockDownPictureListener(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview picture listener after find") {
        count(
            "lockDownFindListener(webView)\n" +
                "        // M6 step 735:",
        ) == 1 &&
            count(
                "lockDownFindListener(transport)\n" +
                    "                // M6 step 735:",
            ) == 1
    }
    check("media webview picture listener prior pins stand") {
        count("lockDownFindListener(webView)") == 1 &&
            count("lockDownOnSystemUiVisibilityChangeListener(webView)") == 1 &&
            count("lockDownAccessibilityDelegate(webView)") == 1 &&
            count("lockDownLongPress(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview picture listener script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
