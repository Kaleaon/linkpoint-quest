package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 689 (M6 step 635)
 * lives in its own file, like sections
 * 332-688. UNVERIFIED-ON-DEVICE.
 *
 * Survey: motion-event splitting.
 * Splitting is on by default, so a
 * second pointer could be dispatched
 * to a different child view than the
 * one the laser press landed on,
 * splitting one gesture across page
 * children instead of the single-
 * pointer drag the face models.
 * lockDownMotionEventSplitting refuses
 * it on the standing WebView and the
 * new-window transport; taps, drag-scroll
 * and typing work as before. Shell-owned,
 * no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-MOTION-EVENT-SPLITTING.md.
 */
internal fun mediaWebViewMotionEventSplittingChecks(seed: File) {
    // --- 689. M6, media WebView motion
    // event splitting lockdown, step 635
    // (docs/M6-MEDIA-WEBVIEW-MOTION-EVENT-SPLITTING.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview motion event splitting pinned") {
        count(
            "webView.setMotionEventSplittingEnabled(false)",
        ) == 1
    }
    check("media webview motion event splitting helper once") {
        count(
            "private fun lockDownMotionEventSplitting(",
        ) == 1 &&
            count("MotionEventSplitting") == 4
    }
    check("media webview motion event splitting both webviews") {
        count("lockDownMotionEventSplitting(webView)") == 1 &&
            count("lockDownMotionEventSplitting(transport)") == 1
    }
    check("media webview motion event splitting before script") {
        val lock = src.indexOf(
            "lockDownMotionEventSplitting(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview motion event splitting transport pinned") {
        count(
            "lockDownMotionEventSplitting(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview motion event splitting after layout transition") {
        count(
            "lockDownLayoutTransition(webView)\n" +
                "        // M6 step 635:",
        ) == 1 &&
            count(
                "lockDownLayoutTransition(transport)\n" +
                    "                // M6 step 635:",
            ) == 1
    }
    check("media webview motion event splitting prior pins stand") {
        count("lockDownLayoutTransition(webView)") == 1 &&
            count("lockDownLayoutTransition(transport)") == 1 &&
            count("lockDownClipToPadding(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview motion event splitting script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
