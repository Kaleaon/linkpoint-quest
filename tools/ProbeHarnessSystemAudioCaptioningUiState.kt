package app.linkpoint.quest.tools

import app.linkpoint.quest.accessibility.SystemAudioCaptioningUiState
import app.linkpoint.quest.accessibility.systemAudioCaptioningUiIsNoted
import app.linkpoint.quest.accessibility.systemAudioCaptioningUiLoopLine
import app.linkpoint.quest.accessibility.systemAudioCaptioningUiState
import app.linkpoint.quest.accessibility.systemAudioCaptioningUiStatusWord
import java.io.File

/**
 * ProbeHarness section 1056 (M6 step 1002)
 * lives in its own file, like sections
 * 332-1055. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 1001 read system
 * audio captioning and named the
 * remaining CaptioningManager
 * getters next;
 * isSystemAudioCaptioningUiEnabled
 * (since API 33, above minSdk 29,
 * so guarded) was still unread; a
 * refused read, a missing service
 * or below API 33 is unknown,
 * never disabled; no state speaks
 * in-world.
 * Fix: read at create, re-read
 * on resume (no listener), flat
 * status always names it,
 * nothing gated, no permission
 * needed. Shell-owned, no SEAM,
 * no wire.
 * Docs: docs/M6-SYSTEM-AUDIO-CAPTIONING-UI-STATE.md.
 */
internal fun systemAudioCaptioningUiStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/accessibility/SystemAudioCaptioningUiState.kt",
    )

    // --- 1056. M6, system audio
    // captioning UI state, step 1002
    // (docs/M6-SYSTEM-AUDIO-CAPTIONING-UI-STATE.md).
    check("system audio captioning UI: doc exists") {
        File(
            seed,
            "docs/M6-SYSTEM-AUDIO-CAPTIONING-UI-STATE.md",
        ).exists()
    }
    check("system audio captioning UI: enabled") {
        systemAudioCaptioningUiState(true) ==
            SystemAudioCaptioningUiState.ENABLED
    }
    check("system audio captioning UI: disabled") {
        systemAudioCaptioningUiState(false) ==
            SystemAudioCaptioningUiState.DISABLED
    }
    check("system audio captioning UI: unread unknown") {
        systemAudioCaptioningUiState(null) ==
            SystemAudioCaptioningUiState.UNKNOWN &&
            systemAudioCaptioningUiState(null) !=
            SystemAudioCaptioningUiState.DISABLED
    }
    check("system audio captioning UI: noted set") {
        SystemAudioCaptioningUiState.entries.filter {
            systemAudioCaptioningUiIsNoted(it)
        } == emptyList<SystemAudioCaptioningUiState>()
    }
    check("system audio captioning UI: flat word") {
        systemAudioCaptioningUiStatusWord(
            SystemAudioCaptioningUiState.UNKNOWN,
        ) == "unknown" &&
            systemAudioCaptioningUiStatusWord(
                SystemAudioCaptioningUiState.ENABLED,
            ) == "enabled" &&
            systemAudioCaptioningUiStatusWord(
                SystemAudioCaptioningUiState.DISABLED,
            ) == "disabled"
    }
    check("system audio captioning UI: loop line") {
        SystemAudioCaptioningUiState.entries.all {
            systemAudioCaptioningUiLoopLine(it) == ""
        }
    }
    check("system audio captioning UI: initial read") {
        activity.contains(
            "SystemAudioCaptioningUiState =\n" +
                "        SystemAudioCaptioningUiState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applySystemAudioCaptioningRead()\n" +
                    "        // M6 step 1002",
            ).let { tail ->
                tail.indexOf(
                    "applySystemAudioCaptioningUiRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("system audio captioning UI: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applySystemAudioCaptioningUiRead()",
        ) &&
            !activity.contains(
                "systemAudioCaptioningUiListener",
            )
    }
    check("system audio captioning UI: status lines") {
        activity.contains(
            "\"System audio captioning UI: \" +",
        ) &&
            activity.contains(
                "systemAudioCaptioningUiStatusWord(",
            ) &&
            activity.contains(
                "systemAudioCaptioningUiLoopLine(",
            )
    }
    check("system audio captioning UI: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "isSystemAudioCaptioningUiEnabled",
            ) &&
            activity.contains(
                "Build.VERSION.SDK_INT >= 33",
            )
    }
    check("system audio captioning UI: own words") {
        SystemAudioCaptioningUiState.entries
            .map { systemAudioCaptioningUiStatusWord(it) }
            .distinct().size ==
            SystemAudioCaptioningUiState.entries.size
    }
    callCaptioningStateChecks(seed)
}
