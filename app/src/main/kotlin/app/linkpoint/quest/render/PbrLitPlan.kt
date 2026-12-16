package app.linkpoint.quest.render

import app.linkpoint.core.env.DynamicSH
import app.linkpoint.core.scene.AlphaMode
import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.ResolvedPbr
import app.linkpoint.core.scene.TextureSlot
import app.linkpoint.core.scene.TextureTransform
import kotlin.math.sqrt

/**
 * The PBR lit-material plan (M6 step 400,
 * docs/M6-PBR-LIT.md).
 *
 * Steps 388+389 resolved every prim face's GLTF
 * material whole — override → base asset →
 * sDefault — but the drawn face still went through
 * the unlit prim subset, so metallic, roughness,
 * emissive, the MASK alpha-cutoff discard, the
 * double-sided flag and the material UV transform
 * had no shader to land in. This plan is the pure
 * half of closing that: which trunk lit variant a
 * face takes and the exact uniform values it is
 * configured with. [WorldMaterials.unsharedLitFace]
 * is the Filament half; [SyncedWorldScene] owns
 * the scene lights a lit material needs (a lit
 * face with no light in the scene is black — the
 * trunk `WorldRenderer` sun note).
 *
 * The selection rule and the colour maths are the
 * trunk's (`LitMaterial` in `viewer/world/
 * Materials.kt`, trunk main b985a099): fullbright
 * stays unlit (lighting must not touch it); MASK
 * takes the masked variant regardless of the
 * TextureEntry alpha (the viewer's opaque-pool
 * forcing); BLEND takes the transparent lit
 * variant; OPAQUE takes the opaque lit variant
 * only when the face is actually opaque, else the
 * blend variant. The lit `uColor` is the
 * linearised TextureEntry colour times the
 * material base-colour factor (alpha stays
 * linear), NOT the step-388 appearance colour —
 * that one already carries the factor in display
 * space for the unlit path, and multiplying again
 * would square it.
 *
 * One deliberate divergence from the trunk,
 * recorded in docs/SEAM.md: the trunk routes
 * legacy faces with no material through the lit
 * path too (its `LEGACY_PRIM_PBR` matte fallback).
 * This shell keeps legacy faces on the unlit prim
 * path exactly as they draw today and lights only
 * faces that carry a resolved material, so the
 * step changes nothing for the unmaterialled
 * world; the legacy-lit switch is its own chunk
 * with its own on-device calibration.
 *
 * The normal / metallic-roughness / emissive slot
 * textures feed since M6 step 401
 * (docs/M6-PBR-SLOT-FEED.md): the plan carries
 * their resolved ids and per-slot KHR transforms,
 * [pbrSlotBindings] decides which are feedable
 * assets, and the scene binds them through the
 * same `GpuTextures` shape as the base texture —
 * white with the use-flag at 0 until one lands,
 * the viewer's always-bound fallback.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** Which trunk lit material serves one face; unlit is the null plan. */
enum class PbrLitVariant { OPAQUE, MASKED, BLEND }

/** The trunk's normalized (non-physical) sun intensity (`WorldRenderer.SUN_INTENSITY`). */
const val PBR_SUN_INTENSITY = 3.0f

/**
 * One face's lit configuration: the variant, the
 * linear `uColor`, the resolved factors, and the
 * base-colour KHR transform (identity unless the
 * material supplies the sampled texture — the
 * caller passes the transform only then, as the
 * trunk does; here [planPbrLit] decides it from
 * whether the resolved BASE_COLOR slot supplied
 * the texture).
 */
