package app.linkpoint.quest.tools

import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.xr.AudioSettingsPanelState
import app.linkpoint.quest.xr.LoginFieldWindow
import app.linkpoint.quest.xr.LoginFormHover
import app.linkpoint.quest.xr.ScriptPanelState
import app.linkpoint.quest.xr.ScriptQuestionEntry
import app.linkpoint.quest.xr.ScriptQuestionPanelState
import app.linkpoint.quest.xr.SitCamera
import app.linkpoint.quest.xr.SitPanelState
import app.linkpoint.quest.xr.TexturePreviewPanelState
import app.linkpoint.quest.xr.VrAudioSettings
import app.linkpoint.quest.xr.VrPanelLayer
import app.linkpoint.quest.xr.VrPanelPose
import app.linkpoint.quest.xr.VrScriptQuestions
import app.linkpoint.quest.xr.WalkToSitState
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 577 (M6 step 523)
 * lives in its own file, like sections
 * 332-576. UNVERIFIED-ON-DEVICE.
 *
 * The settings / capture panel survey
 * named next found that area mostly
 * settled (capture state, indicator and
 * gaze redacted at steps 495 / 518;
 * capture permissions and audio settings
 * are flags / volumes), with the audio
 * settings panel state still printing
 * its status lines whole and the panel
 * pose / layer the head-locked pose.
 * With that area otherwise clean, the
 * next remaining shell area in the same
 * spirit — the remaining panel states —
 * carried the rest: the script-question
 * entry / queue / panel, the sit panel
 * with its camera offsets and
 * walk-to-sit seat position, the texture
 * preview and script reader panels, and
 * the login field window whose shown
 * slice can be the password's. All now
 * stand redacted; the fields still carry
 * the real values. No check claims a
 * settings or panel action ran on a
 * headset. Docs:
 * docs/M6-SETTINGS-CAPTURE-PANEL-SECRET-TOSTRING.md.
 */
