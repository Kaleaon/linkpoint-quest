package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 809 (M6 step 755)
 * lives in its own file, like sections
 * 332-808. UNVERIFIED-ON-DEVICE.
 *
 * Survey: animation. It was unset
 * anywhere in the media source, so
 * nothing refused a preset view
 * animation wearer never chose; the
 * certificate pin (754) and the
 * animation-matrix pin (750) did not
 * cover it.
 * lockDownAnimation pins it to none
 * (the platform default) on the
 * standing WebView and the new-window
 * transport. Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-ANIMATION.md.
 */
internal fun mediaWebViewAnimationChecks(seed: File) {
    // --- 809. M6, media WebView
    // animation lockdown, step 755
    // (docs/M6-MEDIA-WEBVIEW-ANIMATION.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview animation pinned") {
        count("setAnimation(") == 1 &&
            count("webView.setAnimation(null)") == 1
    }
    check("media webview animation helper once") {
        count("private fun lockDownAnimation(") == 1 &&
            count("lockDownAnimation(") == 3
    }
    check("media webview animation both webviews") {
        count("lockDownAnimation(webView)") == 1 &&
            count("lockDownAnimation(transport)") == 1
    }
    check("media webview animation before script") {
        val lock = src.indexOf(
            "lockDownAnimation(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview animation transport pinned") {
        count(
            "lockDownAnimation(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview animation after certificate") {
        count(
            "lockDownCertificate(webView)\n" +
                "        // M6 step 755:",
        ) == 1 &&
            count(
                "lockDownCertificate(transport)\n" +
                    "                // M6 step 755:",
            ) == 1
    }
    check("media webview animation prior pins stand") {
        count("lockDownCertificate(webView)") == 1 &&
            count("lockDownInitialScale(webView)") == 1 &&
            count("lockDownLayoutAnimationListener(webView)") == 1 &&
            count("lockDownAnimationMatrix(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview animation script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
