package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 674 (M6 step 620)
 * lives in its own file, like sections
 * 332-673. UNVERIFIED-ON-DEVICE.
 *
 * Survey: captured pointer, the
 * flat-input path steps 618/619 left.
 * Hover and generic motion are refused,
 * but captured pointer is a separate
 * platform path: a flat mouse whose
 * pointer the window captured feeds raw
 * motion to the view — motion the
 * wearer never made, since the laser
 * arrives as synthetic touch.
 * lockDownCapturedPointer now consumes
 * every captured-pointer event on the
 * standing WebView and the new-window
 * transport; taps, drag-scroll and
 * typing work as before. Shell-owned,
 * no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-CAPTURED-POINTER.md.
 */
internal fun mediaWebViewCapturedPointerChecks(seed: File) {
    // --- 674. M6, media WebView captured
    // pointer lockdown, step 620
    // (docs/M6-MEDIA-WEBVIEW-CAPTURED-POINTER.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview captured pointer refused") {
        count(
            "webView.setOnCapturedPointerListener { _, _ -> true }",
        ) == 1
    }
    check("media webview captured pointer never passed through") {
        count("setOnCapturedPointerListener") == 1
    }
    check("media webview captured pointer helper once") {
        count("private fun lockDownCapturedPointer(") == 1
    }
    check("media webview captured pointer both webviews") {
        count("lockDownCapturedPointer(webView)") == 1 &&
            count("lockDownCapturedPointer(transport)") == 1
    }
    check("media webview captured pointer before script") {
        val lock = src.indexOf(
            "lockDownCapturedPointer(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview captured pointer transport pinned") {
        count(
            "lockDownCapturedPointer(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview captured pointer prior pins stand") {
        count("lockDownGenericMotion(webView)") == 1 &&
            count("lockDownGenericMotion(transport)") == 1 &&
            count("lockDownHover(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview captured pointer script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
