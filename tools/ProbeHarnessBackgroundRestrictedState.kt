package app.linkpoint.quest.tools

import app.linkpoint.quest.power.BackgroundRestrictedState
import app.linkpoint.quest.power.backgroundRestrictedIsWarning
import app.linkpoint.quest.power.backgroundRestrictedLoopLine
import app.linkpoint.quest.power.backgroundRestrictedState
import app.linkpoint.quest.power.backgroundRestrictedStatusWord
import java.io.File

/**
 * ProbeHarness section 986 (M6 step 932)
 * lives in its own file, like sections
 * 332-985. UNVERIFIED-ON-DEVICE.
 *
 * Survey: steps 921-931 claimed
 * memory trim, becoming-noisy,
 * connectivity, volume stream,
 * battery, thermal, power-save,
 * storage, device idle, airplane
 * mode and data saver; background
 * restriction was still unclaimed —
 * nothing read
 * isBackgroundRestricted, so this
 * app sitting in the restricted
 * standby bucket deferred its
 * background work with no word for
 * the cause, distinct from data
 * saver (a network policy), doze
 * (the device sleeping) and
 * power-save (a battery policy).
 * Fix: isBackgroundRestricted read
 * at create and refreshed on
 * resume (no broadcast exists for
 * it; the wearer toggles it in
 * settings and returns), flat
 * status always names it, in-world
 * line speaks only while
 * restricted, unknown never alarms
 * and is not unrestricted, nothing
 * gated and no exemption ask
 * claimed. Shell-owned, no SEAM,
 * no wire, no permission.
 * Docs: docs/M6-BACKGROUND-RESTRICTED-STATE.md.
 */
internal fun backgroundRestrictedStateChecks(seed: File) {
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
            "quest/power/BackgroundRestrictedState.kt",
    )

    // --- 986. M6, background restricted
    // state, step 932
    // (docs/M6-BACKGROUND-RESTRICTED-STATE.md).
    check("background restricted state: doc exists") {
        File(
            seed,
            "docs/M6-BACKGROUND-RESTRICTED-STATE.md",
        ).exists()
    }
    check("background restricted state: reads classify") {
        backgroundRestrictedState(true) ==
            BackgroundRestrictedState.RESTRICTED &&
            backgroundRestrictedState(false) ==
            BackgroundRestrictedState.UNRESTRICTED
    }
    check("background restricted state: unread is unknown, not unrestricted") {
        backgroundRestrictedState(null) ==
            BackgroundRestrictedState.UNKNOWN &&
            backgroundRestrictedState(null) !=
            BackgroundRestrictedState.UNRESTRICTED
    }
    check("background restricted state: warning only restricted") {
        !backgroundRestrictedIsWarning(
            BackgroundRestrictedState.UNKNOWN,
        ) &&
            !backgroundRestrictedIsWarning(
                BackgroundRestrictedState.UNRESTRICTED,
            ) &&
            backgroundRestrictedIsWarning(
                BackgroundRestrictedState.RESTRICTED,
            )
    }
    check("background restricted state: flat word names state") {
        backgroundRestrictedStatusWord(
            BackgroundRestrictedState.UNKNOWN,
        ) == "unknown" &&
            backgroundRestrictedStatusWord(
                BackgroundRestrictedState.UNRESTRICTED,
            ) == "unrestricted" &&
            backgroundRestrictedStatusWord(
                BackgroundRestrictedState.RESTRICTED,
            ) == "restricted"
    }
    check("background restricted state: loop line speaks only restricted") {
        backgroundRestrictedLoopLine(
            BackgroundRestrictedState.UNKNOWN,
        ) == "" &&
            backgroundRestrictedLoopLine(
                BackgroundRestrictedState.UNRESTRICTED,
            ) == "" &&
            backgroundRestrictedLoopLine(
                BackgroundRestrictedState.RESTRICTED,
            ) == " — BACKGROUND RESTRICTED"
    }
    check("background restricted state: initial read at create") {
        // UNKNOWN until a read lands;
        // the read stands after the
        // data-saver register, before
        // first render.
        activity.contains(
            "private var backgroundRestrictedStateValue: " +
                "BackgroundRestrictedState =\n" +
                "        BackgroundRestrictedState.UNKNOWN",
        ) &&
            activity.contains("isBackgroundRestricted") &&
            activity.substringAfter(
                "registerDataSaverReceiver()\n" +
                    "        // M6 step 932",
            ).let { tail ->
                tail.indexOf(
                    "applyBackgroundRestrictedRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("background restricted state: resume refreshes") {
        // No broadcast exists for the
        // bucket; returning from
        // settings re-reads, beside
        // the step-928 storage refresh.
        activity.substringAfter(
            "override fun onResume()",
        ).substringBefore(
            "registerBecomingNoisy()",
        ).let { head ->
            head.contains("applyStorageRead()") &&
                head.contains(
                    "applyBackgroundRestrictedRead()",
                )
        }
    }
    check("background restricted state: status lines carry it") {
        activity.contains("\"Background: \" +") &&
            activity.contains(
                "backgroundRestrictedStatusWord(",
            ) &&
            activity.contains(
                "backgroundRestrictedLoopLine(",
            )
    }
    check("background restricted state: no permission, nothing gated") {
        !manifest.contains("BACKGROUND") &&
            !model.contains("import android") &&
            !activity.contains(
                "ACTION_APPLICATION_DETAILS_SETTINGS",
            ) &&
            !activity.contains("appStandbyBucket")
    }
    check("background restricted state: restricted is not a data policy") {
        // The bucket is this app's
        // alone: it warns on its own
        // word even though it is
        // neither data saver nor doze.
        backgroundRestrictedState(true) !=
            BackgroundRestrictedState.UNRESTRICTED &&
            backgroundRestrictedLoopLine(
                backgroundRestrictedState(true),
            ) != ""
    }
}
