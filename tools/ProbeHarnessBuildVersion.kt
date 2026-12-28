package app.linkpoint.quest.tools

import app.linkpoint.quest.QuestBuildInfo
import java.io.File

/**
 * ProbeHarness section 962 (M6 step 908)
 * lives in its own file, like sections
 * 332-961. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 907's candidate — build
 * version identity still declared
 * versionCode 1 / versionName 0.1.0-M1 at
 * M6. The surfaces agreed (Gradle
 * declaration, QuestBuildInfo constant,
 * login viewerVersion) but only by hand
 * sync, and all three were stale: the grid
 * was told every build since M1 was the M1
 * skeleton, and versionCode 1 gave Android
 * / Horizon / any future self-update check
 * no way to tell an M6 build from an M1
 * one. No about/status surface reports a
 * version yet. Fix: the Gradle declaration
 * is the single source of truth (AGP
 * stamps it into the package), the shell
 * reads the installed versionName back via
 * PackageManager for login, the constant
 * is demoted to a harness-pinned fallback,
 * and the identity advances the smallest
 * honest step — 0.1.0-M6, versionCode 2 —
 * claiming no release scheme (Joe's call
 * with distribution). Shell-owned, no
 * SEAM, no wire change (same login
 * `version` field, truer value).
 * Docs: docs/M6-BUILD-VERSION.md.
 */
internal fun buildVersionChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val gradle = read("app/build.gradle.kts")
    val buildInfo = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestBuildInfo.kt",
    )
    val packageVersion = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestPackageVersion.kt",
    )
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val manifest = read(
        "app/src/main/AndroidManifest.xml",
    )
    fun countIn(text: String, needle: String): Int =
        text.split(needle).size - 1

    // --- 962. M6, build version identity,
    // step 908 (docs/M6-BUILD-VERSION.md).
    check("build version: doc referenced") {
        countIn(gradle, "docs/M6-BUILD-VERSION.md") >= 1 &&
            countIn(
                buildInfo,
                "docs/M6-BUILD-VERSION.md",
            ) >= 1 &&
            File(seed, "docs/M6-BUILD-VERSION.md").exists()
    }
    check("build version: gradle versionName M6") {
        countIn(gradle, "versionName = \"0.1.0-M6\"") == 1
    }
    check("build version: gradle versionCode 2") {
        countIn(gradle, "versionCode = 2") == 1 &&
            countIn(gradle, "versionCode = 1") == 0
    }
    check("build version: fallback matches gradle") {
        QuestBuildInfo.VERSION_NAME == "0.1.0-M6" &&
            gradle.contains(
                "versionName = \"" +
                    QuestBuildInfo.VERSION_NAME + "\"",
            )
    }
    check("build version: resolve reported wins") {
        QuestBuildInfo.resolve("0.2.0-M7") == "0.2.0-M7" &&
            QuestBuildInfo.resolve(" 0.2.0-M7 ") ==
                "0.2.0-M7"
    }
    check("build version: resolve fallback") {
        QuestBuildInfo.resolve(null) ==
            QuestBuildInfo.VERSION_NAME &&
            QuestBuildInfo.resolve("") ==
                QuestBuildInfo.VERSION_NAME &&
            QuestBuildInfo.resolve("   ") ==
                QuestBuildInfo.VERSION_NAME
    }
    check("build version: login reads package") {
        // Step 909: read once into packageVersion,
        // shared by login + about surfaces.
        countIn(
            activity,
            "packageVersion = " +
                "questPackageVersionName(this)",
        ) == 1 &&
            countIn(
                activity,
                "viewerVersion = packageVersion,",
            ) == 1 &&
            countIn(
                activity,
                "QuestBuildInfo.VERSION_NAME",
            ) == 0
    }
    check("build version: package query shape") {
        countIn(
            packageVersion, "context.packageManager",
        ) == 1 &&
            countIn(
                packageVersion,
                "getPackageInfo(context.packageName, 0)",
            ) == 1 &&
            countIn(
                packageVersion,
                "PackageManager.NameNotFoundException",
            ) == 1 &&
            countIn(
                packageVersion,
                "QuestBuildInfo.resolve(reported)",
            ) == 1 &&
            !buildInfo.contains("import android")
    }
    check("build version: no M1 identity left") {
        val appSrc = File(seed, "app/src")
        appSrc.walkTopDown()
            .filter { it.isFile }
            .none { it.readText().contains("0.1.0-M1") } &&
            !gradle.contains("0.1.0-M1")
    }
    check("build version: prior declarations stand") {
        countIn(
            manifest,
            "android:theme=" +
                "\"@style/Theme.LinkpointQuest\"",
        ) == 1 &&
            countIn(
                manifest,
                "android:icon=\"@mipmap/ic_launcher\"",
            ) == 1 &&
            countIn(
                manifest,
                "<category android:name=" +
                    "\"com.oculus.intent.category.VR\" />",
            ) == 1
    }
    aboutVersionChecks(seed)
}
