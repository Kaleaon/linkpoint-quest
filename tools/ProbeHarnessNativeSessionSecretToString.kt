package app.linkpoint.quest.tools

import app.linkpoint.core.model.GroupMember
import app.linkpoint.core.model.InventoryFolder
import app.linkpoint.core.model.InventoryItem
import app.linkpoint.core.tracking.FaceDataSource
import app.linkpoint.quest.session.FolderContents
import app.linkpoint.quest.session.GroupMemberDataResult
import app.linkpoint.quest.session.MediaClickPoint
import app.linkpoint.quest.xr.XrCopyFacts
import app.linkpoint.quest.xr.XrCopyKind
import app.linkpoint.quest.xr.XrFaceCreateFacts
import app.linkpoint.quest.xr.XrFaceKind
import app.linkpoint.quest.xr.XrFaceSampleFacts
import app.linkpoint.quest.xr.XrFilamentEngineCallFacts
import app.linkpoint.quest.xr.XrFilamentEngineFacts
import app.linkpoint.quest.xr.XrFilamentEngineKind
import app.linkpoint.quest.xr.XrFilamentEngineSwapchainFacts
import app.linkpoint.quest.xr.XrFilamentPlatformCallFacts
import app.linkpoint.quest.xr.XrFilamentPlatformFacts
import app.linkpoint.quest.xr.XrFilamentPlatformKind
import app.linkpoint.quest.xr.XrFrameCallFacts
import app.linkpoint.quest.xr.XrFrameEventsFacts
import app.linkpoint.quest.xr.XrFrameKind
import app.linkpoint.quest.xr.XrFrameSessionState
import app.linkpoint.quest.xr.XrFrameWaitFacts
import app.linkpoint.quest.xr.XrLoaderFacts
import app.linkpoint.quest.xr.XrLoaderKind
import app.linkpoint.quest.xr.XrQuadCallFacts
import app.linkpoint.quest.xr.XrQuadFacts
import app.linkpoint.quest.xr.XrQuadKind
import app.linkpoint.quest.xr.XrSampleCreateFacts
import app.linkpoint.quest.xr.XrSampleKind
import app.linkpoint.quest.xr.XrSessionAttachFacts
import app.linkpoint.quest.xr.XrSessionAttachKind
import app.linkpoint.quest.xr.XrSessionCallFacts
import app.linkpoint.quest.xr.XrSwapchainCallFacts
import app.linkpoint.quest.xr.XrSwapchainFacts
import app.linkpoint.quest.xr.XrSwapchainKind
import app.linkpoint.quest.xr.XrSwapchainView
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 573 (M6 step 519)
 * lives in its own file, like sections
 * 332-572. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-518 redacted the login,
 * capture, keyboard, conversation,
 * stored-log, script-dialog, friendship,
 * teleport, offer, group, classified,
 * membership, title, group-search,
 * profile, search, notes, notecard,
 * inventory, landmark, history,
 * saved-account, radar, mute-list,
 * object-inspect, pay, transactions,
 * objects, parcel, estate, media, wear,
 * outfit, animation, gesture, worn-mesh,
 * attachment-texture, render-plan and
 * xr / scene-draw types. The
 * native-bridge facts / session types
 * still exposed their values: every
 * native facts record's free-text reason
 * word, the loader / attach runtime and
 * system names and extension list, the
 * raw Filament engine / swapchain
 * pointers, the create facts' config
 * words, the group members and folder
 * contents whole, and the media click
 * point. All now stand redacted; the
 * fields still carry the real values.
 * No check claims a native call ran on
 * a headset.
 * Docs:
 * docs/M6-NATIVE-SESSION-SECRET-TOSTRING.md.
 */
