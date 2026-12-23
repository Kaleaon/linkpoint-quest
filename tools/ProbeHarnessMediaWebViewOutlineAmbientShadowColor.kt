package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 739 (M6 step 685)
 * lives in its own file, like sections
 * 332-738. UNVERIFIED-ON-DEVICE.
 *
 * Survey: outline ambient shadow
 * color. It was unset anywhere in the
 * media source, so a theme or platform
 * style setting
 * android:outlineAmbientShadowColor
 * could tint the container's ambient
 * shadow the wearer never chose.
 * lockDownOutlineAmbientShadowColor
 * pins it to black, the platform
 * default, on the standing WebView
 * and the new-window transport.
 * Shell-owned, no SEAM.
 * Docs:
 * docs/M6-MEDIA-WEBVIEW-OUTLINE-AMBIENT-SHADOW-COLOR.md.
 */
internal fun mediaWebViewOutlineAmbientShadowColorChecks(seed: File) {
    // --- 739. M6, media WebView outline
    // ambient shadow color lockdown,
    // step 685
    // (docs/M6-MEDIA-WEBVIEW-OUTLINE-AMBIENT-SHADOW-COLOR.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview outline ambient shadow color pinned") {
        count(
            "webView.outlineAmbientShadowColor =\n" +
                "            android.graphics.Color.BLACK",
        ) == 1
    }
    check("media webview outline ambient shadow color helper once") {
        count("private fun lockDownOutlineAmbientShadowColor(") == 1 &&
            count("lockDownOutlineAmbientShadowColor") == 3
    }
    check("media webview outline ambient shadow color both webviews") {
        count("lockDownOutlineAmbientShadowColor(webView)") == 1 &&
            count("lockDownOutlineAmbientShadowColor(transport)") == 1
    }
    check("media webview outline ambient shadow color before script") {
        val lock = src.indexOf(
            "lockDownOutlineAmbientShadowColor(webView)\n" +
                "        // M6 step 686:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview outline ambient shadow color transport pinned") {
        count(
            "lockDownOutlineAmbientShadowColor(transport)\n" +
                "                // M6 step 686:",
        ) == 1
    }
    check("media webview outline ambient shadow color after foreground tint mode") {
        count(
            "lockDownForegroundTintMode(webView)\n" +
                "        // M6 step 685:",
        ) == 1 &&
            count(
                "lockDownForegroundTintMode(transport)\n" +
                    "                // M6 step 685:",
            ) == 1
    }
    check("media webview outline ambient shadow color prior pins stand") {
        count("lockDownBackgroundTintList(webView)") == 1 &&
            count("lockDownForegroundTintList(webView)") == 1 &&
            count("lockDownBackgroundTintMode(webView)") == 1 &&
            count("lockDownForegroundTintMode(webView)") == 1 &&
            count("WebView(context)") == 2
    }
    check("media webview outline ambient shadow color script once") {
        count("settings.javaScriptEnabled = true") == 1
    }
}
