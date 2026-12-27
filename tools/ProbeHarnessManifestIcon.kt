package app.linkpoint.quest.tools

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * ProbeHarness section 960 (M6 step 906)
 * lives in its own file, like sections
 * 332-959. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 905's candidate — launcher
 * icon/banner resources. The manifest
 * declared no android:icon, so the Horizon
 * shell showed the default system icon.
 * Fix: adaptive vector icon + roundIcon
 * (minSdk 29 is past the v26 floor, so no
 * raster densities), navy background, teal
 * ring + amber point foreground inside the
 * safe zone, monochrome layer for themed
 * icons. No banner (Android TV form; Quest
 * store art is console-uploaded and part
 * of Joe's distribution question).
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-MANIFEST-ICON.md.
 */
internal fun manifestIconChecks(seed: File) {
    val manifest = File(
        seed,
        "app/src/main/AndroidManifest.xml",
    ).readText()
    fun count(needle: String): Int =
        manifest.split(needle).size - 1
    fun read(path: String): String =
        File(seed, path).readText()
    fun rootTag(path: String): String =
        runCatching {
            DocumentBuilderFactory.newInstance()
                .newDocumentBuilder()
                .parse(File(seed, path))
                .documentElement.tagName
        }.getOrDefault("")
    fun layers(path: String): Boolean =
        read(path).let { xml ->
            listOf(
                "<background android:drawable=" +
                    "\"@color/ic_launcher_background\" />",
                "<foreground android:drawable=" +
                    "\"@drawable/ic_launcher_foreground\" />",
                "<monochrome android:drawable=" +
                    "\"@drawable/ic_launcher_foreground\" />",
            ).all { xml.split(it).size - 1 == 1 }
        }
    val foreground = read(
        "app/src/main/res/drawable/" +
            "ic_launcher_foreground.xml",
    )

    // --- 960. M6, manifest launcher icon,
    // step 906 (docs/M6-MANIFEST-ICON.md).
    check("manifest icon: doc referenced") {
        manifest.contains("M6-MANIFEST-ICON.md")
    }
    check("manifest icon: declared once") {
        count(
            "android:icon=\"@mipmap/ic_launcher\"",
        ) == 1 && count(
            "android:roundIcon=" +
                "\"@mipmap/ic_launcher_round\"",
        ) == 1 && manifest.substring(
            manifest.indexOf("<application"),
        ).let { app ->
            app.contains("android:icon=") &&
                app.contains("android:roundIcon=")
        }
    }
    check("manifest icon: adaptive roots") {
        rootTag(
            "app/src/main/res/mipmap-anydpi-v26/" +
                "ic_launcher.xml",
        ) == "adaptive-icon" && rootTag(
            "app/src/main/res/mipmap-anydpi-v26/" +
                "ic_launcher_round.xml",
        ) == "adaptive-icon"
    }
    check("manifest icon: layers once") {
        layers(
            "app/src/main/res/mipmap-anydpi-v26/" +
                "ic_launcher.xml",
        ) && layers(
            "app/src/main/res/mipmap-anydpi-v26/" +
                "ic_launcher_round.xml",
        )
    }
    check("manifest icon: background colour") {
        rootTag(
            "app/src/main/res/values/" +
                "ic_launcher_colors.xml",
        ) == "resources" && read(
            "app/src/main/res/values/" +
                "ic_launcher_colors.xml",
        ).contains(
            "<color name=\"ic_launcher_background\">" +
                "#0B1F2A</color>",
        )
    }
    check("manifest icon: foreground vector") {
        rootTag(
            "app/src/main/res/drawable/" +
                "ic_launcher_foreground.xml",
        ) == "vector" &&
            foreground.contains(
                "android:viewportWidth=\"108\"",
            ) && foreground.contains(
                "android:viewportHeight=\"108\"",
            )
    }
    check("manifest icon: ring and point") {
        foreground.contains(
            "android:strokeColor=\"#2EC4B6\"",
        ) && foreground.contains(
            "android:fillColor=\"#F2A541\"",
        ) && foreground.split("<path").size - 1 == 2
    }
    check("manifest icon: no banner/raster") {
        count("android:banner=") == 0 &&
            listOf(
                "mipmap-mdpi", "mipmap-hdpi",
                "mipmap-xhdpi", "mipmap-xxhdpi",
                "mipmap-xxxhdpi",
            ).none { dir ->
                File(seed, "app/src/main/res/$dir")
                    .exists()
            }
    }
    check("manifest icon: minSdk past v26") {
        read("app/build.gradle.kts")
            .contains("minSdk = 29")
    }
    check("manifest icon: prior stands") {
        count(
            "android:usesCleartextTraffic=\"true\"",
        ) == 1 && count(
            "android:allowBackup=\"false\"",
        ) == 1 && count(
            "<category android:name=" +
                "\"com.oculus.intent.category.VR\" />",
        ) == 1
    }
    // Section 961 lands here next run.
}
