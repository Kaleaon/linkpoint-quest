package app.linkpoint.quest.tools

import app.linkpoint.core.scene.AlphaMode
import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.GltfMaterial
import app.linkpoint.core.scene.MaterialOverride
import app.linkpoint.core.scene.ObjectMediaPlayback
import app.linkpoint.core.scene.PrimMesh
import app.linkpoint.core.scene.ResolvedPbr
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.TextureSlot
import app.linkpoint.core.scene.TextureTransform
import app.linkpoint.quest.render.MediaFaceKey
import app.linkpoint.quest.render.MediaFrameUpload
import app.linkpoint.quest.render.MediaPlaybackPlan
import app.linkpoint.quest.render.MediaSelfNavigation
import app.linkpoint.quest.render.PbrLitPlan
import app.linkpoint.quest.render.PbrLitVariant
import app.linkpoint.quest.render.PbrSlot
import app.linkpoint.quest.render.PbrSlotBinding
import app.linkpoint.quest.render.PrimTextureFeed
import app.linkpoint.quest.render.ResolvedFace
import app.linkpoint.quest.render.SyncCreate
import app.linkpoint.quest.render.SyncPlan
import app.linkpoint.quest.render.SyncUpdate
import app.linkpoint.quest.render.WorldSnapshot
import app.linkpoint.quest.render.WorldStats
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 571 (M6 step 517)
 * lives in its own file, like sections
 * 332-570. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-516 redacted the login,
 * capture, keyboard, conversation,
 * stored-log, script-dialog, friendship,
 * teleport, offer, group, classified,
 * membership, title, group-search,
 * profile, search, notes, notecard,
 * inventory, landmark, history,
 * saved-account, radar, mute-list,
 * object-inspect, pay, transactions,
 * objects, parcel, estate, media, wear,
 * outfit, animation, gesture, worn-mesh
 * and attachment-texture types. The
 * render-plan types still exposed their
 * values: the media frame upload's
 * texture id and frame, the self
 * navigation's addresses, the playback
 * plan's impls whole (addresses inside),
 * the lit plan's slot texture ids, the
 * slot binding's and texture feed's
 * texture ids, the resolved face's
 * appearance and PBR values, and the
 * world snapshot / sync create / sync
 * plan's objects whole. All now stand
 * redacted; the fields still carry the
 * real values. No check claims a frame
 * was drawn on a headset. Docs:
 * docs/M6-RENDER-PLAN-SECRET-TOSTRING.md.
 */