data class PbrLitPlan(
    val variant: PbrLitVariant,
    val color: FloatArray,
    val roughness: Float,
    val metallic: Float,
    val emissive: FloatArray,
    /** The MASK discard threshold (the resolved cutoff); read only by MASKED. */
    val alphaCutoff: Float,
    val doubleSided: Boolean,
    val khr: TextureTransform,
    /** Resolved slot texture ids for the feed (step 401); null where the material supplies none. */
    val normalTextureId: java.util.UUID?,
    val metallicRoughnessTextureId: java.util.UUID?,
    val emissiveTextureId: java.util.UUID?,
    /** Per-slot KHR transforms (step 401); identity where the material supplies none. */
    val normalKhr: TextureTransform = TextureTransform(),
    val metallicRoughnessKhr: TextureTransform = TextureTransform(),
    val emissiveKhr: TextureTransform = TextureTransform(),
) {
    /**
     * The viewer's `minimum_alpha` mapping (trunk
     * `LitMaterial.minimumAlpha`): the cutoff only
     * for MASK, -1.0 (never discards) otherwise.
     * The masked variant discards through
     * Filament's own mask threshold, so this is the
     * documented pin, not a shader input.
     */
    val minimumAlpha: Float
        get() = if (variant == PbrLitVariant.MASKED) alphaCutoff else -1.0f

    override fun equals(other: Any?): Boolean =
        other is PbrLitPlan && variant == other.variant &&
            color.contentEquals(other.color) &&
            roughness == other.roughness && metallic == other.metallic &&
            emissive.contentEquals(other.emissive) &&
            alphaCutoff == other.alphaCutoff &&
            doubleSided == other.doubleSided && khr == other.khr &&
            normalTextureId == other.normalTextureId &&
            metallicRoughnessTextureId == other.metallicRoughnessTextureId &&
            emissiveTextureId == other.emissiveTextureId &&
            normalKhr == other.normalKhr &&
            metallicRoughnessKhr == other.metallicRoughnessKhr &&
            emissiveKhr == other.emissiveKhr

    override fun hashCode(): Int {
        var h = variant.hashCode()
        h = h * 31 + color.contentHashCode()
        h = h * 31 + roughness.hashCode()
        h = h * 31 + metallic.hashCode()
        h = h * 31 + emissive.contentHashCode()
        h = h * 31 + alphaCutoff.hashCode()
        h = h * 31 + doubleSided.hashCode()
        h = h * 31 + khr.hashCode()
        return h
    }
}

/**
 * The lit plan for one face, or null when the
 * face stays unlit: no resolved material (the
 * legacy path — see the file note), a fullbright
 * face, or no raw TextureEntry colour to
 * linearise ([rawColor] is the un-multiplied TE
 * colour [ResolvedFace] carries beside the
 * display-space appearance).
 *
 * [app] is the resolved appearance (its alpha is
 * the multiplied alpha the opaque test reads, as
 * the trunk reads its face colour); [blend] is
 * the resolved blend choice. [baseTextureFromMaterial]
 * says the sampled base-colour texture is the
 * material's BASE_COLOR slot (not media, not the
 * TE texture) — only then does the material's
 * KHR transform apply, so a TE or media texture
 * never picks up a stray material transform.
 */
