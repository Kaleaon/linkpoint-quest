package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 682 (M6 step 628)
 * lives in its own file, like sections
 * 332-681. UNVERIFIED-ON-DEVICE.
 *
 * Survey: outline clipping, the geometry
 * path steps 623/627 left. The foreground
 * and background drawables are cleared,
 * but clipToOutline is separate: a theme
 * or platform style that enables it would
 * clip the page to the view outline
 * inside its prim face, cutting page
 * pixels the wearer can still aim at,
 * since the face texture is the page at
 * 1:1 (step 597). lockDownOutlineClip now
 * refuses it on the standing WebView and
 * the new-window transport; taps,
 * drag-scroll and typing work as before.
 * Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-OUTLINE-CLIP.md.
 */
internal fun mediaWebViewOutlineClipChecks(seed: File) {
    // --- 682. M6, media WebView outline-clip
    // lockdown, step 628
    // (docs/M6-MEDIA-WEBVIEW-OUTLINE-CLIP.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview outline clip refused") {
        count("webView.clipToOutline = false") == 1
    }
    check("media webview outline clip helper once") {
        count("private fun lockDownOutlineClip(") == 1 &&
            count(".clipToOutline") == 1
    }
    check("media webview outline clip both webviews") {
        count("lockDownOutlineClip(webView)") == 1 &&
            count("lockDownOutlineClip(transport)") == 1
    }
    check("media webview outline clip before script") {
        val lock = src.indexOf(
            "lockDownOutlineClip(webView)\n" +
                "        // M6 step 629:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview outline clip transport pinned") {
        count(
            "lockDownOutlineClip(transport)\n" +
                "                // M6 step 629:",
        ) == 1
    }
    check("media webview outline clip after background") {
        count(
            "lockDownBackground(webView)\n" +
                "        // M6 step 628:",
        ) == 1 &&
            count(
                "lockDownBackground(transport)\n" +
                    "                // M6 step 628:",
            ) == 1
    }
    check("media webview outline clip prior pins stand") {
        count("lockDownBackground(webView)") == 1 &&
            count("lockDownBackground(transport)") == 1 &&
            count("lockDownForeground(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview outline clip script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