internal fun renderPlanSecretToStringChecks(
    seed: File,
) {
    // --- 571. M6, render-plan secret
    // toString, step 517
    // (docs/M6-RENDER-PLAN-SECRET-TOSTRING.md).
    val textureId = UUID(0L, 517001L)
    val objectId = UUID(0L, 517002L)
    val upload = MediaFrameUpload(
        mediaTextureId = textureId,
        frame = ObjectMediaPlayback.MediaFrame(
            textureWidth = 64,
            textureHeight = 64,
            dirtyX = 0,
            dirtyY = 0,
            dirtyWidth = 1,
            dirtyHeight = 1,
            rgba = byteArrayOf(1, 2, 3, 4),
        ),
        backgroundColorArgb = -16777216,
        clearFirst = true,
    )
    check("frame upload word hides id and frame") {
        val word = upload.toString()
        !word.contains(textureId.toString()) &&
            word.contains("mediaTextureId=<redacted>") &&
            word.contains("frame=<redacted>") &&
            word.contains("clearFirst=true") &&
            upload.mediaTextureId == textureId &&
            upload.frame.rgba.size == 4
    }
    val selfNav = MediaSelfNavigation(
        url = "https://secret.example/page",
        entryUrl = "https://entry.example/home",
    )
    check("self navigation word hides addresses") {
        val word = selfNav.toString()
        !word.contains("secret") &&
            !word.contains("entry.example") &&
            word.contains("url=<redacted>") &&
            word.contains("entryUrl=<redacted>") &&
            selfNav.url == "https://secret.example/page"
    }
    val impl = ObjectMediaPlayback.MediaImplState(
        objectId = objectId,
        faceIndex = 2,
        mediaTextureId = textureId,
        homeUrl = "https://secret.example/home",
        currentUrl = "https://secret.example/page",
        state = ObjectMediaPlayback
            .MediaPlaybackState.PLAYING,
        autoLoop = true,
        widthPx = 512,
        heightPx = 512,
        textureWidth = 512,
        textureHeight = 512,
    )
    val playback = MediaPlaybackPlan(
        impls = mapOf(
            MediaFaceKey(objectId, 2) to impl,
        ),
        playingFaces = setOf(42L to 2),
        refusedEntries = 1,
    )
    check("playback plan word hides impls") {
        val word = playback.toString()
        !word.contains("secret") &&
            !word.contains(textureId.toString()) &&
            word.contains("impls=<redacted:1>") &&
            word.contains("playingFaces=<redacted:1>") &&
            word.contains("refusedEntries=1") &&
            playback.impls.values.single() == impl &&
            playback.playingCount == 1
    }
    val lit = PbrLitPlan(
        variant = PbrLitVariant.MASKED,
        color = floatArrayOf(1f, 0f, 0f, 1f),
        roughness = 0.5f,
        metallic = 0.25f,
        emissive = floatArrayOf(0f, 1f, 0f),
        alphaCutoff = 0.5f,
        doubleSided = true,
        khr = TextureTransform(),
        normalTextureId = textureId,
        metallicRoughnessTextureId = null,
        emissiveTextureId = textureId,
    )
    check("lit plan word hides slot texture ids") {
        val word = lit.toString()
        !word.contains(textureId.toString()) &&
            word.contains("variant=MASKED") &&
            word.contains(
                "normalTextureId=<redacted:true>",
            ) &&
            word.contains(
                "metallicRoughnessTextureId=" +
                    "<redacted:false>",
            ) &&
            word.contains("color=<redacted:4>") &&
            lit.normalTextureId == textureId
    }
    val binding = PbrSlotBinding(
        slot = PbrSlot.NORMAL,
        textureId = textureId,
        khr = TextureTransform(),
    )
    check("slot binding word hides texture id") {
        val word = binding.toString()
        !word.contains(textureId.toString()) &&
            word.contains("slot=NORMAL") &&
            word.contains("textureId=<redacted>") &&
            binding.textureId == textureId
    }
    check("texture feed words hide texture ids") {
        val asset = PrimTextureFeed.Asset(textureId)
        val media = PrimTextureFeed.Media(textureId)
        !asset.toString().contains(textureId.toString()) &&
            asset.toString() ==
            "Asset(textureId=<redacted>)" &&
            media.toString() ==
            "Media(textureId=<redacted>)" &&
            asset.textureId == textureId &&
            media.textureId == textureId
    }
    val resolved = ResolvedFace(
        appearance = FaceAppearance(
            textureId, floatArrayOf(1f, 0f, 0f, 1f),
            1f, 1f, 0f,
        ),
        blend = true,
        pbr = ResolvedPbr(
            baseColor = floatArrayOf(1f, 1f, 1f, 1f),
            metallic = 0f,
            roughness = 0.85f,
            emissive = floatArrayOf(0f, 0f, 0f),
            alphaMode = AlphaMode.OPAQUE,
            alphaCutoff = 0.5f,
            doubleSided = false,
            textures = mapOf(
                TextureSlot.NORMAL to textureId,
            ),
            transforms = emptyMap(),
        ),
        rawColor = floatArrayOf(1f, 0f, 0f, 1f),
    )
    check("resolved face word hides appearance") {
        val word = resolved.toString()
        !word.contains(textureId.toString()) &&
            word.contains("appearance=<redacted:true>") &&
            word.contains("pbr=<redacted:true>") &&
            word.contains("blend=true") &&
            resolved.appearance?.textureId == textureId
    }
    val obj = SimObject(
        localId = 42L,
        fullId = objectId,
    )
    val snapshot = WorldSnapshot(
        objects = listOf(obj),
        environment = null,
        version = 7L,
        overrides = mapOf(
            42L to mapOf(0 to MaterialOverride()),
        ),
        baseMaterials = mapOf(
            textureId to GltfMaterial(),
        ),
        mediaPlayingFaces = setOf(42L to 2),
        mediaFrames = listOf(upload),
        parcelMediaTextureId = textureId,
    )
    check("snapshot word hides objects whole") {
        val word = snapshot.toString()
        !word.contains(textureId.toString()) &&
            !word.contains(objectId.toString()) &&
            word.contains("objects=<redacted:1>") &&
            word.contains("version=7") &&
            word.contains("mediaFrames=<redacted:1>") &&
            snapshot.objects.single() == obj &&
            snapshot.parcelMediaTextureId == textureId
    }
    val create = SyncCreate(
        obj = obj,
        faces = PrimMesh(emptyList()),
        transform = FloatArray(16),
        signature = 99,
        overrides = mapOf(0 to MaterialOverride()),
        baseMaterials = mapOf(
            textureId to GltfMaterial(),
        ),
        mediaPlayingFaceIndices = setOf(2),
        parcelMediaTextureId = textureId,
    )
    check("sync create word hides object whole") {
        val word = create.toString()
        !word.contains(textureId.toString()) &&
            !word.contains(objectId.toString()) &&
            word.contains("obj=<redacted>") &&
            word.contains("signature=99") &&
            word.contains("transform=<redacted:16>") &&
            create.obj == obj
    }
    val plan = SyncPlan(
        creates = listOf(create),
        updates = listOf(
            SyncUpdate(42L, FloatArray(16)),
        ),
        destroys = listOf(43L),
        stats = WorldStats(objectsInRegion = 3),
        environment = null,
        environmentChanged = true,
        synced = true,
    )
    check("sync plan word hides creates whole") {
        val word = plan.toString()
        !word.contains(textureId.toString()) &&
            !word.contains(objectId.toString()) &&
            word.contains("creates=<redacted:1>") &&
            word.contains("updates=<redacted:1>") &&
            word.contains("destroys=<redacted:1>") &&
            word.contains("synced=true") &&
            plan.creates.single() == create
    }
    check("a list of the plans hides every value") {
        val word = listOf(
            upload, selfNav, playback, lit, binding,
            resolved, snapshot, create, plan,
        ).toString()
        !word.contains("secret") &&
            !word.contains(textureId.toString()) &&
            !word.contains(objectId.toString())
    }
    check("all eleven words are overridden") {
        val base = "app/src/main/kotlin/app/linkpoint/" +
            "quest/render/"
        fun overrides(path: String): Int =
            File(seed, path).readText()
                .split("override fun toString").size - 1
        overrides(base + "MediaPlaybackPlan.kt") == 3 &&
            overrides(base + "PbrLitPlan.kt") == 1 &&
            overrides(base + "PbrSlotFeed.kt") == 1 &&
            overrides(base + "PrimTextureFeed.kt") == 2 &&
            overrides(
                base + "MaterialOverrideRender.kt",
            ) == 1 &&
            overrides(base + "WorldSync.kt") == 3
    }
}
