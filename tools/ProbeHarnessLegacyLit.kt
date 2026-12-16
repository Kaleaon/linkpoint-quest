package app.linkpoint.quest.tools

import app.linkpoint.core.scene.AlphaMode
import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.PCode
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.ResolvedPbr
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.TextureEntry
import app.linkpoint.core.scene.TextureTransform
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.render.LEGACY_PRIM_PBR
import app.linkpoint.quest.render.PbrLitVariant
import app.linkpoint.quest.render.PrimTextureFeed
import app.linkpoint.quest.render.forTextureAlphaBlend
import app.linkpoint.quest.render.pbrSlotBindings
import app.linkpoint.quest.render.planPbrLit
import app.linkpoint.quest.render.primFaceBlend
import app.linkpoint.quest.render.resolvedFaceAppearance
import java.io.File
import kotlin.math.abs

/**
 * ProbeHarness section 456 (M6 step 402) lives in
 * its own file, like sections 332-455.
 * UNVERIFIED-ON-DEVICE.
 *
 * The legacy-lit switch: a face with no GLTF
 * material lights through the trunk's
 * LEGACY_PRIM_PBR matte fallback (exact values
 * pinned), the resolver carries the raw colour
 * that distinguishes a real legacy face from the
 * avatar/white fallback, fullbright stays unlit,
 * and step 391's texture-alpha rule moves a
 * legacy plan between the opaque and blend lit
 * variants while a material plan never moves.
 * Docs: docs/M6-LEGACY-LIT.md.
 */