fun planPbrLit(
    app: FaceAppearance,
    rawColor: FloatArray?,
    pbr: ResolvedPbr?,
    blend: Boolean,
    baseTextureFromMaterial: Boolean,
): PbrLitPlan? {
    if (pbr == null || rawColor == null || app.fullbright) return null
    val variant = when (pbr.alphaMode) {
        AlphaMode.MASK -> PbrLitVariant.MASKED
        AlphaMode.BLEND -> PbrLitVariant.BLEND
        AlphaMode.OPAQUE ->
            if (!blend && app.color[3] >= 0.99f) {
                PbrLitVariant.OPAQUE
            } else {
                PbrLitVariant.BLEND
            }
    }
    fun linear(channel: Float): Float =
        DynamicSH.srgbToLinear(channel.coerceIn(0f, 1f).toDouble()).toFloat()
    val color = floatArrayOf(
        linear(rawColor.getOrElse(0) { 1f }) * pbr.baseColor.getOrElse(0) { 1f },
        linear(rawColor.getOrElse(1) { 1f }) * pbr.baseColor.getOrElse(1) { 1f },
        linear(rawColor.getOrElse(2) { 1f }) * pbr.baseColor.getOrElse(2) { 1f },
        rawColor.getOrElse(3) { 1f } * pbr.baseColor.getOrElse(3) { 1f },
    )
    return PbrLitPlan(
        variant = variant,
        color = color,
        roughness = pbr.roughness,
        metallic = pbr.metallic,
        emissive = FloatArray(3) { pbr.emissive.getOrElse(it) { 0f } },
        alphaCutoff = pbr.alphaCutoff,
        doubleSided = pbr.doubleSided,
        khr = if (baseTextureFromMaterial) {
            pbr.transforms[TextureSlot.BASE_COLOR] ?: TextureTransform()
        } else {
            TextureTransform()
        },
        normalTextureId = pbr.textures[TextureSlot.NORMAL],
        metallicRoughnessTextureId = pbr.textures[TextureSlot.METALLIC_ROUGHNESS],
        emissiveTextureId = pbr.textures[TextureSlot.EMISSIVE],
        normalKhr = pbr.transforms[TextureSlot.NORMAL]
            ?: TextureTransform(),
        metallicRoughnessKhr =
            pbr.transforms[TextureSlot.METALLIC_ROUGHNESS]
                ?: TextureTransform(),
        emissiveKhr = pbr.transforms[TextureSlot.EMISSIVE]
            ?: TextureTransform(),
    )
}

/**
 * The scene-light plan a lit face needs: the
 * directional sun (direction the light travels —
 * the negative of the environment's
 * towards-the-light direction, normalised; colour
 * the environment light colour; the trunk's
 * normalized intensity) and the indirect light
 * (the sample's pre-scaled irradiance SH and the
 * ambient-derived intensity [WorldEnvironment]
 * carries). Null when no real environment stands
 * (hand-built or none — no invented sky light) or
 * any input is non-finite / degenerate.
 */
data class SceneLightPlan(
    val sunDirection: FloatArray,
    val sunColor: FloatArray,
    val sunIntensity: Float,
    val shIrradiance: FloatArray,
    val iblIntensity: Float,
) {
    override fun equals(other: Any?): Boolean =
        other is SceneLightPlan &&
            sunDirection.contentEquals(other.sunDirection) &&
            sunColor.contentEquals(other.sunColor) &&
            sunIntensity == other.sunIntensity &&
            shIrradiance.contentEquals(other.shIrradiance) &&
            iblIntensity == other.iblIntensity

    override fun hashCode(): Int {
        var h = sunDirection.contentHashCode()
        h = h * 31 + sunColor.contentHashCode()
        h = h * 31 + shIrradiance.contentHashCode()
        h = h * 31 + iblIntensity.hashCode()
        return h
    }
}

fun planSceneLight(env: WorldEnvironment?): SceneLightPlan? {
    val ibl = env?.ibl ?: return null
    if (ibl.shIrradiance.size != 27) return null
    if (!ibl.shIrradiance.all { it.isFinite() }) return null
    if (!ibl.intensity.isFinite() || ibl.intensity < 0f) return null
    val d = env.lightDir
    if (d.size < 3 || !d.all { it.isFinite() }) return null
    val len = sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2])
    if (len <= 0f || !len.isFinite()) return null
    val c = env.lightColor
    if (c.size < 3 || !c.all { it.isFinite() }) return null
    return SceneLightPlan(
        sunDirection = floatArrayOf(-d[0] / len, -d[1] / len, -d[2] / len),
        sunColor = FloatArray(3) { c[it] },
        sunIntensity = PBR_SUN_INTENSITY,
        shIrradiance = ibl.shIrradiance.copyOf(),
        iblIntensity = ibl.intensity,
    )
}
