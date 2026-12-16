package app.linkpoint.quest.render

import android.content.Context
import app.linkpoint.core.scene.FaceAppearance
import com.google.android.filament.Engine
import com.google.android.filament.Material
import com.google.android.filament.MaterialInstance
import com.google.android.filament.Texture
import com.google.android.filament.TextureSampler
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * How the world is lit — the trunk `Lighting` defaults
 * (`Materials.kt`, trunk head e5839404). The environment sync
 * replaces these values when a region is known.
 */
class Lighting(
    /** Direction towards the light, world space (Z up). */
    var lightDir: FloatArray = floatArrayOf(0.4f, 0.3f, 0.85f),
    var lightColor: FloatArray = floatArrayOf(0.8f, 0.78f, 0.72f),
    var ambient: FloatArray = floatArrayOf(0.35f, 0.38f, 0.45f),
    var sky: FloatArray = floatArrayOf(0.36f, 0.56f, 0.86f),
    var fogColor: FloatArray = floatArrayOf(0.0156f, 0.149f, 0.2509f),
    var fogDensity: Float = 2.0f,
    /** `waterFogKS = 1 / max(lightDir.z, 0.3)`. */
    var fogKS: Float = 1.0f / 0.85f,
    /** Region water height (RegionHandshake, default 20). */
    var waterHeight: Float = 20.0f,
)

/**
 * The world's materials, as far as this shell needs them today:
 * the two prim materials the object sync draws with, loaded from
 * the trunk's compiled `.filamat` assets (vendored byte-identical
 * at trunk head e5839404 — see docs/SEAM.md).
 *
 * This is deliberately a SUBSET of the trunk's `Materials`
 * (`viewer/world/Materials.kt`): that class has grown into the
 * full PBR / water / lit / terrain / sky / particle system, whose
 * closure (GltfMaterial, WaterPrimRender, SpotProjector,
 * MobileMaterialCompiler, …) is a vendor project of its own. The
 * world sync needs only the unlit prim path, so this loader
 * implements exactly that path — with the trunk's parameter
 * contract verbatim (`uColor`, `uGlow`, `uFullbright`,
 * `uUseTexture`, `uUvXform`, `uRotation`, `uTexture`, and the
 * `uLightDir` / `uLightColor` / `uAmbientColor` trio from
 * `applyLight`), so a face instance built here is the same
 * instance the trunk's `face()` builds for the same appearance.
 * The full Materials vendor lands with the
 * lit-material steps that need those materials; the
 * terrain material alone vendored at M6 step 395
 * (docs/M6-TERRAIN-RENDER.md) for [TerrainDraw],
 * the water material at M6 step 397
 * (docs/M6-WATER-PLANE.md) for [WaterDraw], and
 * the sky material at M6 step 398
 * (docs/M6-SKY-DOME.md) for [SkyDraw], and the
 * three lit PBR materials at M6 step 400
 * (docs/M6-PBR-LIT.md) for material faces —
 * vendored from trunk main b985a099, newer than
 * the e5839404 prim pair, because the lit
 * materials did not exist at that head in this
 * form (docs/SEAM.md records the divergence).
 */
class WorldMaterials(private val engine: Engine, private val context: Context) {

