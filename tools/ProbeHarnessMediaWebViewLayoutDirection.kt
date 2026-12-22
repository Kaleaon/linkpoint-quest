package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 718 (M6 step 664)
 * lives in its own file, like sections
 * 332-717. UNVERIFIED-ON-DEVICE.
 *
 * Survey: layout direction.
 * It was unset anywhere in the media
 * source, so a theme or platform style
 * setting android:layoutDirection could
 * force the media container into an LTR
 * or RTL layout the wearer never chose.
 * lockDownLayoutDirection pins
 * layoutDirection to
 * View.LAYOUT_DIRECTION_INHERIT on the
 * standing WebView and the new-window
 * transport; direction inherits from
 * the viewer as authored.
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-LAYOUT-DIRECTION.md.
 */
internal fun mediaWebViewLayoutDirectionChecks(seed: File) {
    // --- 718. M6, media WebView layout
    // direction lockdown, step 664
    // (docs/M6-MEDIA-WEBVIEW-LAYOUT-DIRECTION.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview layout direction pinned") {
        count("webView.layoutDirection =") == 1 &&
            count("View.LAYOUT_DIRECTION_INHERIT") == 1
    }
    check("media webview layout direction helper once") {
        count("private fun lockDownLayoutDirection(") == 1 &&
            count("lockDownLayoutDirection") == 3
    }
    check("media webview layout direction both webviews") {
        count("lockDownLayoutDirection(webView)") == 1 &&
            count("lockDownLayoutDirection(transport)") == 1
    }
    check("media webview layout direction before script") {
        val lock = src.indexOf(
            "lockDownLayoutDirection(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview layout direction transport pinned") {
        count(
            "lockDownLayoutDirection(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview layout direction after tag") {
        count(
            "lockDownTag(webView)\n" +
                "        // M6 step 664:",
        ) == 1 &&
            count(
                "lockDownTag(transport)\n" +
                    "                // M6 step 664:",
            ) == 1
    }
    check("media webview layout direction prior pins stand") {
        count("lockDownTag(webView)") == 1 &&
            count("lockDownTag(transport)") == 1 &&
            count("lockDownTransitionName(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview layout direction script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
