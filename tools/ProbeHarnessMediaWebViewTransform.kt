package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 680 (M6 step 626)
 * lives in its own file, like sections
 * 332-679. UNVERIFIED-ON-DEVICE.
 *
 * Survey: view transform, the geometry
 * path step 625 left. Elevation is
 * pinned flat, but the transform is a
 * separate path: any rotation, scale
 * or translation the theme or platform
 * style carries would tilt, resize or
 * offset the page inside its prim
 * face, shifting every pixel away from
 * where the laser aims, since the face
 * texture is the page at 1:1 (step
 * 597). lockDownTransform now pins the
 * identity transform on the standing
 * WebView and the new-window transport;
 * taps, drag-scroll and typing work as
 * before. Shell-owned, no SEAM.
 * Docs: docs/M6-MEDIA-WEBVIEW-TRANSFORM.md.
 */
internal fun mediaWebViewTransformChecks(seed: File) {
    // --- 680. M6, media WebView transform
    // lockdown, step 626
    // (docs/M6-MEDIA-WEBVIEW-TRANSFORM.md).
    val src = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "media/AndroidMediaDecoderSource.kt",
    ).readText()
    fun count(needle: String): Int =
        src.split(needle).size - 1
    check("media webview transform rotation zero") {
        count("webView.rotation = 0f") == 1 &&
            count("webView.rotationX = 0f") == 1 &&
            count("webView.rotationY = 0f") == 1
    }
    check("media webview transform scale one") {
        count("webView.scaleX = 1f") == 1 &&
            count("webView.scaleY = 1f") == 1
    }
    check("media webview transform translation zero") {
        count("webView.translationX = 0f") == 1 &&
            count("webView.translationY = 0f") == 1
    }
    check("media webview transform helper once") {
        count("private fun lockDownTransform(") == 1 &&
            count(".rotation") == 3 &&
            count(".scaleX") == 1 &&
            count(".translationX") == 1
    }
    check("media webview transform both webviews") {
        count("lockDownTransform(webView)") == 1 &&
            count("lockDownTransform(transport)") == 1
    }
    check("media webview transform before script") {
        val lock = src.indexOf(
            "lockDownTransform(webView)\n" +
                "        // M6 step 627:",
        )
        val script = src.indexOf(
            "webView.settings.javaScriptEnabled = true",
        )
        lock >= 0 && script > lock
    }
    check("media webview transform transport pinned") {
        count(
            "lockDownTransform(transport)\n" +
                "                // M6 step 627:",
        ) == 1
    }
    check("media webview transform prior pins stand") {
        count("lockDownElevation(webView)") == 1 &&
            count("lockDownElevation(transport)") == 1 &&
            count("lockDownAlpha(webView)") == 1 &&
            count("WebView(context)") == 2 &&
            count("settings.javaScriptEnabled = true") == 1
    }
}
