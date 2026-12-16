package app.linkpoint.quest.tools

import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.quest.render.PrimTextureAction
import app.linkpoint.quest.render.PrimTextureFeed
import app.linkpoint.quest.render.primTextureAction
import app.linkpoint.quest.render.primTextureFeed
import java.util.UUID

/**
 * ProbeHarness section 444 (M6 step 390) lives in
 * its own file, like sections 332-443:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: steps 388+389 resolved each face whole
 * (override → base → sDefault, media over BASE_COLOR
 * over TextureEntry) but buildDrawn bound every prim
 * face untextured. Now the resolved id feeds the
 * face through TextureFetcher/GpuTextures, with a
 * per-frame rebind pass for arrival/preview/
 * promotion/eviction. The pure decisions — which
 * texture, asset vs viewer-local media, and the
 * identity-based rebind action — are driven here.
 * Docs: docs/M6-PRIM-TEXTURE-FEED.md.
 */
internal fun primTextureFeedChecks() {
    val teTexture = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")
    val baseTexture = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd")
    val mediaId = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc")

    fun app(textureId: UUID) = FaceAppearance(
        textureId, floatArrayOf(1f, 1f, 1f, 1f), 1f, 1f, 0f,
    )

    // --- 444. M6, prim texture feed, step 390
    // (docs/M6-PRIM-TEXTURE-FEED.md).
    check("null appearance feeds nothing") {
        primTextureFeed(null, null) == PrimTextureFeed.None &&
            primTextureFeed(null, mediaId) == PrimTextureFeed.None
    }
    check("TE texture feeds as an asset") {
        primTextureFeed(app(teTexture), null) == PrimTextureFeed.Asset(teTexture)
    }
    check("material BASE_COLOR texture feeds as an asset") {
        primTextureFeed(app(baseTexture), null) == PrimTextureFeed.Asset(baseTexture)
    }
    check("resolved media id feeds as media, never an asset fetch") {
        primTextureFeed(app(mediaId), mediaId) == PrimTextureFeed.Media(mediaId)
    }
    check("media on the face does not claim the raw TE texture") {
        // The raw TextureEntry path never carries the
        // media id: media present, TE texture resolved
        // — the asset feeds, media stays out.
        primTextureFeed(app(teTexture), mediaId) == PrimTextureFeed.Asset(teTexture)
    }
    check("null and blank texture ids feed nothing") {
        primTextureFeed(app(FaceAppearance.NULL_ID), null) == PrimTextureFeed.None &&
            primTextureFeed(app(FaceAppearance.BLANK_ID), null) == PrimTextureFeed.None
    }
    check("a blank media id does not claim a blank face") {
        primTextureFeed(app(FaceAppearance.BLANK_ID), FaceAppearance.BLANK_ID) ==
            PrimTextureFeed.None &&
            primTextureFeed(app(FaceAppearance.NULL_ID), FaceAppearance.NULL_ID) ==
                PrimTextureFeed.None
    }
    check("arrival binds, steady state keeps") {
        val texture = Any()
        primTextureAction(null, texture) == PrimTextureAction.BIND &&
            primTextureAction(texture, texture) == PrimTextureAction.KEEP &&
            primTextureAction<Any>(null, null) == PrimTextureAction.KEEP
    }
    check("promotion to a new texture object rebinds by identity") {
        val preview = Any()
        val full = Any()
        primTextureAction(preview, full) == PrimTextureAction.BIND
    }
    check("eviction unbinds to the white fallback") {
        primTextureAction(Any(), null) == PrimTextureAction.UNBIND
    }
}
