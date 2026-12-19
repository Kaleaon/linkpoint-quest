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
 * Since M6 step 402 (docs/M6-LEGACY-LIT.md) the
 * recorded divergence is closed: a legacy face
 * with no material takes the trunk's
 * `LEGACY_PRIM_PBR` matte fallback through the
 * same lit variants, exactly as the trunk routes
 * it (`pbr ?: LEGACY_PRIM_PBR`). Fullbright faces
 * stay unlit, and a face with no raw
 * TextureEntry colour — the avatar placeholder /
 * white fallback, which never resolved a real
 * face — stays unlit too: the trunk lights legacy
 * prims, not its avatar placeholder (that has its
 * own `AVATAR_SKIN_PBR`, not consumed here).
 * Legacy normal/specular channels are not faked:
 * this shell resolves none, so the lit instance
 * keeps `uLegacySpecularMode` 0.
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
 * The trunk's matte dielectric fallback for legacy
 * (non-PBR) prims (`LitMaterial.LEGACY_PRIM_PBR`,
 * trunk main b985a099, M6 step 402): metallic 0 so
 * wood/stone/foliage do not render as solid metal
 * (glTF sDefault metallic is 1), roughness 0.85,
 * no emissive, OPAQUE, single-sided, no slot
 * textures or transforms.
 */
val LEGACY_PRIM_PBR = ResolvedPbr(
    baseColor = floatArrayOf(1f, 1f, 1f, 1f),
    metallic = 0.0f,
    roughness = 0.85f,
    emissive = floatArrayOf(0f, 0f, 0f),
    alphaMode = AlphaMode.OPAQUE,
    alphaCutoff = 0.5f,
    doubleSided = false,
    textures = emptyMap(),
    transforms = emptyMap(),
)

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
    /**
     * The face had no material and rides
     * [LEGACY_PRIM_PBR] (step 402). Only a legacy
     * plan's variant may move after build: its
     * bound texture's alpha switches it between
     * the opaque and blend lit variants (the
     * step-391 rule, [forTextureAlphaBlend]); a
     * material face's variant is fixed by its
     * alpha mode.
     */
    val legacy: Boolean = false,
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

    // The colours, KHR transforms and slot
    // texture ids never ride a toString
    // (M6 step 517).
    override fun toString(): String =
        "PbrLitPlan(variant=$variant, " +
            "color=<redacted:${color.size}>, " +
            "roughness=$roughness, " +
            "metallic=$metallic, " +
            "emissive=<redacted:${emissive.size}>, " +
            "alphaCutoff=$alphaCutoff, " +
            "doubleSided=$doubleSided, " +
            "khr=<redacted>, " +
            "normalTextureId=" +
            "<redacted:${normalTextureId != null}>, " +
            "metallicRoughnessTextureId=" +
            "<redacted:${metallicRoughnessTextureId != null}>, " +
            "emissiveTextureId=" +
            "<redacted:${emissiveTextureId != null}>, " +
            "normalKhr=<redacted>, " +
            "metallicRoughnessKhr=<redacted>, " +
            "emissiveKhr=<redacted>, " +
            "legacy=$legacy)"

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
            emissiveKhr == other.emissiveKhr &&
            legacy == other.legacy

    override fun hashCode(): Int {
        var h = variant.hashCode()
        h = h * 31 + color.contentHashCode()
        h = h * 31 + roughness.hashCode()
        h = h * 31 + metallic.hashCode()
        h = h * 31 + emissive.contentHashCode()
        h = h * 31 + alphaCutoff.hashCode()
        h = h * 31 + doubleSided.hashCode()
        h = h * 31 + khr.hashCode()
        h = h * 31 + legacy.hashCode()
        return h
    }
}

/**
 * The lit plan for one face, or null when the
 * face stays unlit: a fullbright face, or no raw
 * TextureEntry colour to linearise ([rawColor]
 * is the un-multiplied TE colour [ResolvedFace]
 * carries beside the display-space appearance;
 * null only where no real face resolved — the
 * avatar placeholder / white fallback). No
 * resolved material is the legacy path (step
 * 402): [LEGACY_PRIM_PBR] stands in, as the
 * trunk's `pbr ?: LEGACY_PRIM_PBR`.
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
    if (rawColor == null || app.fullbright) return null
    val resolved = pbr ?: LEGACY_PRIM_PBR
    val variant = when (resolved.alphaMode) {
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
        linear(rawColor.getOrElse(0) { 1f }) * resolved.baseColor.getOrElse(0) { 1f },
        linear(rawColor.getOrElse(1) { 1f }) * resolved.baseColor.getOrElse(1) { 1f },
        linear(rawColor.getOrElse(2) { 1f }) * resolved.baseColor.getOrElse(2) { 1f },
        rawColor.getOrElse(3) { 1f } * resolved.baseColor.getOrElse(3) { 1f },
    )
    return PbrLitPlan(
        variant = variant,
        color = color,
        roughness = resolved.roughness,
        metallic = resolved.metallic,
        emissive = FloatArray(3) { resolved.emissive.getOrElse(it) { 0f } },
        alphaCutoff = resolved.alphaCutoff,
        doubleSided = resolved.doubleSided,
        khr = if (baseTextureFromMaterial) {
            resolved.transforms[TextureSlot.BASE_COLOR] ?: TextureTransform()
        } else {
            TextureTransform()
        },
        normalTextureId = resolved.textures[TextureSlot.NORMAL],
        metallicRoughnessTextureId = resolved.textures[TextureSlot.METALLIC_ROUGHNESS],
        emissiveTextureId = resolved.textures[TextureSlot.EMISSIVE],
        normalKhr = resolved.transforms[TextureSlot.NORMAL]
            ?: TextureTransform(),
        metallicRoughnessKhr =
            resolved.transforms[TextureSlot.METALLIC_ROUGHNESS]
                ?: TextureTransform(),
        emissiveKhr = resolved.transforms[TextureSlot.EMISSIVE]
            ?: TextureTransform(),
        legacy = pbr == null,
    )
}

/**
 * This plan at the blend state the bound texture
 * decides (M6 step 402, carrying step 391's
 * texture-alpha rule onto the lit path): a legacy
 * face whose bound texture carries alpha draws
 * through the blend lit variant and switches back
 * to opaque when that texture evicts or is
 * replaced by an opaque one — [blend] is
 * `primFaceBlend`'s answer, which already folds
 * the appearance's own alpha choice in, so a
 * translucent legacy face stays blend either way.
 * A material face's variant is its alpha mode's
 * and never moves: the plan returns unchanged.
 */
fun PbrLitPlan.forTextureAlphaBlend(blend: Boolean): PbrLitPlan =
    if (!legacy) {
        this
    } else {
        copy(
            variant = if (blend) {
                PbrLitVariant.BLEND
            } else {
                PbrLitVariant.OPAQUE
            },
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
