package app.linkpoint.quest.tools

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * ProbeHarness section 958 (M6 step 904)
 * lives in its own file, like sections
 * 332-957. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 903's candidate — the
 * other manifest/platform declarations
 * the shell never got. The activity
 * carried no VR category (Horizon OS
 * would classify it as a 2D panel app),
 * no headtracking feature, no
 * configChanges (the activity holds the
 * whole session in fields and implements
 * neither onSaveInstanceState nor
 * onConfigurationChanged, so any config
 * change recreates it and drops the
 * wearer out of the world), standard
 * launchMode (a shell relaunch stacks a
 * second instance beside the live
 * circuit/native session), no
 * screenOrientation, and allowBackup
 * defaulted true over the persisted
 * chat/IM/group logs, ledger and saved
 * account names. Shell-owned, no SEAM.
 * Docs: docs/M6-MANIFEST-VR.md.
 */
internal fun manifestVrChecks(seed: File) {
    val manifestFile = File(
        seed,
        "app/src/main/AndroidManifest.xml",
    )
    val manifest = manifestFile.readText()
    fun count(needle: String): Int =
        manifest.split(needle).size - 1
    fun read(path: String): String =
        File(seed, path).readText()

    // --- 958. M6, manifest VR
    // presentation declarations, step 904
    // (docs/M6-MANIFEST-VR.md).
    check("manifest vr: doc referenced") {
        manifest.contains("M6-MANIFEST-VR.md")
    }
    check("manifest vr: well-formed xml") {
        runCatching {
            DocumentBuilderFactory.newInstance()
                .newDocumentBuilder()
                .parse(manifestFile)
                .documentElement.tagName == "manifest"
        }.getOrDefault(false)
    }
    check("manifest vr: vr category once") {
        count(
            "<category android:name=" +
                "\"com.oculus.intent.category.VR\" />",
        ) == 1 &&
            count(
                "<category android:name=" +
                    "\"android.intent.category.LAUNCHER\" />",
            ) == 1
    }
    check("manifest vr: headtracking optional v1") {
        count(
            "<uses-feature android:name=" +
                "\"android.hardware.vr.headtracking\" " +
                "android:required=\"false\" " +
                "android:version=\"1\" />",
        ) == 1
    }
    check("manifest vr: configChanges set") {
        val set = "screenSize|screenLayout|orientation|" +
            "keyboardHidden|keyboard|navigation|uiMode|" +
            "locale|fontScale|density|layoutDirection"
        count("android:configChanges=\"$set\"") == 1
    }
    check("manifest vr: singleTask landscape exported") {
        count("android:launchMode=\"singleTask\"") == 1 &&
            count(
                "android:screenOrientation=\"landscape\"",
            ) == 1 &&
            count("android:exported=\"true\"") == 1 &&
            count("android:name=\".QuestVrActivity\"") == 1
    }
    check("manifest vr: backup off once") {
        count("android:allowBackup=\"false\"") == 1 &&
            count("android:allowBackup=\"true\"") == 0 &&
            manifest.substring(
                manifest.indexOf("<application"),
            ).contains("android:allowBackup=\"false\"")
    }
    check("manifest vr: focusaware once") {
        count(
            "<meta-data android:name=" +
                "\"com.oculus.vr.focusaware\" " +
                "android:value=\"true\" />",
        ) == 1
    }
    check("manifest vr: need still stands") {
        read(
            "app/src/main/kotlin/app/linkpoint/" +
                "quest/QuestVrActivity.kt",
        ).let { activity ->
            !activity.contains("onSaveInstanceState") &&
                !activity.contains("onConfigurationChanged") &&
                activity.contains("CHAT_LOG_PREFS") &&
                activity.contains("IM_LOG_PREFS") &&
                activity.contains("LEDGER_PREFS")
        }
    }
    check("manifest vr: no creep, theme stands") {
        !manifest.contains(
            "android:name=\"com.oculus.supportedDevices\"",
        ) && count(
            // Step 907 replaced the stock theme
            // with the viewer's own style.
            "android:theme=" +
                "\"@style/Theme.LinkpointQuest\"",
        ) == 1 && count(
            "android:usesCleartextTraffic=\"true\"",
        ) == 1
    }
    manifestBackupChecks(seed)
}
