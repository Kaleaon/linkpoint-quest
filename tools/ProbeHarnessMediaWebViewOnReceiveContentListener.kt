package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 790 (M6 step 736)
 * lives in its own file, like sections
 * 332-789. UNVERIFIED-ON-DEVICE.
 *
 * Survey: receive content listener. It
 * was unset anywhere in the media
 * source, so nothing refused a listener
 * that would receive content for the
 * container for code the wearer never
 * chose; the picture listener pin (735)
 * and the find listener pin (734) did
 * not cover it.
 * lockDownOnReceiveContentListener pins
 * it to null (the default, API 31+) on
 * the standing WebView and the
 * new-window transport. Shell-owned, no
 * SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-ON-RECEIVE-CONTENT-LISTENER.md.
 */
internal fun mediaWebViewOnReceiveContentListenerChecks(seed: File) {
    // --- 790. M6, media WebView receive
    // content listener lockdown, step 736
    // (docs/M6-MEDIA-WEBVIEW-ON-RECEIVE-CONTENT-LISTENER.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview receive content listener pinned") {
        count("setOnReceiveContentListener") == 1 &&
            count(
                "webView.setOnReceiveContentListener(\n" +
                    "                null,\n" +
                    "                null,",
            ) == 1
    }
    check("media webview receive content listener helper once") {
        count("private fun lockDownOnReceiveContentListener(") == 1 &&
            count("lockDownOnReceiveContentListener") == 3
    }
    check("media webview receive content listener both webviews") {
        count("lockDownOnReceiveContentListener(webView)") == 1 &&
            count("lockDownOnReceiveContentListener(transport)") == 1
    }
    check("media webview receive content listener before script") {
        val lock = src.indexOf(
            "lockDownOnReceiveContentListener(webView)\n" +
                "        // M6 step 737:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview receive content listener transport pinned") {
        count(
            "lockDownOnReceiveContentListener(transport)\n" +
                "                // M6 step 737:",
        ) == 1
    }
    check("media webview receive content listener after picture") {
        count(
            "lockDownPictureListener(webView)\n" +
                "        // M6 step 736:",
        ) == 1 &&
            count(
                "lockDownPictureListener(transport)\n" +
                    "                // M6 step 736:",
            ) == 1
    }
    check("media webview receive content listener prior pins stand") {
        count("lockDownPictureListener(webView)") == 1 &&
            count("lockDownFindListener(webView)") == 1 &&
            count("lockDownOnSystemUiVisibilityChangeListener(webView)") == 1 &&
            count("lockDownLongPress(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview receive content listener script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
