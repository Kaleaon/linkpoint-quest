package app.linkpoint.quest.xr

import app.linkpoint.core.model.InventoryItem

/**
 * M6 parity, step 180 — preview a texture from the inventory
 * view (docs/M6-TEXTURE-PREVIEW.md).
 *
 * Pure Kotlin, no Android imports: the model behind the
 * texture preview. A tap on a texture row in the inventory
 * view opens the texture itself on the same quad panel
 * instead of answering "NOT WEARABLE" — the one inventory
 * kind the wear branches never claimed after the calling
 * card (step 179). The picture arrives over the region's
 * `GetTexture` capability through the trunk's
 * [TextureFetcher] — the baked-texture path (M3,
 * docs/M3-BAKED-TEXTURES.md) and the profile picture's
 * path (M6 step 96, docs/M6-PROFILE-PICTURE.md) — and
 * blits into the panel's RGBA8 buffer ([blitTextureData]),
 * the profile picture's own blit, scaled to fit the
 * list area without ever stretching it: a texture is a
 * picture, and a stretched picture is a wrong picture.
 * The fetch is the profile picture's tick — request once
 * (the fetcher dedups), peek each frame, so the picture
 * lands on the panel the frame it decodes — and a failed
 * fetch retries on reopen, the profile's retry-on-reopen
 * rule, so no RETRY button rides this view.
 *
 * Everything here is UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Whether [item] is a texture — the tap that opens the preview instead of the wear dispatch. */
fun isTextureItem(item: InventoryItem): Boolean =
    item.assetType == TEXTURE_ASSET_TYPE

/**
 * One fitted box inside the preview area, in panel
 * pixels — the texture scaled to fit the area, never
 * stretched, centred in it.
 */
data class TexturePreviewFit(
    val x: Int,
    val y: Int,
    val w: Int,
    val h: Int,
)

/**
 * The texture ([texW] × [texH]) fitted into the preview
 * area ([areaX], [areaY], [areaW] × [areaH]) — the
 * largest scale that fits both ways, so the wider side
 * binds when the texture is wider than the area and the
 * taller side when it is taller, and a texture exactly
 * the area's size fills it exactly. A non-positive area
 * or texture dimension is a programming error and
 * throws, the blit's own rule.
 */
fun texturePreviewFit(
    areaX: Int,
    areaY: Int,
    areaW: Int,
    areaH: Int,
    texW: Int,
    texH: Int,
): TexturePreviewFit {
    require(areaW > 0) { "preview area width must be positive, was $areaW" }
    require(areaH > 0) { "preview area height must be positive, was $areaH" }
    require(texW > 0) { "texture width must be positive, was $texW" }
    require(texH > 0) { "texture height must be positive, was $texH" }
    val scale = minOf(areaW.toDouble() / texW, areaH.toDouble() / texH)
    val w = maxOf(1, (texW * scale).toInt())
    val h = maxOf(1, (texH * scale).toInt())
    return TexturePreviewFit(
        x = areaX + (areaW - w) / 2,
        y = areaY + (areaH - h) / 2,
        w = w,
        h = h,
    )
}
