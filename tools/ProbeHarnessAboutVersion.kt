package app.linkpoint.quest.tools

import app.linkpoint.quest.QuestBuildInfo
import app.linkpoint.quest.xr.LoginFormState
import app.linkpoint.quest.xr.renderLoginFormPixels
import java.io.File

/**
 * ProbeHarness section 963 (M6 step 909)
 * lives in its own file, like sections
 * 332-962. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 908's candidate — about /
 * status surface reporting the package
 * version. Step 908 made the Gradle
 * declaration the source of truth and
 * login reads it back via PackageManager,
 * but the wearer could not see build
 * identity anywhere in-viewer: the flat
 * form showed probe status + login, the
 * VR panel showed LINKPOINT + fields +
 * status, neither named the version.
 * Fix: the activity reads the package
 * version once in onCreate and shares
 * that one value with login, a flat
 * about subtitle under the Log in
 * heading (QuestBuildInfo.aboutLine,
 * pure), and the VR panel via
 * LoginFormState.version drawn under
 * the title in the free row above the
 * first field. No new field, no rect,
 * no click logic — onPanelClick is at
 * the JVM method limit and untouched.
 * Blank version draws nothing, so
 * pre-snapshot renders are unchanged.
 * Shell-owned, no SEAM, no wire.
 * Docs: docs/M6-ABOUT-VERSION.md.
 */
internal fun aboutVersionChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val buildInfo = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestBuildInfo.kt",
    )
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val pixels = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/xr/LoginFormPixels.kt",
    )
    val gradle = read("app/build.gradle.kts")
    fun countIn(text: String, needle: String): Int =
        text.split(needle).size - 1

    // --- 963. M6, about version surface,
    // step 909 (docs/M6-ABOUT-VERSION.md).
    check("about version: doc referenced") {
        countIn(
            buildInfo, "docs/M6-ABOUT-VERSION.md",
        ) >= 1 &&
            countIn(
                activity,
                "docs/M6-ABOUT-VERSION.md",
            ) >= 1 &&
            countIn(
                pixels, "docs/M6-ABOUT-VERSION.md",
            ) >= 1 &&
            File(
                seed, "docs/M6-ABOUT-VERSION.md",
            ).exists()
    }
    check("about version: line reported wins") {
        QuestBuildInfo.aboutLine("0.2.0-M7") ==
            "Linkpoint Quest 0.2.0-M7" &&
            QuestBuildInfo.aboutLine(" 0.2.0-M7 ") ==
                "Linkpoint Quest 0.2.0-M7"
    }
    check("about version: line fallback") {
        QuestBuildInfo.aboutLine(null) ==
            "Linkpoint Quest " +
            QuestBuildInfo.VERSION_NAME &&
            QuestBuildInfo.aboutLine("") ==
                QuestBuildInfo.aboutLine(null) &&
            QuestBuildInfo.aboutLine("   ") ==
                QuestBuildInfo.aboutLine(null)
    }
    check("about version: one package read") {
        countIn(
            activity, "questPackageVersionName(this)",
        ) == 1 &&
            countIn(
                activity,
                "viewerVersion = packageVersion,",
            ) == 1 &&
            countIn(
                activity,
                "private lateinit var packageVersion",
            ) == 1
    }
    check("about version: flat subtitle") {
        countIn(
            activity,
            "QuestBuildInfo.aboutLine(packageVersion)",
        ) == 1 &&
            !activity.contains("0.1.0-M6")
    }
    check("about version: snapshot carries it") {
        countIn(
            activity, "version = packageVersion,",
        ) == 2 &&
            countIn(
                pixels, "val version: String = \"\"",
            ) == 1
    }
    check("about version: state default blank") {
        LoginFormState().version == "" &&
            LoginFormState(version = "0.1.0-M6")
                .toString()
                .contains("version=0.1.0-M6")
    }
    check("about version: pixels show it") {
        val blank = renderLoginFormPixels(
            LoginFormState(), 1024, 512,
        )
        val blankAgain = renderLoginFormPixels(
            LoginFormState(version = "  "),
            1024, 512,
        )
        val shown = renderLoginFormPixels(
            LoginFormState(version = "0.1.0-M6"),
            1024, 512,
        )
        blank.contentEquals(blankAgain) &&
            !blank.contentEquals(shown)
    }
    check("about version: pixels track value") {
        val m6 = renderLoginFormPixels(
            LoginFormState(version = "0.1.0-M6"),
            1024, 512,
        )
        val m7 = renderLoginFormPixels(
            LoginFormState(version = "0.2.0-M7"),
            1024, 512,
        )
        !m6.contentEquals(m7) &&
            countIn(
                pixels, "state.version.isNotBlank()",
            ) == 1 &&
            countIn(
                pixels, "\"VERSION \" + state.version",
            ) == 1
    }
    check("about version: no field, identity stands") {
        !pixels.contains("LoginFormField.VERSION") &&
            countIn(
                gradle,
                "versionName = \"0.1.0-M6\"",
            ) == 1 &&
            QuestBuildInfo.resolve(null) ==
                QuestBuildInfo.VERSION_NAME
    }
    inWorldAboutChecks(seed)
    // Section 965 lands here next run.
}
