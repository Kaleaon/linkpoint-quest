package app.linkpoint.quest.tools

import app.linkpoint.quest.haptics.VibratorByIdState
import app.linkpoint.quest.haptics.vibratorByIdIsNoted
import app.linkpoint.quest.haptics.vibratorByIdLoopLine
import app.linkpoint.quest.haptics.vibratorByIdState
import app.linkpoint.quest.haptics.vibratorByIdStatusWord
import java.io.File

/**
 * ProbeHarness section 1074 (M6 step 1020)
 * lives in its own file, like sections
 * 332-1073. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1018 named
 * VibratorManager.getVibratorById
 * next; it (since API 31,
 * above minSdk 29, guarded
 * read) was still unread; a
 * refused read, a missing
 * service, a null answer, or
 * a platform below API 31
 * is unknown, never absent;
 * no state speaks in-world;
 * nothing ever vibrated, the
 * object never stored or
 * shown. Fix: read at
 * create, re-read on resume
 * (no listener), flat status
 * always names it, nothing
 * gated, no permission
 * needed. Shell-owned, no
 * SEAM, no wire. Docs:
 * docs/M6-VIBRATOR-BY-ID-STATE.md.
 */
internal fun vibratorByIdStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/haptics/VibratorByIdState.kt",
    )

    // --- 1074. M6, vibrator by id
    // state, step 1020
    // (docs/M6-VIBRATOR-BY-ID-STATE.md).
    check("vibrator by id: doc exists") {
        File(
            seed,
            "docs/M6-VIBRATOR-BY-ID-STATE.md",
        ).exists()
    }
    check("vibrator by id: reported") {
        vibratorByIdState(true) ==
            VibratorByIdState.REPORTED
    }
    check("vibrator by id: named answers") {
        vibratorByIdState(false) ==
            VibratorByIdState.UNKNOWN &&
            vibratorByIdState(null) ==
            VibratorByIdState.UNKNOWN
    }
    check("vibrator by id: unread unknown") {
        vibratorByIdState(null) !=
            VibratorByIdState.REPORTED
    }
    check("vibrator by id: noted set") {
        VibratorByIdState.entries.filter {
            vibratorByIdIsNoted(it)
        } == emptyList<VibratorByIdState>()
    }
    check("vibrator by id: flat word") {
        vibratorByIdStatusWord(
            VibratorByIdState.UNKNOWN,
        ) == "unknown" &&
            vibratorByIdStatusWord(
                VibratorByIdState.REPORTED,
            ) == "reported"
    }
    check("vibrator by id: loop line") {
        VibratorByIdState.entries.all {
            vibratorByIdLoopLine(it) == ""
        }
    }
    check("vibrator by id: initial read") {
        activity.contains(
            "VibratorByIdState =\n" +
                "        VibratorByIdState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyDefaultVibratorRead()\n" +
                    "        // M6 step 1020",
            ).let { tail ->
                tail.indexOf(
                    "applyVibratorByIdRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("vibrator by id: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyVibratorByIdRead()",
        ) &&
            !activity.contains(
                "vibratorByIdListener",
            )
    }
    check("vibrator by id: status lines") {
        activity.contains(
            "\"Vibrator by id: \" +",
        ) &&
            activity.contains(
                "vibratorByIdStatusWord(",
            ) &&
            activity.contains(
                "vibratorByIdLoopLine(",
            )
    }
    check("vibrator by id: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "manager.getVibrator(firstId)",
            ) &&
            activity.contains(
                "SDK_INT >= 31",
            )
    }
    check("vibrator by id: own words") {
        VibratorByIdState.entries
            .map { vibratorByIdStatusWord(it) }
            .distinct().size ==
            VibratorByIdState.entries.size
    }
    inputDeviceVibratorManagerStateChecks(seed)
}
