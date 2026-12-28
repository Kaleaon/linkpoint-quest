package app.linkpoint.quest.tools

import app.linkpoint.quest.power.AppStandbyBucketState
import app.linkpoint.quest.power.appStandbyBucketIsWarning
import app.linkpoint.quest.power.appStandbyBucketLoopLine
import app.linkpoint.quest.power.appStandbyBucketState
import app.linkpoint.quest.power.appStandbyBucketStatusWord
import java.io.File

/**
 * ProbeHarness section 987 (M6 step 933)
 * lives in its own file, like sections
 * 332-986. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-932 claimed
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode, data saver and background
 * restriction; the standby bucket
 * behind step 932's binary verdict
 * was still unclaimed — nothing
 * read getAppStandbyBucket, so how
 * hard the platform defers this
 * app (exempted through never) had
 * no word, distinct from the
 * restricted yes/no (932), data
 * saver (a network policy), doze
 * (the device sleeping) and
 * power-save (a battery policy).
 * Fix: getAppStandbyBucket read at
 * create and refreshed on resume
 * (no broadcast exists for it; the
 * bucket moves in settings / with
 * use and returning re-reads),
 * flat status always names it,
 * in-world line speaks only at
 * restricted and never, unknown
 * never alarms and is not active,
 * nothing gated and no exemption
 * ask claimed. Shell-owned, no
 * SEAM, no wire, no permission.
 * Docs:
 * docs/M6-APP-STANDBY-BUCKET-STATE.md.
 */