internal fun nativeSessionSecretToStringChecks(
    seed: File,
) {
    // --- 573. M6, native-bridge facts /
    // session secret toString, step 519
    // (docs/M6-NATIVE-SESSION-SECRET-TOSTRING.md).
    val secret = "secret519 reason word"
    val copy = XrCopyFacts(
        true, XrCopyKind.COPIED, secret, 519,
    )
    val faceSample = XrFaceSampleFacts(
        XrFaceKind.OK, secret, 519, 519L, true,
        FaceDataSource.VISUAL,
        FloatArray(2), FloatArray(2),
    )
    val faceCreate = XrFaceCreateFacts(
        XrFaceKind.OK, secret, 519, true, true,
        "secret519 source",
    )
    check("copy and face words hide reason words") {
        val words = listOf(
            copy, faceSample, faceCreate,
        ).toString()
        !words.contains("secret519") &&
            copy.toString().contains("kind=COPIED") &&
            faceSample.toString()
                .contains("reason=<redacted>") &&
            faceCreate.toString().contains(
                "dataSource=<redacted:true>",
            ) &&
            copy.reason == secret &&
            faceCreate.dataSource == "secret519 source"
    }
    val engine = XrFilamentEngineFacts(
        XrFilamentEngineKind.READY, secret, 519,
        519519519L,
    )
    val engineCall = XrFilamentEngineCallFacts(
        true, secret,
    )
    val engineSwap = XrFilamentEngineSwapchainFacts(
        XrFilamentEngineKind.READY, secret, 519519520L,
    )
    check("engine words hide reason and pointers") {
        val words = listOf(
            engine, engineCall, engineSwap,
        ).toString()
        !words.contains("secret519") &&
            !words.contains("519519519") &&
            !words.contains("519519520") &&
            engine.toString()
                .contains("enginePtr=<redacted>") &&
            engineSwap.toString()
                .contains("swapchainPtr=<redacted>") &&
            engine.enginePtr == 519519519L
    }
    val platform = XrFilamentPlatformFacts(
        XrFilamentPlatformKind.READY, secret, 519,
    )
    val platformCall = XrFilamentPlatformCallFacts(
        true, secret,
    )
    check("platform words hide reason words") {
        val words = listOf(
            platform, platformCall,
        ).toString()
        !words.contains("secret519") &&
            platform.toString().contains("kind=READY") &&
            platformCall.toString().contains("ok=true") &&
            platform.reason == secret
    }
    val frameCall = XrFrameCallFacts(
        true, secret, 519,
    )
    val frameWait = XrFrameWaitFacts(
        XrFrameKind.OK, true, 519L, 520L, secret, 519,
    )
    val frameEvents = XrFrameEventsFacts(
        XrFrameKind.OK, XrFrameSessionState.READY,
        true, secret, 519,
    )
    check("frame words hide reason words") {
        val words = listOf(
            frameCall, frameWait, frameEvents,
        ).toString()
        !words.contains("secret519") &&
            frameWait.toString().contains(
                "predictedDisplayTimeNs=519",
            ) &&
            frameEvents.toString()
                .contains("state=READY") &&
            frameWait.reason == secret
    }
    val loader = XrLoaderFacts(
        XrLoaderKind.PRESENT, "Secret519 Runtime",
        "Secret519 System",
        setOf("secret519_extension"), true, secret,
        519,
    )
    check("loader word hides runtime identity") {
        val word = loader.toString()
        !word.contains("Secret519") &&
            !word.contains("secret519") &&
            word.contains(
                "runtimeName=<redacted:true>",
            ) &&
            word.contains("extensions=<redacted:1>") &&
            word.contains("extensionsKnown=true") &&
            loader.runtimeName == "Secret519 Runtime"
    }
    val quad = XrQuadFacts(
        XrQuadKind.CREATED, 519, 520, 521L, 3,
        secret, 519,
    )
    val quadCall = XrQuadCallFacts(
        true, secret, 2, 519, 520,
    )
    check("quad words hide reason words") {
        val words = listOf(quad, quadCall).toString()
        !words.contains("secret519") &&
            quad.toString().contains("width=519") &&
            quadCall.toString()
                .contains("imageIndex=2") &&
            quad.reason == secret
    }
    val sampleCreate = XrSampleCreateFacts(
        XrSampleKind.OK, secret, 519, true, true,
        true, true, "secret519 joint set",
    )
    check("sample create word hides config words") {
        val word = sampleCreate.toString()
        !word.contains("secret519") &&
            word.contains(
                "bodyJointSet=<redacted:true>",
            ) &&
            word.contains("eyeCreated=true") &&
            sampleCreate.bodyJointSet ==
            "secret519 joint set"
    }
    val attach = XrSessionAttachFacts(
        kind = XrSessionAttachKind.ATTACHED,
        runtimeName = "Secret519 Runtime",
        systemName = "Secret519 System",
        reason = secret,
        xrResult = 519,
        vkResult = 520,
        viewConfig = "secret519 config",
        eyeGazeEnabled = true,
    )
    val sessionCall = XrSessionCallFacts(
        true, secret, 519, 520,
    )
    check("session words hide runtime identity") {
        val words = listOf(
            attach, sessionCall,
        ).toString()
        !words.contains("Secret519") &&
            !words.contains("secret519") &&
            attach.toString().contains(
                "viewConfig=<redacted>",
            ) &&
            attach.toString()
                .contains("eyeGazeEnabled=true") &&
            attach.systemName == "Secret519 System"
    }
    val swapchain = XrSwapchainFacts(
        XrSwapchainKind.CREATED,
        listOf(XrSwapchainView(519, 520, 521L, 3)),
        secret, 519,
    )
    val swapchainCall = XrSwapchainCallFacts(
        true, secret, 2, 519,
    )
    check("swapchain words hide views and reason") {
        val words = listOf(
            swapchain, swapchainCall,
        ).toString()
        !words.contains("secret519") &&
            swapchain.toString()
                .contains("views=<redacted:1>") &&
            swapchainCall.toString()
                .contains("imageIndex=2") &&
            swapchain.views.size == 1
    }
    val members = GroupMemberDataResult(
        groupId = UUID(0L, 519L),
        members = listOf(
            GroupMember(
                UUID(0L, 520L), 519,
                "secret519 last login", 521L,
                "Secret519 Title", true,
            ),
        ),
        memberCount = 300,
    )
    check("member result word hides members whole") {
        val word = members.toString()
        !word.contains("secret519") &&
            !word.contains("Secret519") &&
            word.contains("members=<redacted:1>") &&
            word.contains("memberCount=300") &&
            members.members.single().title ==
            "Secret519 Title"
    }
    val contents = FolderContents(
        folderId = UUID(0L, 519L),
        folders = listOf(
            InventoryFolder(
                UUID(0L, 520L), null,
                "Secret519 Folder", -1, 1,
            ),
        ),
        items = listOf(
            InventoryItem(
                UUID(0L, 521L), UUID(0L, 519L),
                "Secret519 Item", 6, 6,
                "secret519 description",
                UUID(0L, 522L),
            ),
        ),
    )
    check("folder contents word hides entries whole") {
        val word = contents.toString()
        !word.contains("secret519") &&
            !word.contains("Secret519") &&
            word.contains("folders=<redacted:1>") &&
            word.contains("items=<redacted:1>") &&
            contents.items.single().name ==
            "Secret519 Item"
    }
    val point = MediaClickPoint(519.25f, 519.5f)
    check("media click point word hides the point") {
        point.toString() ==
            "MediaClickPoint(xPx=<redacted>, " +
            "yPx=<redacted>)" &&
            point.xPx == 519.25f
    }
    check("a list of the words hides every value") {
        val word = listOf(
            copy, faceSample, faceCreate, engine,
            engineCall, engineSwap, platform,
            platformCall, frameCall, frameWait,
            frameEvents, loader, quad, quadCall,
            sampleCreate, attach, sessionCall,
            swapchain, swapchainCall, members,
            contents, point,
        ).toString()
        !word.contains("secret519") &&
            !word.contains("Secret519") &&
            !word.contains("519519519") &&
            !word.contains("519.25")
    }
    check("all twenty-two words are overridden") {
        val xr = "app/src/main/kotlin/app/linkpoint/" +
            "quest/xr/"
        val session = "app/src/main/kotlin/app/" +
            "linkpoint/quest/session/"
        fun overrides(path: String): Int =
            File(seed, path).readText()
                .split("override fun toString").size - 1
        // NativeXrFrame also carries the step-518
        // view / views overrides; NativeXrSample
        // the step-518 sample overrides;
        // MediaClickDelivery the step-514 delivery
        // override.
        overrides(xr + "NativeXrCopy.kt") == 1 &&
            overrides(xr + "NativeXrFace.kt") == 2 &&
            overrides(
                xr + "NativeXrFilamentEngine.kt",
            ) == 3 &&
            overrides(
                xr + "NativeXrFilamentPlatform.kt",
            ) == 2 &&
            overrides(xr + "NativeXrFrame.kt") == 6 &&
            overrides(xr + "NativeXrProbe.kt") == 1 &&
            overrides(xr + "NativeXrQuad.kt") == 2 &&
            overrides(xr + "NativeXrSample.kt") == 8 &&
            overrides(xr + "NativeXrSession.kt") == 2 &&
            overrides(
                xr + "NativeXrSwapchain.kt",
            ) == 2 &&
            overrides(
                session + "GroupMemberData.kt",
            ) == 1 &&
            overrides(
                session + "InventoryFetch.kt",
            ) == 1 &&
            overrides(
                session + "MediaClickDelivery.kt",
            ) == 2
    }
}
