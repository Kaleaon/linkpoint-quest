package app.linkpoint.quest.tools

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * ProbeHarness section 961 (M6 step 907)
 * lives in its own file, like sections
 * 332-960. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 906's candidate — the
 * platform declarations left (app label
 * locales, theme/splash). The label was a
 * hardcoded manifest literal with no
 * strings.xml; the theme was the stock
 * material-dark grey, not the navy/teal
 * panel palette the flat form and cold
 * start should wear; and Quest OS (12L)
 * showed a system splash with no
 * windowSplashScreen items naming its
 * ground or icon. Fix: app_name string
 * (no fake locale trees), linkpoint_accent
 * colour, Theme.LinkpointQuest re-grounding
 * the stock dark parent on the icon navy,
 * splash items in values-v31 (API 31+
 * attributes, minSdk 29). Shell-owned, no
 * SEAM, no wire.
 * Docs: docs/M6-MANIFEST-THEME.md.
 */
internal fun manifestThemeChecks(seed: File) {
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
    val strings = read(
        "app/src/main/res/values/strings.xml",
    )
    val colors = read(
        "app/src/main/res/values/colors.xml",
    )
    val themes = read(
        "app/src/main/res/values/themes.xml",
    )
    val splash = read(
        "app/src/main/res/values-v31/themes.xml",
    )

    // --- 961. M6, manifest label/theme/
    // splash, step 907
    // (docs/M6-MANIFEST-THEME.md).
    check("manifest theme: doc referenced") {
        count("docs/M6-MANIFEST-THEME.md") >= 1 &&
            File(
                seed,
                "docs/M6-MANIFEST-THEME.md",
            ).exists()
    }
    check("manifest theme: label resource") {
        count(
            "android:label=\"@string/app_name\"",
        ) == 1 && count(
            "android:label=\"Linkpoint Quest\"",
        ) == 0
    }
    check("manifest theme: own theme") {
        count(
            "android:theme=" +
                "\"@style/Theme.LinkpointQuest\"",
        ) == 1 && count(
            "@android:style/Theme.Material" +
                ".NoActionBar\"",
        ) == 0
    }
    check("manifest theme: app_name string") {
        rootTag(
            "app/src/main/res/values/strings.xml",
        ) == "resources" && strings.contains(
            "<string name=\"app_name\" " +
                "translatable=\"false\">" +
                "Linkpoint Quest</string>",
        )
    }
    check("manifest theme: no fake locales") {
        File(seed, "app/src/main/res")
            .listFiles().orEmpty()
            .none { dir ->
                dir.name.matches(
                    Regex("values-[a-z]{2}.*"),
                ) && dir.name != "values-v31"
            }
    }
    check("manifest theme: accent colour") {
        rootTag(
            "app/src/main/res/values/colors.xml",
        ) == "resources" && colors.contains(
            "<color name=\"linkpoint_accent\">" +
                "#2EC4B6</color>",
        )
    }
    check("manifest theme: base style") {
        rootTag(
            "app/src/main/res/values/themes.xml",
        ) == "resources" && themes.contains(
            "<style name=" +
                "\"Theme.LinkpointQuest.Base\"",
        ) && themes.contains(
            "parent=\"@android:style/" +
                "Theme.Material.NoActionBar\"",
        ) && themes.contains(
            "<style name=\"Theme.LinkpointQuest\"",
        )
    }
    check("manifest theme: navy ground") {
        listOf(
            "android:windowBackground",
            "android:colorBackground",
            "android:statusBarColor",
            "android:navigationBarColor",
        ).all { attr ->
            themes.contains(
                "<item name=\"$attr\">" +
                    "@color/ic_launcher_background" +
                    "</item>",
            )
        } && themes.contains(
            "<item name=\"android:colorAccent\">" +
                "@color/linkpoint_accent</item>",
        )
    }
    check("manifest theme: v31 splash") {
        rootTag(
            "app/src/main/res/values-v31/" +
                "themes.xml",
        ) == "resources" && splash.contains(
            "parent=\"@style/" +
                "Theme.LinkpointQuest.Base\"",
        ) && listOf(
            "android:windowSplashScreenBackground" to
                "@color/ic_launcher_background",
            "android:windowSplashScreenAnimatedIcon" to
                "@mipmap/ic_launcher",
            "android:windowSplashScreenIcon" +
                "BackgroundColor" to
                "@color/ic_launcher_background",
        ).all { (attr, value) ->
            splash.contains(
                "<item name=\"$attr\">" +
                    "$value</item>",
            )
        }
    }
    check("manifest theme: splash v31 only") {
        !themes.contains("windowSplashScreen") &&
            count(
                "android:icon=" +
                    "\"@mipmap/ic_launcher\"",
            ) == 1 && count(
                "android:usesCleartextTraffic=" +
                    "\"true\"",
            ) == 1 && count(
                "<category android:name=" +
                    "\"com.oculus.intent" +
                    ".category.VR\" />",
            ) == 1
    }
    // Section 962 lands here next run.
}