    private fun load(name: String): Material {
        val bytes = context.assets.open("materials/$name.filamat").use { it.readBytes() }
        val buf = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder()).put(bytes).also { it.flip() }
        return Material.Builder().payload(buf, buf.remaining()).build(engine)
    }

    val prim = load("prim")
    val primBlend = load("prim_blend")

    /**
     * The trunk's terrain material (M6 step 395 —
     * docs/M6-TERRAIN-RENDER.md), vendored
     * byte-identical with the prim pair (docs/SEAM.md);
     * [TerrainDraw] owns its instance and parameter
     * contract (`uComposition`, `uDetail0..3`,
     * `uFallback0..3`, `uDetailUse`, `uTileScale`,
     * `uLightPos` / `uLightColor` / `uAmbientColor`).
     */
    val terrain = load("terrain")

    /**
     * The trunk's water material (M6 step 397 —
     * docs/M6-WATER-PLANE.md), vendored
     * byte-identical with the prim pair
     * (docs/SEAM.md); [WaterDraw] owns its instance
     * and parameter contract (atmosphere block,
     * `uFogColor` / `uFogDensity`, fresnel, light
     * trio, `uCameraPos`, `uTime`, `uPixelAngle`,
     * `uWaterHeight`, wave tables).
     */
    val water = load("water")

    /**
     * The trunk's sky material (M6 step 398 —
     * docs/M6-SKY-DOME.md), vendored
     * byte-identical with the prim pair
     * (docs/SEAM.md); [SkyDraw] owns its instance
     * and parameter contract (atmosphere block,
     * `uSunDir` / `uMoonDir`, disc radii,
     * `uMoonBrightness`, `uMoonUp`).
     */
    val sky = load("sky")

    /**
     * The trunk's lit PBR materials (M6 step 400 —
     * docs/M6-PBR-LIT.md), vendored byte-identical
     * from trunk main b985a099 (docs/SEAM.md);
     * [unsharedLitFace] owns the parameter contract
     * (the trunk `applyLitParams` subset this
     * shell's resolved values can fill, the rest at
     * the trunk's no-projector / no-amblit /
     * white-slot defaults).
     */
    val primLit = load("prim_lit")
    val primLitMask = load("prim_lit_mask")
    val primLitBlend = load("prim_lit_blend")

    /** A 1x1 white texture bound to every sampler that has no real texture, so shaders can always sample. */
    val white: Texture = Texture.Builder().width(1).height(1).levels(1).sampler(Texture.Sampler.SAMPLER_2D)
        .format(Texture.InternalFormat.RGBA8).build(engine).also {
            val px = ByteBuffer.allocateDirect(4).order(ByteOrder.nativeOrder()).put(byteArrayOf(-1, -1, -1, -1)).also { b -> b.flip() }
            it.setImage(engine, 0, Texture.PixelBufferDescriptor(px, Texture.Format.RGBA, Texture.Type.UBYTE))
        }
    val sampler = TextureSampler(TextureSampler.MinFilter.LINEAR_MIPMAP_LINEAR, TextureSampler.MagFilter.LINEAR, TextureSampler.WrapMode.REPEAT)

    private val instances = HashMap<String, MaterialInstance>()

    /** A shared material instance for one face appearance (colour, glow, texture and its transform). */
    fun face(app: FaceAppearance, texture: Texture?, blend: Boolean, light: Lighting): MaterialInstance {
        val key = "$blend|${app.color.joinToString(",")}|${app.glow}|${app.fullbright}|${texture?.nativeObject}|${app.repeatU}|${app.repeatV}|${app.offsetU}|${app.offsetV}|${app.rotation}"
        return instances.getOrPut(key) {
            (if (blend) primBlend else prim).createInstance().also { mi ->
                configure(mi, app, texture, light)
            }
        }
    }

    /**
     * A fresh material instance the caller owns — and destroys
     * ([Engine.destroyMaterialInstance]) when it no longer uses
     * it. For faces whose texture changes over the session (the
     * baked avatar faces: placeholder, then a preview mip, then
     * the full texture, then a re-bake): the shared [face] cache
     * keys on the texture's native object, and a destroyed
     * texture's replacement can recycle that native address, so
     * a cached instance can come back bound to a dead texture.
     * Faces that never change texture keep using [face].
     */
    fun unsharedFace(app: FaceAppearance, texture: Texture?, blend: Boolean, light: Lighting): MaterialInstance {
        return (if (blend) primBlend else prim).createInstance().also { mi ->
            configure(mi, app, texture, light)
        }
    }

    private fun configure(mi: MaterialInstance, app: FaceAppearance, texture: Texture?, light: Lighting) {
        mi.setParameter("uColor", app.color[0], app.color[1], app.color[2], app.color[3])
        mi.setParameter("uGlow", app.glow)
        mi.setParameter("uFullbright", if (app.fullbright) 1f else 0f)
        mi.setParameter("uUseTexture", if (texture != null) 1f else 0f)
        mi.setParameter("uUvXform", app.repeatU, app.repeatV, app.offsetU, app.offsetV)
        mi.setParameter("uRotation", app.rotation)
        mi.setParameter("uTexture", texture ?: white, sampler)
        applyLight(mi, light)
    }

    /**
     * A fresh lit material instance the caller owns
     * (M6 step 400), configured whole from [plan]
     * and [app]: the trunk `applyLitParams` values
     * for the fields this shell resolves (linear
     * colour, roughness, metallic, emissive, glow,
     * TE transform, base-colour KHR transform,
     * double-sided, MASK threshold), the slot
     * samplers fed from [slotTextures] (M6 step
     * 401 — a slot with no resident texture yet
     * binds white with its use-flag at 0, and the
     * scene rebinds it in place through
     * [bindLitSlot] when the texture lands; normal
     * scale and occlusion strength at their glTF
     * defaults, 1), no projector, no amblit
     * additive, and the underwater-fog block from
     * [light]. Lit instances take no `uLightDir`
     * trio — the scene sun + indirect light light
     * them, so [applyLight] must never be called on
     * one (the parameters do not exist there).
     */
    fun unsharedLitFace(
        plan: PbrLitPlan,
        app: FaceAppearance,
        texture: Texture?,
        light: Lighting,
        slotTextures: Map<PbrSlot, Texture?> = emptyMap(),
    ): MaterialInstance {
        val material = when (plan.variant) {
            PbrLitVariant.OPAQUE -> primLit
            PbrLitVariant.MASKED -> primLitMask
            PbrLitVariant.BLEND -> primLitBlend
        }
        return material.createInstance().also { mi ->
            mi.setParameter(
                "uColor",
                plan.color[0], plan.color[1], plan.color[2], plan.color[3],
            )
            mi.setParameter("uRoughness", plan.roughness)
            mi.setParameter("uMetallic", plan.metallic)
            mi.setParameter(
                "uEmissive",
                plan.emissive[0], plan.emissive[1], plan.emissive[2],
            )
            mi.setParameter("uGlow", app.glow)
            mi.setParameter("uEmissiveMask", 0f)
            mi.setParameter("uUseTexture", if (texture != null) 1f else 0f)
            mi.setParameter(
                "uUvXform", app.repeatU, app.repeatV, app.offsetU, app.offsetV,
            )
            mi.setParameter("uRotation", app.rotation)
            mi.setParameter(
                "uKhrXform",
                plan.khr.offsetU, plan.khr.offsetV,
                plan.khr.scaleU, plan.khr.scaleV,
            )
            mi.setParameter("uKhrRotation", plan.khr.rotation)
            mi.setParameter("uTexture", texture ?: white, sampler)
            mi.setParameter("uNormalScale", 1f)
            mi.setParameter("uLegacyNormalUv", 0f)
            mi.setParameter(
                "uKhrNormalXform",
                plan.normalKhr.offsetU, plan.normalKhr.offsetV,
                plan.normalKhr.scaleU, plan.normalKhr.scaleV,
            )
            mi.setParameter("uKhrNormalRotation", plan.normalKhr.rotation)
            mi.setParameter("uOcclusionStrength", 1f)
            mi.setParameter("uLegacySpecularMode", 0f)
            mi.setParameter("uSpecColor", 1f, 1f, 1f)
            mi.setParameter("uSpecExp", 0f)
            mi.setParameter("uEnvIntensity", 0f)
            mi.setParameter(
                "uKhrMrXform",
                plan.metallicRoughnessKhr.offsetU,
                plan.metallicRoughnessKhr.offsetV,
                plan.metallicRoughnessKhr.scaleU,
                plan.metallicRoughnessKhr.scaleV,
            )
            mi.setParameter(
                "uKhrMrRotation", plan.metallicRoughnessKhr.rotation,
            )
            mi.setParameter(
                "uKhrEmissiveXform",
                plan.emissiveKhr.offsetU, plan.emissiveKhr.offsetV,
                plan.emissiveKhr.scaleU, plan.emissiveKhr.scaleV,
            )
            mi.setParameter(
                "uKhrEmissiveRotation", plan.emissiveKhr.rotation,
            )
            for (slot in PbrSlot.entries) {
                bindLitSlot(mi, slot, slotTextures[slot])
            }
            mi.setParameter("uUseProjector", 0f)
            mi.setParameter("uProjShadow", 1f)
            mi.setParameter("uUseProjShadowMap", 0f)
            mi.setParameter(
                "uProjLightSpaceMatrix",
                MaterialInstance.FloatElement.MAT4,
                floatArrayOf(
                    1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f,
                    0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f,
                ),
                0, 1,
            )
            mi.setParameter("uProjShadowMap", white, sampler)
            mi.setParameter("uProjMap", white, sampler)
            mi.setParameter("uAmblitGrey", 0f)
            mi.setParameter("uAmblitLightDir", 0f, 0f, 1f)
            mi.setParameter("uAmblitWeight", 0f)
            applyLitFog(mi, light)
            mi.setDoubleSided(plan.doubleSided)
            if (plan.variant == PbrLitVariant.MASKED) {
                mi.setMaskThreshold(plan.alphaCutoff)
            }
        }
    }

    /**
     * Bind one lit slot sampler (M6 step 401): the
     * resident [texture], or white with the
     * use-flag at 0 while it downloads / after it
     * evicts — the factor alone stands until the
     * real map lands. The slot's KHR transform is
     * set whole at instance creation from the
     * plan; only the sampler + use-flag move here.
     */
    fun bindLitSlot(mi: MaterialInstance, slot: PbrSlot, texture: Texture?) {
        val (use, map) = when (slot) {
            PbrSlot.NORMAL -> "uUseNormalMap" to "uNormalMap"
            PbrSlot.METALLIC_ROUGHNESS ->
                "uUseMetallicRoughnessMap" to "uMetallicRoughnessMap"
            PbrSlot.EMISSIVE -> "uUseEmissiveMap" to "uEmissiveMap"
        }
        mi.setParameter(use, if (texture != null) 1f else 0f)
        mi.setParameter(map, texture ?: white, sampler)
    }

    /** The lit materials' underwater-fog block, from the standing [Lighting]. */
    fun applyLitFog(mi: MaterialInstance, l: Lighting) {
        mi.setParameter(
            "uWaterFogColor", l.fogColor[0], l.fogColor[1], l.fogColor[2],
        )
        mi.setParameter("uWaterFogDensity", l.fogDensity)
        mi.setParameter("uWaterFogKS", l.fogKS)
        mi.setParameter("uWaterHeight", l.waterHeight)
    }

    fun applyLight(mi: MaterialInstance, l: Lighting) {
        mi.setParameter("uLightDir", l.lightDir[0], l.lightDir[1], l.lightDir[2])
        mi.setParameter("uLightColor", l.lightColor[0], l.lightColor[1], l.lightColor[2])
        mi.setParameter("uAmbientColor", l.ambient[0], l.ambient[1], l.ambient[2])
    }

    /** Re-apply the lighting to every cached face instance (when the environment changes). */
    fun relight(l: Lighting) {
        for (mi in instances.values) applyLight(mi, l)
    }

    fun destroy() {
        for (mi in instances.values) engine.destroyMaterialInstance(mi)
        instances.clear()
        engine.destroyTexture(white)
        engine.destroyMaterial(prim)
        engine.destroyMaterial(primBlend)
        engine.destroyMaterial(terrain)
        engine.destroyMaterial(water)
        engine.destroyMaterial(sky)
        engine.destroyMaterial(primLit)
        engine.destroyMaterial(primLitMask)
        engine.destroyMaterial(primLitBlend)
    }
}
