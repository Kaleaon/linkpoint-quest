package app.linkpoint.quest.tools

import app.linkpoint.quest.haptics.DefaultVibratorState
import app.linkpoint.quest.haptics.defaultVibratorIsNoted
import app.linkpoint.quest.haptics.defaultVibratorLoopLine
import app.linkpoint.quest.haptics.defaultVibratorState
import app.linkpoint.quest.haptics.defaultVibratorStatusWord
import java.io.File

/**
 * ProbeHarness section 1073 (M6 step 1019)
 * lives in its own file, like sections
 * 332-1072. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1018 named
 * VibratorManager.getDefaultVibrator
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
 * docs/M6-DEFAULT-VIBRATOR-STATE.md.
 */
internal fun defaultVibratorStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/haptics/DefaultVibratorState.kt",
    )

    // --- 1073. M6, default vibrator
    // state, step 1019
    // (docs/M6-DEFAULT-VIBRATOR-STATE.md).
    check("default vibrator: doc exists") {
        File(
            seed,
            "docs/M6-DEFAULT-VIBRATOR-STATE.md",
        ).exists()
    }
    check("default vibrator: reported") {
        defaultVibratorState(true) ==
            DefaultVibratorState.REPORTED
    }
    check("default vibrator: named answers") {
        defaultVibratorState(false) ==
            DefaultVibratorState.UNKNOWN &&
            defaultVibratorState(null) ==
            DefaultVibratorState.UNKNOWN
    }
    check("default vibrator: unread unknown") {
        defaultVibratorState(null) !=
            DefaultVibratorState.REPORTED
    }
    check("default vibrator: noted set") {
        DefaultVibratorState.entries.filter {
            defaultVibratorIsNoted(it)
        } == emptyList<DefaultVibratorState>()
    }
    check("default vibrator: flat word") {
        defaultVibratorStatusWord(
            DefaultVibratorState.UNKNOWN,
        ) == "unknown" &&
            defaultVibratorStatusWord(
                DefaultVibratorState.REPORTED,
            ) == "reported"
    }
    check("default vibrator: loop line") {
        DefaultVibratorState.entries.all {
            defaultVibratorLoopLine(it) == ""
        }
    }
    check("default vibrator: initial read") {
        activity.contains(
            "DefaultVibratorState =\n" +
                "        DefaultVibratorState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyVibratorIdsRead()\n" +
                    "        // M6 step 1019",
            ).let { tail ->
                tail.indexOf(
                    "applyDefaultVibratorRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("default vibrator: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyDefaultVibratorRead()",
        ) &&
            !activity.contains(
                "defaultVibratorListener",
            )
    }
    check("default vibrator: status lines") {
        activity.contains(
            "\"Default vibrator: \" +",
        ) &&
            activity.contains(
                "defaultVibratorStatusWord(",
            ) &&
            activity.contains(
                "defaultVibratorLoopLine(",
            )
    }
    check("default vibrator: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "?.defaultVibrator != null",
            ) &&
            activity.contains(
                "SDK_INT >= 31",
            )
    }
    check("default vibrator: own words") {
        DefaultVibratorState.entries
            .map { defaultVibratorStatusWord(it) }
            .distinct().size ==
            DefaultVibratorState.entries.size
    }
    vibratorByIdStateChecks(seed)
}