internal fun legacyLitChecks(seed: File) {
    fun app(
        color: FloatArray = floatArrayOf(1f, 0.5f, 0f, 1f),
        fullbright: Boolean = false,
    ) = FaceAppearance(
        FaceAppearance.NULL_ID, color, 1f, 1f, 0f,
        fullbright = fullbright,
    )

    // --- 456. M6, legacy-lit switch, step 402
    // (docs/M6-LEGACY-LIT.md).
    check("LEGACY_PRIM_PBR carries the trunk values whole") {
        LEGACY_PRIM_PBR.baseColor.contentEquals(
            floatArrayOf(1f, 1f, 1f, 1f),
        ) && LEGACY_PRIM_PBR.metallic == 0.0f &&
            LEGACY_PRIM_PBR.roughness == 0.85f &&
            LEGACY_PRIM_PBR.emissive.contentEquals(
                floatArrayOf(0f, 0f, 0f),
            ) && LEGACY_PRIM_PBR.alphaMode == AlphaMode.OPAQUE &&
            LEGACY_PRIM_PBR.alphaCutoff == 0.5f &&
            !LEGACY_PRIM_PBR.doubleSided &&
            LEGACY_PRIM_PBR.textures.isEmpty() &&
            LEGACY_PRIM_PBR.transforms.isEmpty()
    }
    check("legacy face plans lit opaque, colour linearised, no slots") {
        val plan = planPbrLit(
            app(), floatArrayOf(1f, 0.5f, 0f, 1f), null,
            blend = false, baseTextureFromMaterial = false,
        )!!
        plan.legacy &&
            plan.variant == PbrLitVariant.OPAQUE &&
            abs(plan.color[0] - 1f) < 1e-6f &&
            abs(plan.color[1] - 0.21404114f) < 1e-6f &&
            plan.color[2] == 0f && plan.color[3] == 1f &&
            plan.metallic == 0.0f && plan.roughness == 0.85f &&
            plan.emissive.contentEquals(floatArrayOf(0f, 0f, 0f)) &&
            !plan.doubleSided &&
            plan.khr == TextureTransform() &&
            plan.normalTextureId == null &&
            plan.metallicRoughnessTextureId == null &&
            plan.emissiveTextureId == null &&
            pbrSlotBindings(plan).isEmpty() &&
            plan.minimumAlpha == -1.0f
    }
    check("translucent legacy colour takes the blend lit variant") {
        val plan = planPbrLit(
            app(color = floatArrayOf(1f, 1f, 1f, 0.5f)),
            floatArrayOf(1f, 1f, 1f, 0.5f), null,
            blend = true, baseTextureFromMaterial = false,
        )!!
        plan.legacy && plan.variant == PbrLitVariant.BLEND &&
            plan.color[3] == 0.5f
    }
    check("fullbright legacy and no-real-face fallback stay unlit") {
        val raw = floatArrayOf(1f, 1f, 1f, 1f)
        planPbrLit(
            app(fullbright = true), raw, null,
            blend = false, baseTextureFromMaterial = false,
        ) == null &&
            planPbrLit(
                app(), null, null,
                blend = false, baseTextureFromMaterial = false,
            ) == null
    }
    check("resolver marks legacy by null pbr and carries the raw colour") {
        val obj = SimObject(
            localId = 9L,
            position = Vec3(10f, 20f, 30f),
            rotation = Quat.IDENTITY,
            pcode = PCode.PRIM,
            textures = TextureEntry(
                FaceAppearance(
                    FaceAppearance.BLANK_ID,
                    floatArrayOf(0.8f, 0.5f, 0.25f, 1f),
                    1f, 1f, 0f,
                ),
                emptyMap(),
            ),
        )
        val legacy = resolvedFaceAppearance(obj, 0, null)
        val plan = planPbrLit(
            legacy.appearance!!, legacy.rawColor, legacy.pbr,
            legacy.blend, legacy.baseTextureFromMaterial,
        )!!
        legacy.pbr == null && legacy.textureAlphaBlends &&
            legacy.rawColor!!.contentEquals(
                floatArrayOf(0.8f, 0.5f, 0.25f, 1f),
            ) && plan.legacy &&
            plan.variant == PbrLitVariant.OPAQUE
    }
    check("texture alpha moves only the legacy variant, both ways") {
        val legacy = planPbrLit(
            app(), floatArrayOf(1f, 1f, 1f, 1f), null,
            blend = false, baseTextureFromMaterial = false,
        )!!
        val material = planPbrLit(
            app(), floatArrayOf(1f, 1f, 1f, 1f),
            ResolvedPbr(
                baseColor = floatArrayOf(1f, 1f, 1f, 1f),
                metallic = 1f,
                roughness = 1f,
                emissive = floatArrayOf(0f, 0f, 0f),
                alphaMode = AlphaMode.OPAQUE,
                alphaCutoff = 0.5f,
                doubleSided = false,
                textures = emptyMap(),
                transforms = emptyMap(),
            ),
            blend = false, baseTextureFromMaterial = false,
        )!!
        val feed = PrimTextureFeed.Asset(
            java.util.UUID.fromString(
                "11111111-1111-1111-1111-111111111111",
            ),
        )
        val alphaBlend = primFaceBlend(
            baseBlend = false, textureAlphaBlends = true,
            feed, boundHasAlpha = true,
        )
        val evicted = primFaceBlend(
            baseBlend = false, textureAlphaBlends = true,
            feed, boundHasAlpha = null,
        )
        legacy.forTextureAlphaBlend(alphaBlend).variant ==
            PbrLitVariant.BLEND &&
            legacy.forTextureAlphaBlend(alphaBlend)
                .forTextureAlphaBlend(evicted).variant ==
            PbrLitVariant.OPAQUE &&
            material.forTextureAlphaBlend(true) === material &&
            !material.legacy
    }
    check("scene swaps legacy lit instances and counts them") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/render/" +
                "SyncedWorldScene.kt",
        ).readText()
        "lit.forTextureAlphaBlend(blend)" in src &&
            "lit.forTextureAlphaBlend(desired)" in src &&
            "binding.lit = plan" in src &&
            "legacyLitFaces += primFaces.count" in src &&
            "legacyLitFaces -= d.primFaces.count" in src
    }
}
