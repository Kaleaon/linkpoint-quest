package app.linkpoint.quest.render

import app.linkpoint.core.scene.AlphaMode
import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.GltfMaterial
import app.linkpoint.core.scene.MaterialOverride
import app.linkpoint.core.scene.ResolvedPbr
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.effectiveBaseColorTexture
import java.util.UUID

/**
 * The renderer reader for GLTF material overrides
 * (M6 step 388, docs/M6-MATERIAL-OVERRIDE-RENDER.md).
 *
 * Step 386 landed the dispatch: a GenericStreaming
 * 0x4175 payload now caches per-face overrides in the
 * scene store. Nothing read them back, so a cached
 * override never touched a drawn face. This is that
 * reader, pure so the harness drives it directly:
 * [SyncedWorldScene] asks it for each face it builds,
 * and [WorldSync] folds [overrideSignature] into the
 * object signature so an override arriving (or
 * clearing) rebuilds the drawn object instead of
 * waiting for an unrelated change.
 *
 * The resolution follows the trunk's documented
 * rules, not new semantics: per field, override →
 * base material asset → sDefault
 * ([ResolvedPbr.resolve]); the face colour × the
 * material base-colour factor multiply happens here
 * in the renderer (the trunk's note on
 * [ResolvedPbr.baseColor]); the sampled base-colour
 * texture is [effectiveBaseColorTexture]'s answer —
 * media wins, then the material's BASE_COLOR slot,
 * then the TextureEntry texture.
 *
 * What this shell cannot do yet, recorded rather
 * than faked: the base material asset is never
 * fetched here (`MaterialFetcher` stands in the
 * trunk, uninstantiated in this shell), so the
 * [baseMaterial] lookup the scene passes answers
 * null today and resolution is override → sDefault
 * until the fetch chunk lands; the prim material is
 * the unlit subset (docs/SEAM.md via
 * [WorldMaterials]), so metallic/roughness/emissive/
 * normal slots and the MASK alpha-cutoff discard
 * have no shader to land in — MASK reads as opaque
 * unless the multiplied alpha itself blends; and
 * world prim faces still build untextured, so the
 * resolved texture id is carried on the appearance
 * for the texture feed, while the colour multiply
 * and the blend choice affect drawing now. The TE
 * repeat/offset/rotation/glow/fullbright stand —
 * the material's UV transform rides with the PBR
 * shader chunk, where its conventions can be
 * honoured whole.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** One face's resolved drawing appearance, or null appearance for the caller's fallback. */
data class ResolvedFace(
    val appearance: FaceAppearance?,
    /** Draw through the blend material: material BLEND, or multiplied alpha under the opaque line. */
    val blend: Boolean,
)

/**
 * The appearance one face of [obj] draws with, given
 * the object's cached per-face [overrides] (the
 * store's `overridesFor` map, null when none have
 * arrived) and a [baseMaterial] lookup for the
 * face's PARAMS_RENDER_MATERIAL asset id.
 *
 * No override and no base asset: the raw
 * TextureEntry appearance stands exactly as before
 * this reader existed, blend by its alpha alone.
 * Avatars and textureless objects keep the null
 * appearance [faceAppearance] gives them — the
 * caller substitutes its fallback, unblended.
 */
fun resolvedFaceAppearance(
    obj: SimObject,
    faceIndex: Int,
    overrides: Map<Int, MaterialOverride>?,
    baseMaterial: (UUID) -> GltfMaterial? = { null },
): ResolvedFace {
    val raw = faceAppearance(obj, faceIndex)
        ?: return ResolvedFace(null, blend = false)
    val override = overrides?.get(faceIndex)
    val baseId = obj.materialIds.getOrNull(faceIndex)
        ?.takeIf { it != FaceAppearance.NULL_ID }
    val base = baseId?.let(baseMaterial)
    if (override == null && base == null) {
        return ResolvedFace(raw, blend = raw.color[3] < 0.99f)
    }
    val pbr = ResolvedPbr.resolve(base, override)
    // Face colour × material factor, clamped to the
    // appearance's documented 0..1 range (an override
    // factor itself is unclamped on the wire).
    val color = FloatArray(4) { i ->
        (raw.color[i] * pbr.baseColor.getOrElse(i) { 1f }).coerceIn(0f, 1f)
    }
    val faceTexture = raw.textureId.takeIf { raw.hasTexture }
    val mediaTexture = obj.mediaTextureIds.getOrNull(faceIndex)
        ?.takeIf { it != FaceAppearance.NULL_ID }
    val textureId = effectiveBaseColorTexture(pbr, faceTexture, mediaTexture)
        ?: FaceAppearance.NULL_ID
    return ResolvedFace(
        appearance = raw.copy(textureId = textureId, color = color),
        blend = pbr.alphaMode == AlphaMode.BLEND || color[3] < 0.99f,
    )
}

/**
 * The override fold of an object's draw signature:
 * each face's resolved fingerprint (the trunk's
 * [ResolvedPbr.fingerprint] — the renderer
 * re-applies when it moves), face order normalised
 * so map insertion order never rebuilds. Null and
 * empty both fold to 0: no overrides, no rebuild
 * owed. The base asset is not folded — its id
 * already rides the signature through
 * `materialIds`, and its arrival has no feed yet.
 */
fun overrideSignature(overrides: Map<Int, MaterialOverride>?): Int {
    if (overrides.isNullOrEmpty()) return 0
    var h = 0
    for (face in overrides.keys.sorted()) {
        h = h * 31 + face
        h = h * 31 + ResolvedPbr.resolve(null, overrides[face]).fingerprint()
    }
    return h
}
