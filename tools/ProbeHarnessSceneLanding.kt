package app.linkpoint.quest.tools

import java.io.File

/**
 * ProbeHarness section 919 (M6 step 865)
 * lives in its own file, like sections
 * 332-918. UNVERIFIED-ON-DEVICE.
 *
 * Survey: step 864's candidate — the
 * remaining non-launch async landings
 * (presence listener / scene snapshot
 * provider across re-login, media-decoder
 * and sound-backend callbacks). The
 * callbacks mostly stand: media callbacks
 * read the standing session with the URL
 * check behind them, the frame loop's
 * snapshot provider re-reads viewerSession,
 * a fresh login already stops world sounds
 * + parcel music. The unjudged family was
 * the scene's construction: SyncedWorldScene
 * took the snapshot provider + the three
 * resolvers BY VALUE while every other
 * input is a per-frame provider lambda.
 * Enter VR before login (the panel's whole
 * point) built it null and the world never
 * arrived; a re-login in VR kept drawing
 * the old session's region, ticking its
 * resolvers, feeding presence its old
 * residents. Beside it ViewerSession
 * .disconnect() had no production caller,
 * so the old login's media decoders never
 * stopped, and presence + a playing sound
 * preview survived the fresh login.
 * Fix: four provider lambdas read per
 * frame, worn state cleared with no
 * resolver, old session disconnected
 * before replacement, presence dropped,
 * preview stopped. Shell-owned, no SEAM.
 * Docs: docs/M6-SCENE-LANDING.md.
 */
internal fun sceneLandingChecks(seed: File) {
    val activity = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "QuestVrActivity.kt",
    ).readText()
    val scene = File(
        seed,
        "app/src/main/kotlin/app/linkpoint/quest/" +
            "render/SyncedWorldScene.kt",
    ).readText()

    // --- 919. M6, scene landing, step 865
    // (docs/M6-SCENE-LANDING.md).
    check("scene landing: doc referenced") {
        activity.contains("M6-SCENE-LANDING") &&
            scene.contains("M6-SCENE-LANDING")
    }
    check("scene landing: snapshot is a provider") {
        scene.contains(
            "private val snapshotProvider: " +
                "(() -> WorldSnapshotProvider?)? = null,",
        ) && !scene.contains(
            "private val provider: WorldSnapshotProvider?",
        )
    }
    check("scene landing: factory reads standing session") {
        activity.contains(
            "snapshotProvider = " +
                "{ viewerSession?.snapshotProvider }",
        )
    }
    check("scene landing: resolvers are providers") {
        scene.contains(
            "private val wornMeshProvider: " +
                "(() -> WornMeshAttachments?)? = null,",
        ) && scene.contains(
            "private val bakedTexturesProvider: " +
                "(() -> BakedTextures?)? = null,",
        ) && scene.contains(
            "private val attachmentFaceTexturesProvider: " +
                "(() -> AttachmentFaceTextures?)? = null,",
        )
    }
    check("scene landing: factory reads standing resolvers") {
        activity.contains(
            "wornMeshProvider = { wornMeshAttachments }",
        ) && activity.contains(
            "bakedTexturesProvider = { bakedTextures }",
        ) && activity.contains(
            "attachmentFaceTexturesProvider = " +
                "{ attachmentFaceTextures }",
        )
    }
    check("scene landing: no captured value left") {
        !activity.contains("wornMesh = wornMeshAttachments") &&
            !activity.contains(
                "SyncedWorldScene(engine, applicationContext, " +
                    "viewerSession?.snapshotProvider,",
            )
    }
    check("scene landing: snapshot read per frame") {
        scene.contains(
            "val provider = snapshotProvider?.invoke()",
        ) && scene.contains(
            "val snapshot = provider?.snapshot()",
        ) && scene.contains(
            "bakedTexturesProvider?.invoke()?.update()",
        ) && scene.contains(
            "attachmentFaceTexturesProvider?.invoke()" +
                "?.update(wornMeshState)",
        )
    }
    check("scene landing: worn state clears") {
        scene.contains(
            "wornMeshState = wornMesh?.update(bridged?.pose)",
        ) && scene.contains("?: WornMeshState.EMPTY")
    }
    check("scene landing: disconnect before replace") {
        val disconnect = activity.indexOf(
            "viewerSession?.disconnect()",
        )
        val replace = activity.indexOf(
            "viewerSession = ViewerSession(",
        )
        disconnect >= 0 && replace > disconnect &&
            activity.split("viewerSession?.disconnect()")
                .size - 1 == 1
    }
    check("scene landing: presence + preview drop") {
        activity.contains("lastPresence = null") &&
            activity.contains(
                "soundBackend?.stop(SOUND_PREVIEW_CHANNEL)\n" +
                    "                        soundPreview = " +
                    "SoundPreviewState.IDLE",
            )
    }
}
