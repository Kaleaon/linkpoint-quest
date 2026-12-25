package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 853 (M6 step 799)
 * lives in its own file, like sections
 * 332-852. UNVERIFIED-ON-DEVICE.
 *
 * Survey: pointer capture. A fresh
 * WebView holds no pointer capture
 * and no state is ever restored
 * here, but releasePointerCapture
 * was unset anywhere in the media
 * source (0 hits in app/src, tools
 * and docs), so nothing refused
 * preset pointer capture the wearer
 * never chose; the clear
 * disappearing children pin (798)
 * did not cover it.
 * lockDownReleasePointerCapture
 * releases it before any page
 * loads on the standing WebView
 * path and the new-window
 * transport path (idempotent).
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-RELEASE-POINTER-CAPTURE.md.
 */
internal fun mediaWebViewReleasePointerCaptureChecks(
    seed: File,
) {
    // --- 853. M6, media WebView release
    // pointer capture lockdown,
    // step 799
    // (docs/M6-MEDIA-WEBVIEW-RELEASE-POINTER-CAPTURE.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview release pointer capture pinned") {
        count("releasePointerCapture()") == 1 &&
            count("releasePointerCapture(") == 1
    }
    check("media webview release pointer capture helper once") {
        count(
            "private fun lockDownReleasePointerCapture(",
        ) == 1 &&
            count("lockDownReleasePointerCapture(") == 3
    }
    check("media webview release pointer capture both paths") {
        count(
            "lockDownReleasePointerCapture(webView)\n" +
                "        // M6 step 608:",
        ) == 1 &&
            count(
                "lockDownReleasePointerCapture(transport)\n" +
                    "                // M6 step 608:",
            ) == 1
    }
    check("media webview release pointer capture before script") {
        val lock = src.indexOf(
            "lockDownReleasePointerCapture(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview release pointer capture transport pinned") {
        count(
            "lockDownClearDisappearingChildren(transport)\n" +
                "                // M6 step 799:",
        ) == 1
    }
    check("media webview release pointer capture after disappearing") {
        count(
            "lockDownClearDisappearingChildren(webView)\n" +
                "        // M6 step 799:",
        ) == 1 &&
            count(
                "lockDownClearDisappearingChildren(transport)\n" +
                    "                // M6 step 799:",
            ) == 1
    }
    check("media webview release pointer capture prior pins stand") {
        count("lockDownClearDisappearingChildren(") == 3 &&
            count("lockDownCancelPendingInputEvents(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview release pointer capture no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