internal fun settingsCapturePanelSecretToStringChecks(
    seed: File,
) {
    // --- 577. M6, settings / capture panel
    // secret toString, step 523 (docs/
    // M6-SETTINGS-CAPTURE-PANEL-SECRET-TOSTRING.md).
    val secret = "Secret523"
    val pid = UUID(0L, 523L)
    val audio = AudioSettingsPanelState(
        settings = VrAudioSettings(),
        hover = LoginFormHover(0.5f, 0.5f),
        status = "$secret status",
        musicStatus = "$secret stream",
        mediaStatus = "$secret media",
        mediaAction = "$secret action",
    )
    check("audio settings panel hides its status lines") {
        val word = audio.toString()
        !word.contains(secret) &&
            word.contains("status=<redacted>") &&
            word.contains("musicStatus=<redacted>") &&
            word.contains("mediaStatus=<redacted>") &&
            word.contains("mediaAction=<redacted>") &&
            word.contains("hover=<redacted:true>") &&
            word.contains("soundOn=true") &&
            audio.status == "$secret status" &&
            audio.musicStatus == "$secret stream"
    }
    val pose = VrPanelPose(
        doubleArrayOf(523.25, 523.5, 523.75),
        doubleArrayOf(0.0, 0.0, 0.0, 1.0),
    )
    val layer = VrPanelLayer(pose, 0.9, 0.45, 2)
    check("panel pose and layer hide the head pose") {
        val words = listOf(pose, layer).toString()
        !words.contains("523.25") &&
            pose.toString()
                .contains("position=<redacted>") &&
            pose.toString()
                .contains("orientation=<redacted>") &&
            layer.toString().contains("pose=<redacted>") &&
            layer.toString().contains("imageIndex=2") &&
            pose.position[0] == 523.25 &&
            layer.pose === pose
    }
    val entry = ScriptQuestionEntry(
        pid, pid, "$secret Object", "$secret Owner",
        0x0002, 523L,
    )
    val queue = VrScriptQuestions(listOf(entry))
    val questionPanel = ScriptQuestionPanelState(
        entry = entry,
        hover = LoginFormHover(0.5f, 0.5f),
        status = "$secret status",
        pickLineCount = 1,
        requestedCount = 1,
    )
    check("script question words hide object and owner") {
        val words = listOf(entry, queue, questionPanel)
            .toString()
        !words.contains(secret) &&
            entry.toString()
                .contains("objectName=<redacted>") &&
            entry.toString()
                .contains("objectOwner=<redacted>") &&
            entry.toString().contains("seq=523") &&
            queue.toString()
                .contains("entries=<redacted:1>") &&
            questionPanel.toString()
                .contains("entry=<redacted:true>") &&
            questionPanel.toString()
                .contains("status=<redacted>") &&
            questionPanel.toString()
                .contains("pickLines=<redacted:0>") &&
            entry.objectName == "$secret Object" &&
            queue.entries.size == 1 &&
            questionPanel.status == "$secret status"
    }
    val camera = SitCamera(
        Vec3(523.25f, 523.5f, 523.75f),
        Vec3(523.25f, 0f, 0f),
        true,
    )
    val walk = WalkToSitState(
        pid, 523L, Vec3(523.25f, 523.5f, 0f), 523L,
    )
    val sitPanel = SitPanelState(
        walkToSit = walk,
        hover = LoginFormHover(0.5f, 0.5f),
        status = "$secret status",
    )
    check("sit words hide offsets seat and status") {
        val words = listOf(camera, walk, sitPanel)
            .toString()
        !words.contains(secret) &&
            !words.contains("523.25") &&
            camera.toString()
                .contains("eyeOffset=<redacted>") &&
            camera.toString()
                .contains("forceMouselook=true") &&
            walk.toString()
                .contains("position=<redacted>") &&
            sitPanel.toString()
                .contains("status=<redacted>") &&
            sitPanel.toString()
                .contains("hover=<redacted:true>") &&
            camera.eyeOffset.x == 523.25f &&
            walk.position.x == 523.25f &&
            sitPanel.status == "$secret status"
    }
    val texturePanel = TexturePreviewPanelState(
        title = "$secret Texture",
        hover = LoginFormHover(0.5f, 0.5f),
        status = "$secret status",
    )
    val scriptPanel = ScriptPanelState(
        title = "$secret Script",
        text = "$secret source",
        hover = LoginFormHover(0.5f, 0.5f),
        status = "$secret status",
        filterQuery = "$secret query",
    )
    check("preview and script panels hide title and text") {
        val words = listOf(texturePanel, scriptPanel)
            .toString()
        !words.contains(secret) &&
            texturePanel.toString()
                .contains("title=<redacted>") &&
            texturePanel.toString()
                .contains("texture=<redacted:false>") &&
            texturePanel.toString()
                .contains("status=<redacted>") &&
            scriptPanel.toString()
                .contains("title=<redacted>") &&
            scriptPanel.toString()
                .contains("text=<redacted:true>") &&
            scriptPanel.toString()
                .contains("filterQuery=<redacted>") &&
            texturePanel.title == "$secret Texture" &&
            scriptPanel.text == "$secret source" &&
            scriptPanel.filterQuery == "$secret query"
    }
    val window = LoginFieldWindow("$secret slice", 3, 5)
    check("login field window hides its shown slice") {
        val word = window.toString()
        !word.contains(secret) &&
            word.contains("shown=<redacted>") &&
            word.contains("start=3") &&
            word.contains("caretSlot=5") &&
            window.shown == "$secret slice"
    }
    check("a list of the words hides every value") {
        val word = listOf(
            audio, pose, layer, entry, queue,
            questionPanel, camera, walk, sitPanel,
            texturePanel, scriptPanel, window,
        ).toString()
        !word.contains(secret) &&
            !word.contains("523.25")
    }
    check("all twelve words are overridden") {
        val xr = "app/src/main/kotlin/app/linkpoint/quest/xr/"
        fun overrides(path: String): Int =
            File(seed, path).readText()
                .split("override fun toString").size - 1
        // Twelve new overrides this step
        // (audio settings panel, panel pose /
        // layer, script-question entry /
        // queue / panel, sit camera / panel,
        // walk-to-sit, texture preview and
        // script panels, login field window
        // beside the step-494 login form).
        overrides(xr + "VrAudioSettingsPanel.kt") == 1 &&
            overrides(xr + "VrPanel.kt") == 2 &&
            overrides(xr + "VrScriptQuestion.kt") == 2 &&
            overrides(
                xr + "VrScriptQuestionPanel.kt",
            ) == 1 &&
            // Step 534 added the sit-state word
            // beside step 523's sit camera.
            overrides(xr + "VrSit.kt") == 2 &&
            overrides(xr + "VrSitPanel.kt") == 1 &&
            overrides(xr + "VrWalkToSit.kt") == 1 &&
            overrides(
                xr + "VrTexturePreviewPanel.kt",
            ) == 1 &&
            overrides(xr + "VrScriptPanel.kt") == 1 &&
            overrides(xr + "LoginFormPixels.kt") == 2
    }
}