internal fun appStandbyBucketStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val manifest = read(
        "app/src/main/AndroidManifest.xml",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/power/AppStandbyBucketState.kt",
    )

    // --- 987. M6, app standby bucket
    // state, step 933
    // (docs/M6-APP-STANDBY-BUCKET-STATE.md).
    check("app standby bucket state: doc exists") {
        File(
            seed,
            "docs/M6-APP-STANDBY-BUCKET-STATE.md",
        ).exists()
    }
    check("app standby bucket state: reads classify") {
        appStandbyBucketState(5) ==
            AppStandbyBucketState.EXEMPTED &&
            appStandbyBucketState(10) ==
            AppStandbyBucketState.ACTIVE &&
            appStandbyBucketState(20) ==
            AppStandbyBucketState.WORKING_SET &&
            appStandbyBucketState(30) ==
            AppStandbyBucketState.FREQUENT &&
            appStandbyBucketState(40) ==
            AppStandbyBucketState.RARE &&
            appStandbyBucketState(45) ==
            AppStandbyBucketState.RESTRICTED &&
            appStandbyBucketState(50) ==
            AppStandbyBucketState.NEVER
    }
    check("app standby bucket state: unread/other is unknown, not active") {
        appStandbyBucketState(null) ==
            AppStandbyBucketState.UNKNOWN &&
            appStandbyBucketState(null) !=
            AppStandbyBucketState.ACTIVE &&
            appStandbyBucketState(0) ==
            AppStandbyBucketState.UNKNOWN &&
            appStandbyBucketState(99) ==
            AppStandbyBucketState.UNKNOWN
    }
    check("app standby bucket state: warning only restricted/never") {
        !appStandbyBucketIsWarning(
            AppStandbyBucketState.UNKNOWN,
        ) &&
            !appStandbyBucketIsWarning(
                AppStandbyBucketState.EXEMPTED,
            ) &&
            !appStandbyBucketIsWarning(
                AppStandbyBucketState.ACTIVE,
            ) &&
            !appStandbyBucketIsWarning(
                AppStandbyBucketState.WORKING_SET,
            ) &&
            !appStandbyBucketIsWarning(
                AppStandbyBucketState.FREQUENT,
            ) &&
            !appStandbyBucketIsWarning(
                AppStandbyBucketState.RARE,
            ) &&
            appStandbyBucketIsWarning(
                AppStandbyBucketState.RESTRICTED,
            ) &&
            appStandbyBucketIsWarning(
                AppStandbyBucketState.NEVER,
            )
    }
    check("app standby bucket state: flat word names state") {
        appStandbyBucketStatusWord(
            AppStandbyBucketState.UNKNOWN,
        ) == "unknown" &&
            appStandbyBucketStatusWord(
                AppStandbyBucketState.EXEMPTED,
            ) == "exempted" &&
            appStandbyBucketStatusWord(
                AppStandbyBucketState.ACTIVE,
            ) == "active" &&
            appStandbyBucketStatusWord(
                AppStandbyBucketState.WORKING_SET,
            ) == "working set" &&
            appStandbyBucketStatusWord(
                AppStandbyBucketState.FREQUENT,
            ) == "frequent" &&
            appStandbyBucketStatusWord(
                AppStandbyBucketState.RARE,
            ) == "rare" &&
            appStandbyBucketStatusWord(
                AppStandbyBucketState.RESTRICTED,
            ) == "restricted" &&
            appStandbyBucketStatusWord(
                AppStandbyBucketState.NEVER,
            ) == "never"
    }
    check("app standby bucket state: loop line speaks only restricted/never") {
        appStandbyBucketLoopLine(
            AppStandbyBucketState.UNKNOWN,
        ) == "" &&
            appStandbyBucketLoopLine(
                AppStandbyBucketState.EXEMPTED,
            ) == "" &&
            appStandbyBucketLoopLine(
                AppStandbyBucketState.ACTIVE,
            ) == "" &&
            appStandbyBucketLoopLine(
                AppStandbyBucketState.WORKING_SET,
            ) == "" &&
            appStandbyBucketLoopLine(
                AppStandbyBucketState.FREQUENT,
            ) == "" &&
            appStandbyBucketLoopLine(
                AppStandbyBucketState.RARE,
            ) == "" &&
            appStandbyBucketLoopLine(
                AppStandbyBucketState.RESTRICTED,
            ) == " — STANDBY RESTRICTED" &&
            appStandbyBucketLoopLine(
                AppStandbyBucketState.NEVER,
            ) == " — STANDBY NEVER"
    }
    check("app standby bucket state: initial read at create") {
        // UNKNOWN until a read lands;
        // the read stands after the
        // background-restricted read,
        // before first render.
        activity.contains(
            "private var appStandbyBucketStateValue: " +
                "AppStandbyBucketState =\n" +
                "        AppStandbyBucketState.UNKNOWN",
        ) &&
            activity.contains("appStandbyBucket") &&
            activity.substringAfter(
                "applyBackgroundRestrictedRead()\n" +
                    "        // M6 step 933",
            ).let { tail ->
                tail.indexOf(
                    "applyAppStandbyBucketRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("app standby bucket state: resume refreshes") {
        // No broadcast exists for the
        // bucket; returning from
        // settings re-reads, beside
        // the step-932 background
        // refresh.
        activity.substringAfter(
            "override fun onResume()",
        ).substringBefore(
            "registerBecomingNoisy()",
        ).let { head ->
            head.contains(
                "applyBackgroundRestrictedRead()",
            ) &&
                head.contains(
                    "applyAppStandbyBucketRead()",
                )
        }
    }
    check("app standby bucket state: status lines carry it") {
        activity.contains("\"Standby: \" +") &&
            activity.contains(
                "appStandbyBucketStatusWord(",
            ) &&
            activity.contains(
                "appStandbyBucketLoopLine(",
            )
    }
    check("app standby bucket state: no permission, nothing gated") {
        !manifest.contains("PACKAGE_USAGE_STATS") &&
            !activity.contains("PACKAGE_USAGE_STATS") &&
            !model.contains("import android") &&
            !activity.contains(
                "ACTION_APPLICATION_DETAILS_SETTINGS",
            )
    }
    check("app standby bucket state: restricted/never warn on own words") {
        // Each far bucket speaks its
        // own word; neither is the
        // milder buckets' silence.
        appStandbyBucketLoopLine(
            appStandbyBucketState(45),
        ) == " — STANDBY RESTRICTED" &&
            appStandbyBucketLoopLine(
                appStandbyBucketState(50),
            ) == " — STANDBY NEVER" &&
            appStandbyBucketState(45) !=
            appStandbyBucketState(50)
    }
    check("app standby bucket state: granularity beyond the binary") {
        // Rare defers heavily yet is
        // not step 932's restricted:
        // named on the flat line,
        // silent in-world.
        appStandbyBucketState(40) !=
            AppStandbyBucketState.RESTRICTED &&
            appStandbyBucketStatusWord(
                appStandbyBucketState(40),
            ) == "rare" &&
            appStandbyBucketLoopLine(
                appStandbyBucketState(40),
            ) == ""
    }
    interactiveStateChecks(seed)
}
