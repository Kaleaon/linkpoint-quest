package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 877 (M6 step 823)
 * lives in its own file, like sections
 * 332-876. UNVERIFIED-ON-DEVICE.
 *
 * Survey: preset hover state.
 * A fresh WebView is not hovered and
 * no state is ever restored here, but
 * onHoverChanged was unset anywhere in
 * the media source (0 hits in app/src,
 * tools, docs), so nothing refused a
 * preset hover state the wearer never
 * chose; the drawable hotspot pin
 * (822) only covers the drawable
 * hotspot, not hover.
 * lockDownOnHoverChanged reports false
 * before any page loads on the standing
 * WebView path and the new-window
 * transport path (idempotent).
 * Shell-owned, no SEAM. Docs:
 * docs/M6-MEDIA-WEBVIEW-ON-HOVER-CHANGED.md.
 */
internal fun mediaWebViewOnHoverChangedChecks(
    seed: File,
) {
    // --- 877. M6, media WebView
    // on hover changed lockdown,
    // step 823
    // (docs/M6-MEDIA-WEBVIEW-ON-HOVER-CHANGED.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview on hover changed pinned") {
        count(".onHoverChanged(") == 1 &&
            count("onHoverChanged(") == 1
    }
    check("media webview on hover changed helper once") {
        count(
            "private fun lockDownOnHoverChanged(",
        ) == 1 &&
            count("lockDownOnHoverChanged(") == 3
    }
    check("media webview on hover changed both paths") {
        count(
            "lockDownOnHoverChanged(webView)\n" +
                "        // M6 step 824:",
        ) == 1 &&
            count(
                "lockDownOnHoverChanged(transport)\n" +
                    "                // M6 step 824:",
            ) == 1
    }
    check("media webview on hover changed before script") {
        val lock = src.indexOf(
            "lockDownOnHoverChanged(webView)\n" +
                "        // M6 step 824:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview on hover changed transport pinned") {
        count(
            "lockDownDispatchDrawableHotspotChanged(transport)\n" +
                "                // M6 step 823:",
        ) == 1
    }
    check("media webview on hover changed after drawable hotspot") {
        count(
            "lockDownDispatchDrawableHotspotChanged(webView)\n" +
                "        // M6 step 823:",
        ) == 1 &&
            count(
                "lockDownDispatchDrawableHotspotChanged(transport)\n" +
                    "                // M6 step 823:",
            ) == 1
    }
    check("media webview on hover changed prior pins stand") {
        count("lockDownDispatchDrawableHotspotChanged(") == 3 &&
            count("lockDownDispatchPointerCaptureChanged(") == 3 &&
            count("WebView(context)") == 2
    }
    check("media webview on hover changed no restore") {
        count(".restoreState(") == 0 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
