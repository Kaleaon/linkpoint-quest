package app.linkpoint.quest.tools

import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.render.DrawnAttachment
import app.linkpoint.quest.session.AttachmentFace
import app.linkpoint.quest.session.AttachmentFaceTextureState
import app.linkpoint.quest.session.BakedTextureState
import app.linkpoint.quest.session.WornMeshEntry
import app.linkpoint.quest.session.WornMeshState
import app.linkpoint.quest.session.WornMeshStatus
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 570 (M6 step 516)
 * lives in its own file, like sections
 * 332-569. UNVERIFIED-ON-DEVICE.
 *
 * Steps 490-515 redacted the login,
 * capture, keyboard, conversation,
 * stored-log, script-dialog, friendship,
 * teleport, offer, group, classified,
 * membership, title, group-search,
 * profile, search, notes, notecard,
 * inventory, landmark, history,
 * saved-account, radar, mute-list,
 * object-inspect, pay, transactions,
 * objects, parcel, estate, media, wear,
 * outfit, animation and gesture types.
 * The worn-mesh / attachment-texture
 * session types still exposed their
 * values: the worn mesh asset and error,
 * the entries and ready ids whole, the
 * baked texture ids, each face's
 * appearance and texture id, the
 * resolved faces whole, and the drawn
 * attachment's entry, world pose and
 * face textures. All now stand
 * redacted; the fields still carry the
 * real values. No check claims a worn
 * mesh was read on a headset. Docs:
 * docs/M6-WORN-MESH-ATTACHMENT-TEXTURE-SECRET-TOSTRING.md.
 */
internal fun wornMeshAttachmentTextureSecretToStringChecks(
    seed: File,
) {
    // --- 570. M6, worn-mesh / attachment-
    // texture secret toString, step 516
    // (docs/M6-WORN-MESH-ATTACHMENT-TEXTURE-SECRET-TOSTRING.md).
    val assetId = UUID(0L, 516001L)
    val textureId = UUID(0L, 516002L)
    val entry = WornMeshEntry(
        localId = 42L,
        pointId = 3,
        assetId = assetId,
        status = WornMeshStatus.FAILED,
        decoded = null,
        anchorPosition = Vec3(1f, 2f, 3f),
        anchorRotation = Quat(0f, 0f, 0f, 1f),
        error = RuntimeException("fetch-secret"),
    )
    check("worn entry word hides asset and error") {
        val word = entry.toString()
        !word.contains("secret") &&
            !word.contains(assetId.toString()) &&
            word.contains("assetId=<redacted>") &&
            word.contains("error=<redacted:true>") &&
            word.contains("localId=42") &&
            word.contains("status=FAILED") &&
            entry.assetId == assetId &&
            entry.error?.message == "fetch-secret"
    }
    val state = WornMeshState(
        entries = listOf(entry),
        readyAttachmentIds = setOf(42L, 43L),
        pendingCount = 1,
        failedCount = 1,
        hiddenClassicSlots = setOf(8),
    )
    check("worn state word hides entries and ids") {
        val word = state.toString()
        !word.contains("secret") &&
            !word.contains(assetId.toString()) &&
            word.contains("entries=<redacted:1>") &&
            word.contains(
                "readyAttachmentIds=<redacted:2>",
            ) &&
            word.contains("pendingCount=1") &&
            state.entries.size == 1 &&
            state.readyAttachmentIds.size == 2
    }
    val baked = BakedTextureState(
        faceIds = listOf(textureId, null),
        hiddenFaceIndices = setOf(1),
        pendingCount = 1,
        failedCount = 0,
    )
    check("baked word hides texture ids") {
        val word = baked.toString()
        !word.contains(textureId.toString()) &&
            word.contains("faceIds=<redacted:2>") &&
            word.contains("pendingCount=1") &&
            baked.faceIds[0] == textureId
    }
    val face = AttachmentFace(
        appearance = FaceAppearance(
            textureId, floatArrayOf(1f, 0f, 0f, 1f),
            1f, 1f, 0f,
        ),
        textureId = textureId,
        hidden = true,
    )
    check("attachment face word hides appearance") {
        val word = face.toString()
        !word.contains(textureId.toString()) &&
            word.contains("appearance=<redacted>") &&
            word.contains("textureId=<redacted:true>") &&
            word.contains("hidden=true") &&
            face.textureId == textureId &&
            face.appearance.textureId == textureId
    }
    val faceState = AttachmentFaceTextureState(
        faces = mapOf(42L to mapOf(0 to face)),
        pendingCount = 1,
        failedCount = 0,
    )
    check("face state word hides faces") {
        val word = faceState.toString()
        !word.contains(textureId.toString()) &&
            word.contains("faces=<redacted:1>") &&
            word.contains("pendingCount=1") &&
            faceState.faces[42L]?.get(0) == face
    }
    val drawn = DrawnAttachment(
        entry = entry,
        worldPosition = Vec3(10f, 20f, 30f),
        worldRotation = Quat(0f, 0f, 0f, 1f),
        scale = 1.5f,
        rigged = true,
        boneCount = 12,
        faceTextures = mapOf(0 to face),
    )
    check("drawn word hides entry and pose") {
        val word = drawn.toString()
        !word.contains("secret") &&
            !word.contains(assetId.toString()) &&
            !word.contains(textureId.toString()) &&
            word.contains("entry=<redacted>") &&
            word.contains("worldPosition=<redacted>") &&
            word.contains("faceTextures=<redacted:1>") &&
            word.contains("boneCount=12") &&
            drawn.entry == entry &&
            drawn.worldPosition == Vec3(10f, 20f, 30f)
    }
    check("a list of the states hides every value") {
        val word = listOf(
            entry, state, baked, face, faceState, drawn,
        ).toString()
        !word.contains("secret") &&
            !word.contains(assetId.toString()) &&
            !word.contains(textureId.toString())
    }
    check("all six words are overridden") {
        val base = "app/src/main/kotlin/app/linkpoint/" +
            "quest/"
        fun overrides(path: String): Int =
            File(seed, path).readText()
                .split("override fun toString").size - 1
        overrides(
            base + "session/WornMeshAttachments.kt",
        ) == 2 &&
            overrides(
                base + "session/BakedTextures.kt",
            ) == 1 &&
            overrides(
                base + "session/AttachmentFaceTextures.kt",
            ) == 2 &&
            overrides(
                base + "render/WornMeshDrawPlan.kt",
            ) == 1
    }
}
