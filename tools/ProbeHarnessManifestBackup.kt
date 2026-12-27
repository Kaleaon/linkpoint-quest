package app.linkpoint.quest.tools

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * ProbeHarness section 959 (M6 step 905)
 * lives in its own file, like sections
 * 332-958. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 904's candidate — the
 * remaining platform declarations.
 * Icon/banner: there is no res/ tree at
 * all, so no icon is declared or
 * referenced (nothing broken, shell shows
 * the default; a real icon is its own
 * step). extractNativeLibs: every native
 * load is System.loadLibrary("quest_xr")
 * and AGP's default non-legacy packaging
 * loads page-aligned .so files straight
 * from the APK, so extraction is not
 * needed. largeHeap: the heavy memory
 * (Filament, textures, OpenXR) is native
 * / off-heap and there is no OOM
 * evidence, so it stays undeclared.
 * queries: nothing resolves intents (no
 * startActivity / ACTION_VIEW in the
 * shell), so no queries element is owed.
 * The real gap was dataExtractionRules:
 * step 904's allowBackup=false stops
 * cloud backup at targetSdk 35 but not
 * device-to-device transfer on Android
 * 12+ (Quest OS is 12L-based), and
 * minSdk 29 devices read the legacy
 * fullBackupContent file — neither
 * existed, so the persisted chat/IM/
 * group logs, ledger and saved account
 * names would still migrate to a new
 * headset. Shell-owned, no SEAM.
 * Docs: docs/M6-MANIFEST-BACKUP.md.
 */
internal fun manifestBackupChecks(seed: File) {
    val manifestFile = File(
        seed,
        "app/src/main/AndroidManifest.xml",
    )
    val manifest = manifestFile.readText()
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
    val domains = listOf(
        "root", "file", "database",
        "sharedpref", "external",
    )
    fun excludesAll(section: String): Boolean =
        domains.all { domain ->
            section.split(
                "<exclude domain=\"$domain\" " +
                    "path=\".\" />",
            ).size - 1 == 1
        } && !section.contains("<include")
    val extraction = read(
        "app/src/main/res/xml/" +
            "data_extraction_rules.xml",
    )
    val legacy = read(
        "app/src/main/res/xml/backup_rules.xml",
    )

    // --- 959. M6, manifest backup /
    // device-transfer exclusion, step 905
    // (docs/M6-MANIFEST-BACKUP.md).
    check("manifest backup: doc referenced") {
        manifest.contains("M6-MANIFEST-BACKUP.md")
    }
    check("manifest backup: rules attrs once") {
        count(
            "android:dataExtractionRules=" +
                "\"@xml/data_extraction_rules\"",
        ) == 1 && count(
            "android:fullBackupContent=" +
                "\"@xml/backup_rules\"",
        ) == 1 && manifest.substring(
            manifest.indexOf("<application"),
        ).let { app ->
            app.contains("dataExtractionRules") &&
                app.contains("fullBackupContent")
        }
    }
    check("manifest backup: extraction xml root") {
        rootTag(
            "app/src/main/res/xml/" +
                "data_extraction_rules.xml",
        ) == "data-extraction-rules" &&
            rootTag("app/src/main/AndroidManifest.xml") ==
            "manifest"
    }
    check("manifest backup: cloud excludes all") {
        excludesAll(
            extraction.substringAfter("<cloud-backup>")
                .substringBefore("</cloud-backup>"),
        )
    }
    check("manifest backup: transfer excludes all") {
        excludesAll(
            extraction.substringAfter("<device-transfer>")
                .substringBefore("</device-transfer>"),
        )
    }
    check("manifest backup: no include anywhere") {
        !extraction.contains("<include") &&
            !legacy.contains("<include") &&
            extraction.split("<exclude").size - 1 == 10 &&
            legacy.split("<exclude").size - 1 == 5
    }
    check("manifest backup: legacy rules exclude all") {
        rootTag(
            "app/src/main/res/xml/backup_rules.xml",
        ) == "full-backup-content" &&
            excludesAll(legacy)
    }
    check("manifest backup: allowBackup off stands") {
        count("android:allowBackup=\"false\"") == 1 &&
            count("android:allowBackup=\"true\"") == 0
    }
    check("manifest backup: need still stands") {
        read("app/build.gradle.kts").let { gradle ->
            gradle.contains("minSdk = 29") &&
                gradle.contains("targetSdk = 35")
        } && read(
            "app/src/main/kotlin/app/linkpoint/" +
                "quest/QuestVrActivity.kt",
        ).let { activity ->
            activity.contains("CHAT_LOG_PREFS") &&
                activity.contains("IM_LOG_PREFS") &&
                activity.contains("GROUP_LOG_PREFS") &&
                activity.contains("LEDGER_PREFS") &&
                activity.contains("SAVED_ACCOUNTS_PREFS") &&
                activity.contains("getExternalFilesDir")
        }
    }
    check("manifest backup: no creep, prior stands") {
        count("android:largeHeap=") == 0 &&
            count("android:extractNativeLibs=") == 0 &&
            count(
                "android:usesCleartextTraffic=\"true\"",
            ) == 1 && count(
                "<category android:name=" +
                    "\"com.oculus.intent.category.VR\" />",
            ) == 1
    }
    // Section 960 lands here next run.
}
