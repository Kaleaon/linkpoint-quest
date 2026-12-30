package app.linkpoint.quest.tools

import app.linkpoint.quest.haptics.VibratorIdsState
import app.linkpoint.quest.haptics.vibratorIdsIsNoted
import app.linkpoint.quest.haptics.vibratorIdsLoopLine
import app.linkpoint.quest.haptics.vibratorIdsState
import app.linkpoint.quest.haptics.vibratorIdsStatusWord
import java.io.File

/**
 * ProbeHarness section 1072 (M6 step 1018)
 * lives in its own file, like sections
 * 332-1071. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1017 named
 * VibratorManager.getVibratorIds
 * next; it (since API 31,
 * above minSdk 29, guarded
 * read) was still unread; a
 * refused read, a missing
 * service, a platform below
 * API 31, or a malformed
 * array is unknown, never
 * none; no state speaks
 * in-world; nothing ever
 * vibrated, the raw ids and
 * exact count never stored
 * or shown. Fix: read at
 * create, re-read on resume
 * (no listener), flat status
 * always names it, nothing
 * gated, no permission
 * needed. Shell-owned, no
 * SEAM, no wire. Docs:
 * docs/M6-VIBRATOR-IDS-STATE.md.
 */
internal fun vibratorIdsStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/haptics/VibratorIdsState.kt",
    )

    // --- 1072. M6, vibrator ids
    // state, step 1018
    // (docs/M6-VIBRATOR-IDS-STATE.md).
    check("vibrator ids: doc exists") {
        File(
            seed,
            "docs/M6-VIBRATOR-IDS-STATE.md",
        ).exists()
    }
    check("vibrator ids: single") {
        vibratorIdsState(intArrayOf(0)) ==
            VibratorIdsState.SINGLE
    }
    check("vibrator ids: named answers") {
        vibratorIdsState(intArrayOf()) ==
            VibratorIdsState.NONE &&
            vibratorIdsState(intArrayOf(0, 1)) ==
            VibratorIdsState.MULTIPLE &&
            vibratorIdsState(intArrayOf(-1)) ==
            VibratorIdsState.UNKNOWN &&
            vibratorIdsState(intArrayOf(0, 0)) ==
            VibratorIdsState.UNKNOWN
    }
    check("vibrator ids: unread unknown") {
        vibratorIdsState(null) ==
            VibratorIdsState.UNKNOWN &&
            vibratorIdsState(null) !=
            VibratorIdsState.NONE
    }
    check("vibrator ids: noted set") {
        VibratorIdsState.entries.filter {
            vibratorIdsIsNoted(it)
        } == emptyList<VibratorIdsState>()
    }
    check("vibrator ids: flat word") {
        vibratorIdsStatusWord(
            VibratorIdsState.UNKNOWN,
        ) == "unknown" &&
            vibratorIdsStatusWord(
                VibratorIdsState.NONE,
            ) == "none" &&
            vibratorIdsStatusWord(
                VibratorIdsState.SINGLE,
            ) == "single" &&
            vibratorIdsStatusWord(
                VibratorIdsState.MULTIPLE,
            ) == "multiple"
    }
    check("vibrator ids: loop line") {
        VibratorIdsState.entries.all {
            vibratorIdsLoopLine(it) == ""
        }
    }
    check("vibrator ids: initial read") {
        activity.contains(
            "VibratorIdsState =\n" +
                "        VibratorIdsState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyVibratorIdRead()\n" +
                    "        // M6 step 1018",
            ).let { tail ->
                tail.indexOf(
                    "applyVibratorIdsRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("vibrator ids: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyVibratorIdsRead()",
        ) &&
            !activity.contains(
                "vibratorIdsListener",
            )
    }
    check("vibrator ids: status lines") {
        activity.contains(
            "\"Vibrator ids: \" +",
        ) &&
            activity.contains(
                "vibratorIdsStatusWord(",
            ) &&
            activity.contains(
                "vibratorIdsLoopLine(",
            )
    }
    check("vibrator ids: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "?.getVibratorIds()",
            ) &&
            activity.contains(
                "SDK_INT >= 31",
            )
    }
    check("vibrator ids: own words") {
        VibratorIdsState.entries
            .map { vibratorIdsStatusWord(it) }
            .distinct().size ==
            VibratorIdsState.entries.size
    }
    defaultVibratorStateChecks(seed)
}
