package app.linkpoint.quest.tools

import app.linkpoint.quest.uimode.UiModeTypeState
import app.linkpoint.quest.uimode.uiModeTypeIsNoted
import app.linkpoint.quest.uimode.uiModeTypeLoopLine
import app.linkpoint.quest.uimode.uiModeTypeState
import app.linkpoint.quest.uimode.uiModeTypeStatusWord
import java.io.File

/**
 * ProbeHarness section 1063 (M6 step 1009)
 * lives in its own file, like sections
 * 332-1062. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1008 named
 * UiModeManager getters next;
 * getCurrentModeType (since
 * API 8, VR_HEADSET code since
 * API 26, both below minSdk
 * 29, so no guard) was still
 * unread; undefined, an
 * unrecognised code, a refused
 * read or a missing service is
 * unknown, never normal; no
 * state speaks in-world; the
 * mode is never changed.
 * Fix: read at create, re-read
 * on resume (no listener), flat
 * status always names it,
 * nothing gated, no permission
 * needed. Shell-owned, no SEAM,
 * no wire.
 * Docs: docs/M6-UI-MODE-TYPE-STATE.md.
 */
internal fun uiModeTypeStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/uimode/UiModeTypeState.kt",
    )

    // --- 1063. M6, UI mode type
    // state, step 1009
    // (docs/M6-UI-MODE-TYPE-STATE.md).
    check("ui mode type: doc exists") {
        File(
            seed,
            "docs/M6-UI-MODE-TYPE-STATE.md",
        ).exists()
    }
    check("ui mode type: vr headset") {
        uiModeTypeState(7) ==
            UiModeTypeState.VR_HEADSET
    }
    check("ui mode type: named modes") {
        uiModeTypeState(1) ==
            UiModeTypeState.NORMAL &&
            uiModeTypeState(2) ==
            UiModeTypeState.DESK &&
            uiModeTypeState(3) ==
            UiModeTypeState.CAR &&
            uiModeTypeState(4) ==
            UiModeTypeState.TELEVISION &&
            uiModeTypeState(5) ==
            UiModeTypeState.APPLIANCE &&
            uiModeTypeState(6) ==
            UiModeTypeState.WATCH
    }
    check("ui mode type: unread unknown") {
        uiModeTypeState(null) ==
            UiModeTypeState.UNKNOWN &&
            uiModeTypeState(0) ==
            UiModeTypeState.UNKNOWN &&
            uiModeTypeState(99) ==
            UiModeTypeState.UNKNOWN &&
            uiModeTypeState(null) !=
            UiModeTypeState.NORMAL
    }
    check("ui mode type: noted set") {
        UiModeTypeState.entries.filter {
            uiModeTypeIsNoted(it)
        } == emptyList<UiModeTypeState>()
    }
    check("ui mode type: flat word") {
        uiModeTypeStatusWord(
            UiModeTypeState.UNKNOWN,
        ) == "unknown" &&
            uiModeTypeStatusWord(
                UiModeTypeState.NORMAL,
            ) == "normal" &&
            uiModeTypeStatusWord(
                UiModeTypeState.VR_HEADSET,
            ) == "vr-headset"
    }
    check("ui mode type: loop line") {
        UiModeTypeState.entries.all {
            uiModeTypeLoopLine(it) == ""
        }
    }
    check("ui mode type: initial read") {
        activity.contains(
            "UiModeTypeState =\n" +
                "        UiModeTypeState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyVibratorPrimitiveSupportRead()\n" +
                    "        // M6 step 1009",
            ).let { tail ->
                tail.indexOf(
                    "applyUiModeTypeRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("ui mode type: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyUiModeTypeRead()",
        ) &&
            !activity.contains(
                "uiModeTypeListener",
            )
    }
    check("ui mode type: status lines") {
        activity.contains(
            "\"UI mode: \" +",
        ) &&
            activity.contains(
                "uiModeTypeStatusWord(",
            ) &&
            activity.contains(
                "uiModeTypeLoopLine(",
            )
    }
    check("ui mode type: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "currentModeType",
            ) &&
            activity.contains(
                "UiModeManager::class.java",
            )
    }
    check("ui mode type: own words") {
        UiModeTypeState.entries
            .map { uiModeTypeStatusWord(it) }
            .distinct().size ==
            UiModeTypeState.entries.size
    }
    uiModeNightStateChecks(seed)
}
