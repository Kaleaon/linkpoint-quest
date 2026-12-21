package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 673 (M6 step 619)
 * lives in its own file, like sections
 * 332-672. UNVERIFIED-ON-DEVICE.
 *
 * Survey: generic motion, the flat-input
 * path step 618 left. Hover is refused,
 * but generic motion is a separate
 * platform path: a flat mouse wheel or
 * stylus motion over the view scrolls
 * the page and raises wheel events —
 * motion the wearer never made, since
 * the laser arrives as synthetic touch
 * and drag-scroll is touch.
 * lockDownGenericMotion now consumes
 * every generic motion event on the
 * standing WebView and the new-window
 * transport; taps, drag-scroll and
 * typing work as before. Shell-owned,
 * no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-GENERIC-MOTION.md.
 */
internal fun mediaWebViewGenericMotionChecks(seed: File) {
    // --- 673. M6, media WebView generic
    // motion lockdown, step 619
    // (docs/M6-MEDIA-WEBVIEW-GENERIC-MOTION.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview generic motion refused") {
        count(
            "webView.setOnGenericMotionListener { _, _ -> true }",
        ) == 1
    }
    check("media webview generic motion never passed through") {
        count("setOnGenericMotionListener") == 1
    }
    check("media webview generic motion helper once") {
        count("private fun lockDownGenericMotion(") == 1
    }
    check("media webview generic motion both webviews") {
        count("lockDownGenericMotion(webView)") == 1 &&
            count("lockDownGenericMotion(transport)") == 1
    }
    check("media webview generic motion before script") {
        val lock = src.indexOf(
            "lockDownGenericMotion(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview generic motion transport pinned") {
        count(
            "lockDownGenericMotion(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview generic motion prior pins stand") {
        count("lockDownHover(webView)") == 1 &&
            count("lockDownHover(transport)") == 1 &&
            count("lockDownContextClick(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview generic motion script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
