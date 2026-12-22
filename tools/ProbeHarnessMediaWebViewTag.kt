package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 717 (M6 step 663)
 * lives in its own file, like sections
 * 332-716. UNVERIFIED-ON-DEVICE.
 *
 * Survey: tag.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:tag could attach an
 * arbitrary object to the media
 * container that later viewer code
 * reading view tags could mistake for
 * its own marker.
 * lockDownTag pins tag to null
 * on the standing WebView and the
 * new-window transport; the container
 * carries no tag.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-TAG.md.
 */
internal fun mediaWebViewTagChecks(seed: File) {
    // --- 717. M6, media WebView tag
    // lockdown, step 663
    // (docs/M6-MEDIA-WEBVIEW-TAG.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview tag pinned") {
        count("webView.tag =") == 1 &&
            count("tag = null") == 1
    }
    check("media webview tag helper once") {
        count("private fun lockDownTag(") == 1 &&
            count("lockDownTag") == 3
    }
    check("media webview tag both webviews") {
        count("lockDownTag(webView)") == 1 &&
            count("lockDownTag(transport)") == 1
    }
    check("media webview tag before script") {
        val lock = src.indexOf(
            "lockDownTag(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview tag transport pinned") {
        count(
            "lockDownTag(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview tag after transition name") {
        count(
            "lockDownTransitionName(webView)\n" +
                "        // M6 step 663:",
        ) == 1 &&
            count(
                "lockDownTransitionName(transport)\n" +
                    "                // M6 step 663:",
            ) == 1
    }
    check("media webview tag prior pins stand") {
        count("lockDownTransitionName(webView)") == 1 &&
            count("lockDownTransitionName(transport)") == 1 &&
            count("lockDownViewId(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview tag script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
