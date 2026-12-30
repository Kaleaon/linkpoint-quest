package app.linkpoint.quest.tools

import app.linkpoint.quest.uimode.UiModeNightState
import app.linkpoint.quest.uimode.uiModeNightIsNoted
import app.linkpoint.quest.uimode.uiModeNightLoopLine
import app.linkpoint.quest.uimode.uiModeNightState
import app.linkpoint.quest.uimode.uiModeNightStatusWord
import java.io.File

/**
 * ProbeHarness section 1064 (M6 step 1010)
 * lives in its own file, like sections
 * 332-1063. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1009 named
 * UiModeManager getNightMode
 * next; it (since API 8, the
 * CUSTOM code since API 30,
 * read needs no guard below
 * minSdk 29) was still unread;
 * an unrecognised code, a
 * refused read or a missing
 * service is unknown, never
 * auto; no state speaks
 * in-world; night mode is
 * never set, custom times
 * never read. Fix: read at
 * create, re-read on resume
 * (no listener), flat status
 * always names it, nothing
 * gated, no permission needed.
 * Shell-owned, no SEAM, no
 * wire. Docs:
 * docs/M6-UI-MODE-NIGHT-STATE.md.
 */
internal fun uiModeNightStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/uimode/UiModeNightState.kt",
    )

    // --- 1064. M6, UI mode night
    // state, step 1010
    // (docs/M6-UI-MODE-NIGHT-STATE.md).
    check("ui mode night: doc exists") {
        File(
            seed,
            "docs/M6-UI-MODE-NIGHT-STATE.md",
        ).exists()
    }
    check("ui mode night: auto") {
        uiModeNightState(0) ==
            UiModeNightState.AUTO
    }
    check("ui mode night: named modes") {
        uiModeNightState(1) ==
            UiModeNightState.NO &&
            uiModeNightState(2) ==
            UiModeNightState.YES &&
            uiModeNightState(3) ==
            UiModeNightState.CUSTOM
    }
    check("ui mode night: unread unknown") {
        uiModeNightState(null) ==
            UiModeNightState.UNKNOWN &&
            uiModeNightState(99) ==
            UiModeNightState.UNKNOWN &&
            uiModeNightState(-1) ==
            UiModeNightState.UNKNOWN &&
            uiModeNightState(null) !=
            UiModeNightState.AUTO
    }
    check("ui mode night: noted set") {
        UiModeNightState.entries.filter {
            uiModeNightIsNoted(it)
        } == emptyList<UiModeNightState>()
    }
    check("ui mode night: flat word") {
        uiModeNightStatusWord(
            UiModeNightState.UNKNOWN,
        ) == "unknown" &&
            uiModeNightStatusWord(
                UiModeNightState.AUTO,
            ) == "auto" &&
            uiModeNightStatusWord(
                UiModeNightState.CUSTOM,
            ) == "custom"
    }
    check("ui mode night: loop line") {
        UiModeNightState.entries.all {
            uiModeNightLoopLine(it) == ""
        }
    }
    check("ui mode night: initial read") {
        activity.contains(
            "UiModeNightState =\n" +
                "        UiModeNightState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyUiModeTypeRead()\n" +
                    "        // M6 step 1010",
            ).let { tail ->
                tail.indexOf(
                    "applyUiModeNightRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("ui mode night: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyUiModeNightRead()",
        ) &&
            !activity.contains(
                "uiModeNightListener",
            )
    }
    check("ui mode night: status lines") {
        activity.contains(
            "\"Night mode: \" +",
        ) &&
            activity.contains(
                "uiModeNightStatusWord(",
            ) &&
            activity.contains(
                "uiModeNightLoopLine(",
            )
    }
    check("ui mode night: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "nightMode",
            ) &&
            activity.contains(
                "UiModeManager::class.java",
            )
    }
    check("ui mode night: own words") {
        UiModeNightState.entries
            .map { uiModeNightStatusWord(it) }
            .distinct().size ==
            UiModeNightState.entries.size
    }
    uiModeContrastStateChecks(seed)
}
