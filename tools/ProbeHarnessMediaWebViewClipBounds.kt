package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 791 (M6 step 737)
 * lives in its own file, like sections
 * 332-790. UNVERIFIED-ON-DEVICE.
 *
 * Survey: clip bounds. They were unset
 * anywhere in the media source, so
 * nothing refused clip bounds that would
 * crop the container in a way the wearer
 * never chose; the receive content
 * listener pin (736) and the picture
 * listener pin (735) did not cover it.
 * lockDownClipBounds pins them to null
 * (the default) on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-CLIP-BOUNDS.md.
 */
internal fun mediaWebViewClipBoundsChecks(seed: File) {
    // --- 791. M6, media WebView clip
    // bounds lockdown, step 737
    // (docs/M6-MEDIA-WEBVIEW-CLIP-BOUNDS.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview clip bounds pinned") {
        count("clipBounds") == 1 &&
            count("webView.clipBounds = null") == 1
    }
    check("media webview clip bounds helper once") {
        count("private fun lockDownClipBounds(") == 1 &&
            count("lockDownClipBounds") == 3
    }
    check("media webview clip bounds both webviews") {
        count("lockDownClipBounds(webView)") == 1 &&
            count("lockDownClipBounds(transport)") == 1
    }
    check("media webview clip bounds before script") {
        val lock = src.indexOf(
            "lockDownClipBounds(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview clip bounds transport pinned") {
        count(
            "lockDownClipBounds(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview clip bounds after receive content") {
        count(
            "lockDownOnReceiveContentListener(webView)\n" +
                "        // M6 step 737:",
        ) == 1 &&
            count(
                "lockDownOnReceiveContentListener(transport)\n" +
                    "                // M6 step 737:",
            ) == 1
    }
    check("media webview clip bounds prior pins stand") {
        count("lockDownOnReceiveContentListener(webView)") == 1 &&
            count("lockDownPictureListener(webView)") == 1 &&
            count("lockDownFindListener(webView)") == 1 &&
            count("lockDownLongPress(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview clip bounds script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
