package app.linkpoint.quest.tools

import app.linkpoint.quest.accessibility.AccessibilityAudioDescriptionRequestedState
import app.linkpoint.quest.accessibility.accessibilityAudioDescriptionRequestedIsNoted
import app.linkpoint.quest.accessibility.accessibilityAudioDescriptionRequestedLoopLine
import app.linkpoint.quest.accessibility.accessibilityAudioDescriptionRequestedState
import app.linkpoint.quest.accessibility.accessibilityAudioDescriptionRequestedStatusWord
import java.io.File

/**
 * ProbeHarness section 1050 (M6 step 996)
 * lives in its own file, like sections
 * 332-1049. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 992 opened the
 * AccessibilityManager surface;
 * whether audio description is
 * requested was still unread.
 * Honest shape: whether the
 * user has requested audio
 * description
 * (isAudioDescriptionRequested
 * since API 33, above minSdk
 * 29, so the read is guarded);
 * a refused read or a platform
 * below API 33 is unknown,
 * never not requested; no state
 * speaks in-world.
 * Fix: read at create, re-read
 * on resume (no listener), flat
 * status always names it,
 * nothing gated, no permission
 * needed. Shell-owned, no SEAM,
 * no wire.
 * Docs: docs/M6-ACCESSIBILITY-AUDIO-DESCRIPTION-REQUESTED-STATE.md.
 */
internal fun accessibilityAudioDescriptionRequestedStateChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val model = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/accessibility/AccessibilityAudioDescriptionRequestedState.kt",
    )

    // --- 1050. M6, accessibility
    // audio description requested state, step 996
    // (docs/M6-ACCESSIBILITY-AUDIO-DESCRIPTION-REQUESTED-STATE.md).
    check("audio description: doc exists") {
        File(
            seed,
            "docs/M6-ACCESSIBILITY-AUDIO-DESCRIPTION-REQUESTED-STATE.md",
        ).exists()
    }
    check("audio description: requested") {
        accessibilityAudioDescriptionRequestedState(true) ==
            AccessibilityAudioDescriptionRequestedState.REQUESTED
    }
    check("audio description: not requested") {
        accessibilityAudioDescriptionRequestedState(false) ==
            AccessibilityAudioDescriptionRequestedState.NOT_REQUESTED
    }
    check("audio description: unread unknown") {
        accessibilityAudioDescriptionRequestedState(null) ==
            AccessibilityAudioDescriptionRequestedState.UNKNOWN &&
            accessibilityAudioDescriptionRequestedState(null) !=
            AccessibilityAudioDescriptionRequestedState.NOT_REQUESTED
    }
    check("audio description: noted set") {
        AccessibilityAudioDescriptionRequestedState.entries.filter {
            accessibilityAudioDescriptionRequestedIsNoted(it)
        } == emptyList<AccessibilityAudioDescriptionRequestedState>()
    }
    check("audio description: flat word") {
        accessibilityAudioDescriptionRequestedStatusWord(
            AccessibilityAudioDescriptionRequestedState.UNKNOWN,
        ) == "unknown" &&
            accessibilityAudioDescriptionRequestedStatusWord(
                AccessibilityAudioDescriptionRequestedState.NOT_REQUESTED,
            ) == "not requested" &&
            accessibilityAudioDescriptionRequestedStatusWord(
                AccessibilityAudioDescriptionRequestedState.REQUESTED,
            ) == "requested"
    }
    check("audio description: loop line") {
        AccessibilityAudioDescriptionRequestedState.entries.all {
            accessibilityAudioDescriptionRequestedLoopLine(it) == ""
        }
    }
    check("audio description: initial read") {
        activity.contains(
            "AccessibilityAudioDescriptionRequestedState =\n" +
                "        AccessibilityAudioDescriptionRequestedState.UNKNOWN",
        ) &&
            activity.substringAfter(
                "applyAccessibilityRecommendedTimeoutRead()\n" +
                    "        // M6 step 996",
            ).let { tail ->
                tail.indexOf(
                    "applyAccessibilityAudioDescriptionRequestedRead()",
                ) in 0 until
                    tail.indexOf("renderStatus()")
            }
    }
    check("audio description: resume") {
        activity.substringAfter(
            "override fun onResume()",
        ).contains(
            "applyAccessibilityAudioDescriptionRequestedRead()",
        ) &&
            !activity.contains(
                "accessibilityAudioDescriptionRequestedListener",
            )
    }
    check("audio description: status lines") {
        activity.contains(
            "\"Audio description: \" +",
        ) &&
            activity.contains(
                "accessibilityAudioDescriptionRequestedStatusWord(",
            ) &&
            activity.contains(
                "accessibilityAudioDescriptionRequestedLoopLine(",
            )
    }
    check("audio description: pure, platform") {
        !model.contains("import android") &&
            activity.contains(
                "isAudioDescriptionRequested()",
            ) &&
            activity.contains(
                "Build.VERSION.SDK_INT >= 33",
            )
    }
    check("audio description: own words") {
        AccessibilityAudioDescriptionRequestedState.entries
            .map { accessibilityAudioDescriptionRequestedStatusWord(it) }
            .distinct().size ==
            AccessibilityAudioDescriptionRequestedState.entries.size
    }
    accessibilityFocusStrokeWidthStateChecks(seed)
}
