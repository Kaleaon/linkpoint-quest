package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 875 (M6 step 821)
 * lives in its own file, like sections
 * 332-874. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset captured-pointer
 * state. A fresh WebView holds no
 * pointer capture and no state is
 * ever restored here, but
 * dispatchPointerCaptureChanged was
 * unset anywhere in the media source
 * (0 hits in app/src, tools, docs),
 * so nothing refused a preset
 * captured-pointer state the wearer
 * never chose; the request fit system
 * windows pin (820) only covers a
 * pending fit, not pointer capture.
 * lockDownDispatchPointerCaptureChanged
 * dispatches false before any page
 * loads on the standing WebView path
 * and the new-window transport path
 * (idempotent). Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-DISPATCH-POINTER-CAPTURE-CHANGED.md.
 */
internal fun mediaWebViewDispatchPointerCaptureChangedChecks(
    seed: File,
) {
    // --- 875. M6, media WebView
    // dispatch pointer capture changed
    // lockdown, step 821
    // (docs/M6-MEDIA-WEBVIEW-DISPATCH-POINTER-CAPTURE-CHANGED.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview dispatch pointer capture changed pinned") {
        count(".dispatchPointerCaptureChanged(") == 1 &&
            count("dispatchPointerCaptureChanged(") == 1
    }
    check("media webview dispatch pointer capture changed helper once") {
        count(
            "private fun lockDownDispatchPointerCaptureChanged(",
        ) == 1 &&
            count("lockDownDispatchPointerCaptureChanged(") == 3
    }
    check("media webview dispatch pointer capture changed both paths") {
        count(
            "lockDownDispatchPointerCaptureChanged(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownDispatchPointerCaptureChanged(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview dispatch pointer capture changed before script") {
        val lock = src.indexOf(
            "lockDownDispatchPointerCaptureChanged(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview dispatch pointer capture changed transport pinned") {
        count(
            "lockDownRequestFitSystemWindows(transport)\n" +
                "                // M6 step 821:",
        ) == 1
    }
    check("media webview dispatch pointer capture changed after request fit") {
        count(
            "lockDownRequestFitSystemWindows(webView)\n" +
                "        // M6 step 821:",
        ) == 1 &&
            count(
                "lockDownRequestFitSystemWindows(transport)\n" +
                    "                // M6 step 821:",
            ) == 1
    }
    check("media webview dispatch pointer capture changed prior pins stand") {
        count("lockDownRequestFitSystemWindows(") == 3 &&
            count("lockDownDispatchWindowSystemUiVisibility(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview dispatch pointer capture changed no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
