package app.linkpoint.quest.tools

import app.linkpoint.quest.xr.ChatPanelState
import app.linkpoint.quest.xr.renderChatPanelPixels
import java.io.File

/**
 * ProbeHarness section 964 (M6 step 910)
 * lives in its own file, like sections
 * 332-963. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 909's candidate — version
 * was login-form-only. Step 909 put build
 * identity on the flat form and the VR
 * login panel, but once logged in the
 * wearer could not read it anywhere
 * in-world; the chat hub (Y) is the
 * post-login panel. Fix: ChatPanelState
 * gains version (blank default), the
 * shared chat renderer draws
 * "VERSION <version>" centred in the free
 * band between the bottom button row
 * (ends 0.8516 of height) and the status
 * line (0.935), and only the chat hub
 * passes packageVersion — the IM thread
 * and group session views sharing the
 * renderer leave it blank and render as
 * before. No rect, no click —
 * onPanelClick untouched. Shell-owned,
 * no SEAM, no wire.
 * Docs: docs/M6-IN-WORLD-ABOUT.md.
 */
internal fun inWorldAboutChecks(seed: File) {
    fun read(path: String): String =
        File(seed, path).readText()
    val activity = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/QuestVrActivity.kt",
    )
    val panel = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/xr/VrChatPanel.kt",
    )
    val imPanel = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/xr/VrImPanel.kt",
    )
    val groupPanel = read(
        "app/src/main/kotlin/app/linkpoint/" +
            "quest/xr/VrGroupPanel.kt",
    )
    fun countIn(text: String, needle: String): Int =
        text.split(needle).size - 1

    // --- 964. M6, in-world about, step 910
    // (docs/M6-IN-WORLD-ABOUT.md).
    check("in-world about: doc referenced") {
        countIn(
            panel, "docs/M6-IN-WORLD-ABOUT.md",
        ) >= 1 &&
            countIn(
                activity,
                "docs/M6-IN-WORLD-ABOUT.md",
            ) >= 1 &&
            File(
                seed, "docs/M6-IN-WORLD-ABOUT.md",
            ).exists()
    }
    check("in-world about: state default blank") {
        ChatPanelState().version == "" &&
            ChatPanelState(version = "0.1.0-M6")
                .toString()
                .contains("version=0.1.0-M6")
    }
    check("in-world about: hub passes it") {
        countIn(
            activity, "version = packageVersion,",
        ) == 2 &&
            countIn(
                activity,
                "questPackageVersionName(this)",
            ) == 1 &&
            !activity.contains("0.1.0-M6")
    }
    check("in-world about: blank draws nothing") {
        val blank = renderChatPanelPixels(
            ChatPanelState(), 1024, 512,
        )
        val blankAgain = renderChatPanelPixels(
            ChatPanelState(version = "  "),
            1024, 512,
        )
        blank.contentEquals(blankAgain)
    }
    check("in-world about: pixels show it") {
        val blank = renderChatPanelPixels(
            ChatPanelState(), 1024, 512,
        )
        val shown = renderChatPanelPixels(
            ChatPanelState(version = "0.1.0-M6"),
            1024, 512,
        )
        !blank.contentEquals(shown)
    }
    check("in-world about: pixels track value") {
        val m6 = renderChatPanelPixels(
            ChatPanelState(version = "0.1.0-M6"),
            1024, 512,
        )
        val m7 = renderChatPanelPixels(
            ChatPanelState(version = "0.2.0-M7"),
            1024, 512,
        )
        !m6.contentEquals(m7) &&
            countIn(
                panel, "state.version.isNotBlank()",
            ) == 1 &&
            countIn(
                panel, "\"VERSION \" + state.version",
            ) == 1
    }
    check("in-world about: free band only") {
        countIn(panel, "0.875f * height") == 1 &&
            !panel.contains("ChatPanelItem.VERSION")
    }
    check("in-world about: status coexists") {
        val versionOnly = renderChatPanelPixels(
            ChatPanelState(version = "0.1.0-M6"),
            1024, 512,
        )
        val both = renderChatPanelPixels(
            ChatPanelState(
                version = "0.1.0-M6",
                status = "SENT",
            ),
            1024, 512,
        )
        !versionOnly.contentEquals(both)
    }
    check("in-world about: thread views blank") {
        !imPanel.contains("version =") &&
            !groupPanel.contains("version =")
    }
    check("in-world about: no new identity") {
        countIn(
            panel, "val version: String = \"\"",
        ) == 1 &&
            !panel.contains("0.1.0-M6")
    }
    capturePermissionRequestChecks(seed)
}
