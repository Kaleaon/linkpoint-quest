package app.linkpoint.quest.session

import app.linkpoint.core.image.TextureFetcher
import app.linkpoint.core.scene.AvatarAppearanceResolver
import app.linkpoint.core.scene.FaceAppearance
import java.util.UUID

/**
 * One resolved worn-mesh attachment face: the trunk's face
 * appearance from the attachment object's TextureEntry, plus
 * the concrete texture UUID to fetch for it (or null when
 * the face has no texture to fetch — blank, unset, or a BoM
 * sentinel whose baked slot has not landed — and [hidden]
 * when the face resolved to `IMG_INVISIBLE` and must not
 * draw at all).
 */
data class AttachmentFace(
    val appearance: FaceAppearance,
    val textureId: UUID?,
    val hidden: Boolean,
) {
    // The face appearance and texture id
    // never ride a toString (M6 step 516).
    override fun toString(): String =
        "AttachmentFace(appearance=<redacted>, " +
            "textureId=<redacted:${textureId != null}>, " +
            "hidden=$hidden)"
}

/** The attachment-face texture state after one [AttachmentFaceTextures.update]. */
data class AttachmentFaceTextureState(
    /**
     * Resolved faces per attachment local id, per decoded
     * face index — only for READY entries whose object is
     * still in the store and carries a TextureEntry. An
     * entry missing from this map draws with the avatar
     * placeholder appearance and no texture (the mesh-draw
     * chunk's behaviour), never a failure.
     */
    val faces: Map<Long, Map<Int, AttachmentFace>>,
    /** Faces with a resolved id whose full-resolution decode has not landed yet. */
    val pendingCount: Int,
    /** Faces whose fetch or decode failed (the error is kept on the fetcher). */
    val failedCount: Int,
) {
    // The resolved faces never ride a
    // toString (M6 step 516).
    override fun toString(): String =
        "AttachmentFaceTextureState(" +
            "faces=<redacted:${faces.size}>, " +
            "pendingCount=$pendingCount, " +
            "failedCount=$failedCount)"

    companion object {
        val EMPTY = AttachmentFaceTextureState(emptyMap(), 0, 0)
    }
}

/**
 * The wearer's worn-mesh attachment face textures (M3
 * chunk, docs/M3-ATTACHMENT-TEXTURES.md): each ready worn
 * mesh attachment's faces resolved from the attachment
 * object's TextureEntry — the face's appearance from
 * `TextureEntry.face(faceIndex)` (the trunk's `faceApp`
 * rule: the explicit face, else the entry default) and the
 * texture id through the trunk's official rule
 * ([AvatarAppearanceResolver.resolveTexture]: a plain UUID
 * passes through, a Bakes on Mesh sentinel
 * (`IMG_USE_BAKED_*`) becomes the owning avatar's real
 * baked texture UUID from the `AvatarAppearance` state,
 * `IMG_INVISIBLE` hides the face) — then fetched through
 * the trunk's [TextureFetcher] over the region's
 * GetTexture capability. A BoM face and a baked body face
 * resolve to the same UUID, and the fetcher dedupes by
 * UUID, so the texture downloads once for both.
 *
 * [update] is called once per frame from the scene's avatar
 * update with the worn-mesh state: it rebuilds the map from
 * the store (so a re-texture or a changed appearance is
 * picked up), requests each texture through the fetcher
 * (cheap once started — the fetcher remembers results
 * including failures, one request per asset), and counts
 * pending / failed. A null fetcher (no caps yet — the
 * region has not handed out GetTexture) leaves every
 * resolved face PENDING; the fetch starts on the first
 * update after the caps land. Only full-resolution decodes
 * count as ready here — a predictive preview mip still
 * counts as pending (the Filament upload, `GpuTextures.get`,
 * shows the preview while the full decode runs).
 *
 * The fetch never draws: the scene consumes
 * [AttachmentFaceTextureState.faces] through the trunk's
 * `GpuTextures` (upload + mip chain + per-frame budget)
 * and hands the Filament textures to [WornMeshDraw]
 * alongside the plan. A face whose texture has not landed
 * yet wears the placeholder skin tone through its own
 * appearance's colour; a hidden face is skipped by the
 * draw, never uploaded. Nothing here has seen a live
 * signal — the harness drives it with a canned J2K
 * fixture. Until a real Quest runs it, everything is
 * UNVERIFIED-ON-DEVICE.
 */
class AttachmentFaceTextures(
    private val session: ViewerSession,
    private val fetcher: () -> TextureFetcher?,
) {
    /**
     * Resolve + request this frame's attachment face
     * textures. Pure except for the fetcher's (deduped)
     * network requests; safe to call every frame — a second
     * call for the same asset is a map lookup, never a
     * second download.
     */
    fun update(state: WornMeshState): AttachmentFaceTextureState {
        val me = session.ownAvatar() ?: return AttachmentFaceTextureState.EMPTY
        val appearance = session.store.avatarAppearance(session.agentUuid)
        val f = fetcher()
        val byId = session.store.snapshot().associateBy { it.localId }
        val faces = HashMap<Long, Map<Int, AttachmentFace>>()
        var pending = 0
        var failed = 0
        for (e in state.entries) {
            if (e.status != WornMeshStatus.READY) continue
            val decoded = e.decoded ?: continue
            val obj = byId[e.localId] ?: continue
            val te = obj.textures ?: continue
            val perFace = HashMap<Int, AttachmentFace>()
            for (face in decoded.faces) {
                val app = te.face(face.faceIndex)
                val resolved = AvatarAppearanceResolver.resolveTexture(app.textureId, appearance, me.textures)
                when {
                    resolved.isInvisible -> perFace[face.faceIndex] = AttachmentFace(app, null, hidden = true)
                    resolved.textureId == null -> perFace[face.faceIndex] = AttachmentFace(app, null, hidden = false)
                    else -> {
                        f?.request(resolved.textureId)
                        when {
                            f == null -> pending++
                            f.peek(resolved.textureId) != null -> Unit
                            f.failure(resolved.textureId) != null -> failed++
                            else -> pending++
                        }
                        perFace[face.faceIndex] = AttachmentFace(app, resolved.textureId, hidden = false)
                    }
                }
            }
            faces[e.localId] = perFace
        }
        return AttachmentFaceTextureState(faces, pending, failed)
    }
}
