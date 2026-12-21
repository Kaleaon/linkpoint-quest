package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 669 (M6 step 615)
 * lives in its own file, like sections
 * 332-668. UNVERIFIED-ON-DEVICE.
 *
 * Survey: automatic stylus handwriting,
 * the input reader steps 600/603 left.
 * Those steps kept Autofill and the
 * platform text classifier out of what
 * the wearer types into an object-owner
 * page, but auto handwriting rode its
 * default: on API 34+ a WebView text
 * field supports stylus handwriting by
 * default, so stylus motion in a field
 * can start the platform IME's
 * handwriting mode — strokes read by a
 * recogniser outside the page and
 * outside VR, in a flat mode the wearer
 * cannot see or dismiss. The VR
 * keyboard is the typing path here.
 * lockDownHandwriting now pins it off
 * (API 33+) for the standing WebView
 * and the new-window transport; taps,
 * drag-scroll and typing work as
 * before. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-HANDWRITING.md.
 */
internal fun mediaWebViewHandwritingChecks(seed: File) {
    // --- 669. M6, media WebView handwriting
    // lockdown, step 615
    // (docs/M6-MEDIA-WEBVIEW-HANDWRITING.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview handwriting refused") {
        count(
            "webView.setAutoHandwritingEnabled(false)",
        ) == 1
    }
    check("media webview handwriting never allowed") {
        count("setAutoHandwritingEnabled(true)") == 0 &&
            count("startStylusHandwriting") == 0
    }
    check("media webview handwriting helper once") {
        count("private fun lockDownHandwriting(") == 1
    }
    check("media webview handwriting both webviews") {
        count("lockDownHandwriting(webView)") == 1 &&
            count("lockDownHandwriting(transport)") == 1
    }
    check("media webview handwriting before script") {
        val lock = src.indexOf(
            "lockDownHandwriting(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview handwriting transport pinned") {
        count(
            "lockDownHandwriting(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview handwriting prior pins stand") {
        count("lockDownForceDark(webView)") == 1 &&
            count("lockDownForceDark(transport)") == 1 &&
            count("lockDownAutofill(webView)") == 1 &&
            count("lockDownTextClassifier(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview handwriting api guarded") {
        count("Build.VERSION_CODES.TIRAMISU") == 2 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
