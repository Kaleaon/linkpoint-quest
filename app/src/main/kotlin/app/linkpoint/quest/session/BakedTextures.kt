package app.linkpoint.quest.session

import app.linkpoint.core.image.TextureFetcher
import app.linkpoint.core.scene.AvatarAppearanceResolver
import app.linkpoint.core.scene.AvatarBodyMesh
import app.linkpoint.core.scene.AvatarTextureSlots
import app.linkpoint.core.scene.FaceAppearance
import java.util.UUID

/** The baked-texture state after one [BakedTextures.update]. */
data class BakedTextureState(
    /**
     * Resolved baked texture UUID per system-body face index
     * ([AvatarBodyMesh.FACES] order, via
     * [AvatarBodyMesh.FACE_TO_BAKED_SLOT]), null when the slot
     * has no usable texture (not arrived, blank, or invisible
     * — see [hiddenFaceIndices]).
     */
    val faceIds: List<UUID?>,
    /**
     * Face indices whose baked slot resolved to
     * `IMG_INVISIBLE` — the body face hides instead of
     * texturing (a real avatar state: that body part is
     * invisible). The scene merges this into the BoM
     * auto-hide set it passes to the skinned body.
     */
    val hiddenFaceIndices: Set<Int>,
    /** Faces with a resolved id whose full-resolution decode has not landed yet. */
    val pendingCount: Int,
    /** Faces whose fetch or decode failed (the error is kept on the fetcher). */
    val failedCount: Int,
) {
    // The baked texture ids never ride a
    // toString (M6 step 516).
    override fun toString(): String =
        "BakedTextureState(" +
            "faceIds=<redacted:${faceIds.size}>, " +
            "hiddenFaceIndices=" +
            "<redacted:${hiddenFaceIndices.size}>, " +
            "pendingCount=$pendingCount, " +
            "failedCount=$failedCount)"

    companion object {
        val EMPTY = BakedTextureState(
            List(AvatarBodyMesh.FACES.size) { null },
            emptySet(),
            0,
            0,
        )
    }
}

/**
 * The wearer's baked appearance textures (M3 chunk,
 * docs/M3-BAKED-TEXTURES.md): the four server-side baked
 * textures (head / upper / lower / eyes) resolved from the
 * session store and fetched through the trunk's
 * [TextureFetcher] over the region's GetTexture capability.
 *
 * Resolution is the trunk's official rule
 * ([AvatarAppearanceResolver.bakedTextureFor]): the baked
 * slot from the `AvatarAppearance` state first, then the
 * avatar object's TextureEntry, then the classic layer
 * fallback (bodypaint / shirt / pants / iris) for legacy
 * simulators that send unbaked wearables. A slot that
 * resolves to `IMG_INVISIBLE` hides the face; a slot that
 * resolves to the blank white texture (`BLANK_ID`) keeps the
 * placeholder — neither is a fetch. A re-bake changes the
 * UUID, which the scene sees as a new id and rebuilds the
 * body for.
 *
 * [update] is called once per frame from the scene's avatar
 * update: it rebuilds the id list from the store (so a
 * re-bake or a changed appearance is picked up), requests
 * each texture through the fetcher (cheap once started —
 * the fetcher remembers results including failures, one
 * request per asset), and counts pending / failed. A null
 * fetcher (no caps yet — the region has not handed out
 * GetTexture) leaves every resolved face PENDING; the fetch
 * starts on the first update after the caps land. Only
 * full-resolution decodes count as ready here — a
 * predictive preview mip still counts as pending (the
 * Filament upload, `GpuTextures.get`, shows the preview
 * while the full decode runs).
 *
 * The fetch never draws: the scene consumes
 * [BakedTextureState.faceIds] through the trunk's
 * `GpuTextures` (upload + mip chain + per-frame budget)
 * and hands the Filament textures to [SkinnedAvatarMesh].
 * Nothing here has seen a live signal — the harness drives
 * it with a canned J2K fixture. Until a real Quest runs
 * it, everything is UNVERIFIED-ON-DEVICE.
 */
class BakedTextures(
    private val session: ViewerSession,
    private val fetcher: () -> TextureFetcher?,
) {
    /**
     * Resolve + request this frame's baked textures. Pure
     * except for the fetcher's (deduped) network requests;
     * safe to call every frame — a second call for the same
     * asset is a map lookup, never a second download.
     */
    fun update(): BakedTextureState {
        val me = session.ownAvatar() ?: return BakedTextureState.EMPTY
        val state = session.store.avatarAppearance(session.agentUuid)
        val f = fetcher()
        val ids = ArrayList<UUID?>(AvatarBodyMesh.FACES.size)
        val hidden = HashSet<Int>()
        var pending = 0
        var failed = 0
        AvatarBodyMesh.FACE_TO_BAKED_SLOT.forEachIndexed { faceIndex, slot ->
            val id = AvatarAppearanceResolver.bakedTextureFor(slot, state, me.textures)
            when {
                id == null -> ids += null
                id == AvatarTextureSlots.IMG_INVISIBLE -> {
                    ids += null
                    hidden += faceIndex
                }
                id == FaceAppearance.BLANK_ID -> ids += null
                else -> {
                    ids += id
                    f?.request(id)
                    when {
                        f == null -> pending++
                        f.peek(id) != null -> Unit
                        f.failure(id) != null -> failed++
                        else -> pending++
                    }
                }
            }
        }
        return BakedTextureState(ids, hidden, pending, failed)
    }
}
