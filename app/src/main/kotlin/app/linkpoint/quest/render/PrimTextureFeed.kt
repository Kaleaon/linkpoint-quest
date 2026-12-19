package app.linkpoint.quest.render

import app.linkpoint.core.scene.FaceAppearance
import java.util.UUID

/**
 * The prim texture feed's pure decisions (M6 step
 * 390, docs/M6-PRIM-TEXTURE-FEED.md).
 *
 * Steps 388+389 resolved each drawn face's
 * appearance whole — override → base material asset
 * → sDefault, media over material BASE_COLOR over
 * TextureEntry — but the resolved texture id only
 * rode the appearance: [SyncedWorldScene.buildDrawn]
 * bound every face untextured (`uUseTexture` 0), so
 * world prims drew flat colour while the wearer's
 * baked and attachment textures already sampled
 * through the trunk's `TextureFetcher` /
 * `GpuTextures`. This feed closes that: the scene
 * asks here which texture a face wants and whether
 * its bound texture must change, and drives the
 * Filament side itself.
 *
 * The one distinction that must not be lost is
 * provenance. A media texture id is viewer-local
 * (`LLMediaEntry::getMediaID`, minted per object
 * face — see `ObjectMedia.mediaTextureIdsFor`), not
 * an asset id: handing it to the fetcher would fire
 * a bogus GetTexture download for an asset that
 * does not exist. So the feed answers three ways —
 * [PrimTextureFeed.None] (nothing to sample),
 * [PrimTextureFeed.Asset] (fetch + upload through
 * `GpuTextures.get`), [PrimTextureFeed.Media]
 * (sample only a resident media texture,
 * `GpuTextures.peekResident`; the media playback
 * chunk registers frames there, and until it does
 * the face stays untextured rather than fetching).
 *
 * Since M6 step 391 this file also carries the
 * texture-alpha blend switch step 390 recorded as a
 * gap: a legacy face whose bound texture carries
 * alpha draws through the blend material, and
 * switches back when that texture evicts or is
 * replaced by an opaque one ([primFaceBlend]).
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Which texture one drawn prim face samples, and how the scene may obtain it. */
sealed interface PrimTextureFeed {
    /** No texture: null appearance, the null id, or the blank white id. */
    data object None : PrimTextureFeed

    /** An asset texture (TextureEntry or material BASE_COLOR): fetch + upload. */
    data class Asset(val textureId: UUID) : PrimTextureFeed {
        // The asset texture id never rides a
        // toString (M6 step 517).
        override fun toString(): String =
            "Asset(textureId=<redacted>)"
    }

    /** A viewer-local media texture: resident-only, never fetched as an asset. */
    data class Media(val textureId: UUID) : PrimTextureFeed {
        // The media texture id never rides a
        // toString (M6 step 517).
        override fun toString(): String =
            "Media(textureId=<redacted>)"
    }
}

/**
 * The feed for one face's resolved [appearance],
 * given the face's [mediaTextureId] (the object's
 * per-face media id, null where the face has no
 * media). The resolved appearance's texture id is
 * the media id exactly when the material path chose
 * media over BASE_COLOR over TextureEntry
 * (`effectiveBaseColorTexture`, step 388); the raw
 * TextureEntry path never carries the media id, so
 * equality is the provenance test. A media id that
 * is the null or blank id is no media at all — it
 * must not claim a blank face. Everything else with
 * a real texture id is an asset; the blank white
 * texture and the null id sample nothing (the
 * shader's white fallback is that texture).
 */
fun primTextureFeed(
    appearance: FaceAppearance?,
    mediaTextureId: UUID?,
): PrimTextureFeed {
    val app = appearance ?: return PrimTextureFeed.None
    if (mediaTextureId != null &&
        mediaTextureId != FaceAppearance.NULL_ID &&
        mediaTextureId != FaceAppearance.BLANK_ID &&
        app.textureId == mediaTextureId
    ) {
        return PrimTextureFeed.Media(mediaTextureId)
    }
    return if (app.hasTexture) {
        PrimTextureFeed.Asset(app.textureId)
    } else {
        PrimTextureFeed.None
    }
}

/** What the scene does with one face's material instance this frame. */
enum class PrimTextureAction {
    /** The bound texture is already the available one (or both absent). */
    KEEP,

    /** Bind the available texture (arrival, preview, or promotion). */
    BIND,

    /** Unbind to the white fallback (evicted, or no longer resident). */
    UNBIND,
}

/**
 * The rebind decision for one face: [bound] is the
 * texture its material instance samples now (null =
 * white fallback), [available] is what the feed can
 * hand it this frame (null = still downloading,
 * failed, deferred by the upload budget, or media
 * not resident). Identity, not equality, decides —
 * a preview mip promoted to full resolution is a
 * different texture object for the same asset id,
 * and the face must follow it the frame it lands,
 * before the old one is destroyed.
 */
fun <T> primTextureAction(bound: T?, available: T?): PrimTextureAction = when {
    available != null && available !== bound -> PrimTextureAction.BIND
    available == null && bound != null -> PrimTextureAction.UNBIND
    else -> PrimTextureAction.KEEP
}

/**
 * Whether one fed prim face draws through the blend
 * material right now (M6 step 391,
 * docs/M6-TEXTURE-ALPHA-BLEND.md).
 *
 * [baseBlend] is the resolved appearance's own
 * choice (face colour alpha, or a material's BLEND
 * alpha mode — [ResolvedFace.blend]); it always
 * stands. On top of it, a bound texture that
 * carries alpha switches the face to blend — the
 * legacy diffuse rule, foliage and window textures
 * being the usual case — but only where
 * [textureAlphaBlends] allows it. That allowance is
 * the resolver's call ([ResolvedFace.textureAlphaBlends]):
 * a face with a GLTF material (override or arrived
 * base) follows its alpha mode, so OPAQUE ignores
 * texture alpha and MASK waits for the cutoff
 * discard rather than blending; only the legacy
 * TextureEntry path lets the texture decide.
 *
 * [boundHasAlpha] is the bound texture's decoded
 * alpha presence (`GpuTexture.hasAlpha`, from
 * `TextureData`'s pixel scan), or null when no
 * texture is bound — the white fallback is opaque,
 * so an evicted or still-downloading face falls
 * back to [baseBlend] alone, and switches back to
 * blend when an alpha texture lands again.
 *
 * A [PrimTextureFeed.Media] face never switches on
 * texture alpha: media textures are registered with
 * a hardcoded `hasAlpha = true`
 * (`GpuTextures.createMediaTexture`), so the flag
 * carries no information there, and media alpha
 * semantics belong to the playback chunk.
 * [PrimTextureFeed.None] faces carry no binding and
 * never reach here; they answer [baseBlend] so the
 * decision is total.
 */
fun primFaceBlend(
    baseBlend: Boolean,
    textureAlphaBlends: Boolean,
    feed: PrimTextureFeed,
    boundHasAlpha: Boolean?,
): Boolean = baseBlend ||
    (textureAlphaBlends && feed is PrimTextureFeed.Asset && boundHasAlpha == true)
