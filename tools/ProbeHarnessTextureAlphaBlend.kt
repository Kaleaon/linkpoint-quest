package app.linkpoint.quest.tools

import app.linkpoint.core.scene.AlphaMode
import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.GltfMaterial
import app.linkpoint.core.scene.MaterialOverride
import app.linkpoint.core.scene.PCode
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.TextureEntry
import app.linkpoint.core.scene.TextureSlot
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.render.PrimTextureFeed
import app.linkpoint.quest.render.primFaceBlend
import app.linkpoint.quest.render.resolvedFaceAppearance
import java.util.UUID

/**
 * ProbeHarness section 445 (M6 step 391) lives in
 * its own file, like sections 332-444:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: step 390 fed each prim face its resolved
 * texture, but a texture with alpha did not switch
 * its face to the blend material — foliage/window
 * faces drew opaque. Now primFaceBlend decides the
 * switch (legacy path only; a GLTF material's alpha
 * mode governs its own face; media never switches,
 * its hasAlpha is hardcoded), the resolver carries
 * the allowance, and the scene swaps the caller-owned
 * instance on the primitive when the decision moves.
 * Docs: docs/M6-TEXTURE-ALPHA-BLEND.md.
 */
internal fun textureAlphaBlendChecks() {
    val teTexture = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")
    val mediaId = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc")
    val materialId = UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee")
    val asset = PrimTextureFeed.Asset(teTexture)
    val media = PrimTextureFeed.Media(mediaId)

    fun prim(
        color: FloatArray = floatArrayOf(1f, 1f, 1f, 1f),
        materialIds: List<UUID> = emptyList(),
    ) = SimObject(
        localId = 7L,
        position = Vec3(10f, 20f, 30f),
        rotation = Quat.IDENTITY,
        pcode = PCode.PRIM,
        textures = TextureEntry(
            FaceAppearance(teTexture, color, 1f, 1f, 0f),
            emptyMap(),
        ),
        materialIds = materialIds,
    )

    // --- 445. M6, texture-alpha blend switch, step
    // 391 (docs/M6-TEXTURE-ALPHA-BLEND.md).
    check("legacy face blends when its bound texture carries alpha") {
        primFaceBlend(
            baseBlend = false, textureAlphaBlends = true,
            feed = asset, boundHasAlpha = true,
        )
    }
    check("legacy face stays opaque on an opaque texture") {
        !primFaceBlend(
            baseBlend = false, textureAlphaBlends = true,
            feed = asset, boundHasAlpha = false,
        )
    }
    check("unbound legacy face falls back to the appearance alone") {
        // Still downloading, or evicted to the white
        // fallback: no texture alpha to switch on.
        !primFaceBlend(
            baseBlend = false, textureAlphaBlends = true,
            feed = asset, boundHasAlpha = null,
        ) && primFaceBlend(
            baseBlend = true, textureAlphaBlends = true,
            feed = asset, boundHasAlpha = null,
        )
    }
    check("appearance blend stands whatever the texture does") {
        primFaceBlend(
            baseBlend = true, textureAlphaBlends = true,
            feed = asset, boundHasAlpha = false,
        ) && primFaceBlend(
            baseBlend = true, textureAlphaBlends = false,
            feed = asset, boundHasAlpha = false,
        )
    }
    check("material face ignores texture alpha: alpha mode governs") {
        // OPAQUE/MASK resolve textureAlphaBlends=false;
        // the texture's alpha must not blend them.
        !primFaceBlend(
            baseBlend = false, textureAlphaBlends = false,
            feed = asset, boundHasAlpha = true,
        )
    }
    check("media face never switches on texture alpha") {
        // Media textures register hasAlpha=true
        // unconditionally, so the flag means nothing.
        !primFaceBlend(
            baseBlend = false, textureAlphaBlends = true,
            feed = media, boundHasAlpha = true,
        ) && primFaceBlend(
            baseBlend = true, textureAlphaBlends = true,
            feed = media, boundHasAlpha = true,
        )
    }
    check("no-feed face answers the appearance choice") {
        !primFaceBlend(
            baseBlend = false, textureAlphaBlends = true,
            feed = PrimTextureFeed.None, boundHasAlpha = true,
        ) && primFaceBlend(
            baseBlend = true, textureAlphaBlends = true,
            feed = PrimTextureFeed.None, boundHasAlpha = null,
        )
    }
    check("resolver allows texture alpha only on the legacy path") {
        val legacy = resolvedFaceAppearance(prim(), 0, null)
        val override = resolvedFaceAppearance(
            prim(), 0,
            mapOf(0 to MaterialOverride(alphaMode = AlphaMode.OPAQUE)),
        )
        legacy.textureAlphaBlends && !legacy.blend &&
            !override.textureAlphaBlends && !override.blend
    }
    check("MASK and BLEND material faces carry no texture allowance") {
        val mask = resolvedFaceAppearance(
            prim(), 0,
            mapOf(
                0 to MaterialOverride(
                    alphaMode = AlphaMode.MASK, alphaCutoff = 0.5f,
                ),
            ),
        )
        val blend = resolvedFaceAppearance(
            prim(), 0,
            mapOf(0 to MaterialOverride(alphaMode = AlphaMode.BLEND)),
        )
        !mask.textureAlphaBlends && !mask.blend &&
            !blend.textureAlphaBlends && blend.blend
    }
    check("arrived base material closes the legacy allowance") {
        val base = GltfMaterial(
            textures = mapOf(TextureSlot.BASE_COLOR to teTexture),
        )
        val resolved = resolvedFaceAppearance(
            prim(materialIds = listOf(materialId)), 0, null,
        ) { id -> if (id == materialId) base else null }
        !resolved.textureAlphaBlends && !resolved.blend
    }
    check("pending base material keeps the legacy allowance until it lands") {
        // No override, base asset not arrived: the face
        // still resolves legacy, so its TE texture
        // alpha blends; arrival rebuilds it material-
        // governed (step 389 signature fold).
        val resolved = resolvedFaceAppearance(
            prim(materialIds = listOf(materialId)), 0, null,
        ) { null }
        resolved.textureAlphaBlends && !resolved.blend
    }
    check("legacy colour alpha still blends without texture alpha") {
        val resolved = resolvedFaceAppearance(
            prim(color = floatArrayOf(1f, 1f, 1f, 0.5f)), 0, null,
        )
        resolved.blend && resolved.textureAlphaBlends &&
            primFaceBlend(
                resolved.blend, resolved.textureAlphaBlends,
                asset, boundHasAlpha = false,
            )
    }
}
