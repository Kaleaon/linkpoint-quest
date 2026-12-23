package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 742 (M6 step 688)
 * lives in its own file, like sections
 * 332-741. UNVERIFIED-ON-DEVICE.
 *
 * Survey: pointer icon. It was unset
 * anywhere in the media source, so a
 * theme or platform style setting
 * android:pointerIcon could supply a
 * custom pointer over the container
 * the wearer never chose; the outline
 * pins (685-687) did not cover it.
 * lockDownPointerIcon pins it to
 * null, the platform default, on the
 * standing WebView and the new-window
 * transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-POINTER-ICON.md.
 */
internal fun mediaWebViewPointerIconChecks(seed: File) {
    // --- 742. M6, media WebView pointer
    // icon lockdown, step 688
    // (docs/M6-MEDIA-WEBVIEW-POINTER-ICON.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview pointer icon pinned") {
        count("webView.pointerIcon = null") == 1
    }
    check("media webview pointer icon helper once") {
        count("private fun lockDownPointerIcon(") == 1 &&
            count("lockDownPointerIcon") == 3
    }
    check("media webview pointer icon both webviews") {
        count("lockDownPointerIcon(webView)") == 1 &&
            count("lockDownPointerIcon(transport)") == 1
    }
    check("media webview pointer icon before script") {
        val lock = src.indexOf(
            "lockDownPointerIcon(webView)\n" +
                "        // M6 step 608:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview pointer icon transport pinned") {
        count(
            "lockDownPointerIcon(transport)\n" +
                "                // M6 step 608:",
        ) == 1
    }
    check("media webview pointer icon after outline provider") {
        count(
            "lockDownOutlineProvider(webView)\n" +
                "        // M6 step 688:",
        ) == 1 &&
            count(
                "lockDownOutlineProvider(transport)\n" +
                    "                // M6 step 688:",
            ) == 1
    }
    check("media webview pointer icon prior pins stand") {
        count("lockDownBackgroundTintList(webView)") == 1 &&
            count("lockDownForegroundTintList(webView)") == 1 &&
            count("lockDownBackgroundTintMode(webView)") == 1 &&
            count("lockDownForegroundTintMode(webView)") == 1 &&
            count("lockDownOutlineAmbientShadowColor(webView)") == 1 &&
            count("lockDownOutlineSpotShadowColor(webView)") == 1 &&
            count("lockDownOutlineProvider(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview pointer icon script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
