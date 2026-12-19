package app.linkpoint.quest.render

import app.linkpoint.core.scene.AlphaMode
import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.GltfMaterial
import app.linkpoint.core.scene.MaterialOverride
import app.linkpoint.core.scene.ResolvedPbr
import app.linkpoint.core.scene.TextureSlot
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
 * Since M6 step 389 the base material asset is
 * fetched (the trunk `MaterialFetcher` over the
 * region's ViewerAsset capability, wired in
 * RegionConnect; docs/M6-MATERIAL-FETCH.md), so the
 * [baseMaterial] lookup answers the arrived asset
 * and resolution is override → base → sDefault as
 * designed. What this shell still cannot do,
 * recorded rather than faked: the prim material is
 * the unlit subset (docs/SEAM.md via
 * [WorldMaterials]), so metallic/roughness/emissive/
 * normal slots and the MASK alpha-cutoff discard
 * have no shader to land in — MASK reads as opaque
 * unless the multiplied alpha itself blends. Since
 * M6 step 390 the resolved texture id feeds the
 * drawn face (docs/M6-PRIM-TEXTURE-FEED.md), beside
 * the colour multiply and the blend choice; since
 * step 391 a legacy face's bound texture alpha
 * switches it to blend, while a material face's
 * alpha mode governs ([ResolvedFace.textureAlphaBlends]).
 * The TE
 * repeat/offset/rotation/glow/fullbright stand.
 * Since M6 step 400 the resolved values also ride
 * the face ([ResolvedFace.pbr] + the raw TE
 * colour) for the PBR lit plan
 * (docs/M6-PBR-LIT.md): metallic/roughness/
 * emissive, the MASK cutoff discard, double-sided
 * and the base-colour KHR transform land in the
 * trunk lit materials there; the slot textures
 * stay the feed chunk's.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** One face's resolved drawing appearance, or null appearance for the caller's fallback. */
data class ResolvedFace(
    val appearance: FaceAppearance?,
    /** Draw through the blend material: material BLEND, or multiplied alpha under the opaque line. */
    val blend: Boolean,
    /**
     * The bound texture's own alpha may switch the
     * face to blend (M6 step 391): true only on the
     * legacy TextureEntry path. A face with a GLTF
     * material follows its alpha mode instead —
     * OPAQUE ignores texture alpha, MASK waits for
     * the cutoff discard, BLEND already blends — so
     * the material path answers false. The scene
     * combines this with the bound texture's
     * `hasAlpha` in `primFaceBlend`.
     */
    val textureAlphaBlends: Boolean = false,
    /**
     * The resolved PBR values (M6 step 400), null
     * on the legacy path — where the lit plan
     * stands `LEGACY_PRIM_PBR` in (step 402).
     * [appearance]'s colour already carries the
     * base-colour factor in display space for the
     * unlit path; the lit plan linearises
     * [rawColor] and multiplies the factor itself
     * (the trunk rule), so both ride here.
     */
    val pbr: ResolvedPbr? = null,
    /**
     * The un-multiplied TextureEntry colour; null
     * only where no real face resolved (the
     * avatar placeholder / white fallback), which
     * is what keeps those unlit while a legacy
     * face lights (step 402).
     */
    val rawColor: FloatArray? = null,
    /**
     * The sampled base-colour texture is the
     * material's BASE_COLOR slot — only then does
     * its KHR transform apply (media and TE
     * textures never pick one up).
     */
    val baseTextureFromMaterial: Boolean = false,
) {
    // The appearance, resolved PBR values and
    // raw colour never ride a toString
    // (M6 step 517).
    override fun toString(): String =
        "ResolvedFace(" +
            "appearance=<redacted:${appearance != null}>, " +
            "blend=$blend, " +
            "textureAlphaBlends=$textureAlphaBlends, " +
            "pbr=<redacted:${pbr != null}>, " +
            "rawColor=<redacted:${rawColor != null}>, " +
            "baseTextureFromMaterial=" +
            "$baseTextureFromMaterial)"
}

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
    mediaPlaying: Boolean = false,
    parcelMediaTextureId: UUID? = null,
    baseMaterial: (UUID) -> GltfMaterial? = { null },
): ResolvedFace {
    val raw = faceAppearance(obj, faceIndex)
        ?: return ResolvedFace(null, blend = false)
    // M6 step 404: the trunk's switchTexture
    // rule — the face samples its media texture
    // only while the impl is PLAYING (a first
    // frame has arrived); resolved but unplayed
    // media leaves the diffuse/material texture
    // standing, on the legacy path too (media
    // on a plain prim is the common MoaP shape,
    // and it previously resolved only through a
    // GLTF material).
    val mediaTexture = if (mediaPlaying) {
        obj.mediaTextureIds.getOrNull(faceIndex)
            ?.takeIf {
                it != FaceAppearance.NULL_ID &&
                    it != FaceAppearance.BLANK_ID
            }
            // M6 step 412: a parcel-media face has
            // no per-face media id — its own
            // TextureEntry texture IS the parcel
            // media id, and the decoded frames
            // upload under that id.
            ?: parcelMediaTextureId?.takeIf {
                raw.textureId == it
            }
    } else {
        null
    }
    val override = overrides?.get(faceIndex)
    val baseId = obj.materialIds.getOrNull(faceIndex)
        ?.takeIf { it != FaceAppearance.NULL_ID }
    val base = baseId?.let(baseMaterial)
    if (override == null && base == null) {
        // Legacy path: colour alpha blends now, and
        // the bound texture's alpha may switch the
        // face to blend when it lands (step 391).
        // The raw colour rides so the lit plan can
        // light it through LEGACY_PRIM_PBR (step
        // 402); pbr stays null, which is the
        // legacy marker the plan reads. A playing
        // media face samples the media texture
        // and never switches on its alpha (the
        // media GpuTexture's hasAlpha is hardcoded
        // true — step 391's rule).
        return ResolvedFace(
            if (mediaTexture != null) {
                raw.copy(textureId = mediaTexture)
            } else {
                raw
            },
            blend = raw.color[3] < 0.99f,
            textureAlphaBlends = mediaTexture == null,
            rawColor = raw.color.copyOf(),
        )
    }
    val pbr = ResolvedPbr.resolve(base, override)
    // Face colour × material factor, clamped to the
    // appearance's documented 0..1 range (an override
    // factor itself is unclamped on the wire).
    val color = FloatArray(4) { i ->
        (raw.color[i] * pbr.baseColor.getOrElse(i) { 1f }).coerceIn(0f, 1f)
    }
    val faceTexture = raw.textureId.takeIf { raw.hasTexture }
    val textureId = effectiveBaseColorTexture(pbr, faceTexture, mediaTexture)
        ?: FaceAppearance.NULL_ID
    return ResolvedFace(
        appearance = raw.copy(textureId = textureId, color = color),
        blend = pbr.alphaMode == AlphaMode.BLEND || color[3] < 0.99f,
        pbr = pbr,
        rawColor = raw.color.copyOf(),
        baseTextureFromMaterial = mediaTexture == null &&
            pbr.textures[TextureSlot.BASE_COLOR] != null &&
            textureId == pbr.textures[TextureSlot.BASE_COLOR],
    )
}

/**
 * The override fold of an object's draw signature:
 * each face's resolved fingerprint (the trunk's
 * [ResolvedPbr.fingerprint] — the renderer
 * re-applies when it moves), face order normalised
 * so map insertion order never rebuilds. Null and
 * empty both fold to 0: no overrides, no rebuild
 * owed. The base asset is not folded here —
 * [resolvedMaterialSignature] is the fold the sync
 * uses since step 389, and it folds the arrived
 * base in beside the override.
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

/**
 * The base material asset ids [objects] need fetched
 * (M6 step 389): every face's PARAMS_RENDER_MATERIAL
 * id, null ids dropped, duplicates folded — one
 * asset serves every face that names it. Avatars
 * are skipped: their faces keep the null appearance
 * ([faceAppearance]), so fetching for them would
 * download assets nothing draws.
 */
fun neededBaseMaterialIds(objects: List<SimObject>): Set<UUID> {
    val ids = LinkedHashSet<UUID>()
    for (o in objects) {
        if (o.isAvatar) continue
        for (id in o.materialIds) {
            if (id != FaceAppearance.NULL_ID) ids += id
        }
    }
    return ids
}

/**
 * The arrived base materials for [objects] (M6 step
 * 389): [fetch] is asked once per distinct needed
 * id — the RegionConnect wiring requests the
 * download and peeks the cache, so asking is what
 * starts the fetch and a pending/failed asset
 * answers null and stays out of the map. The
 * snapshot carries this map; when an asset lands,
 * the next snapshot's map gains it and
 * [resolvedMaterialSignature] moves, rebuilding the
 * drawn object on the next sync (the sync re-runs
 * at least every 500 ms even at an unchanged store
 * version, so arrival never waits for an unrelated
 * world change).
 */
fun arrivedBaseMaterials(
    objects: List<SimObject>,
    fetch: (UUID) -> GltfMaterial?,
): Map<UUID, GltfMaterial> {
    val arrived = HashMap<UUID, GltfMaterial>()
    for (id in neededBaseMaterialIds(objects)) {
        fetch(id)?.let { arrived[id] = it }
    }
    return arrived
}

/**
 * The material fold of an object's draw signature
 * (M6 step 389): every face that carries an
 * override or a base material id folds its
 * RESOLVED fingerprint (override → arrived base →
 * sDefault), face order normalised. A face whose
 * base asset is still pending folds the
 * override/sDefault resolve; the asset landing
 * moves the fold and rebuilds the drawn object —
 * unless the arrived asset resolves exactly as the
 * pending fold did (a bare sDefault asset), in
 * which case the drawn appearance is already what
 * the asset would produce and no rebuild is owed.
 * No override and no material id folds to 0.
 */
fun resolvedMaterialSignature(
    materialIds: List<UUID>,
    overrides: Map<Int, MaterialOverride>?,
    baseMaterials: Map<UUID, GltfMaterial>,
): Int {
    val faces = sortedSetOf<Int>()
    materialIds.forEachIndexed { face, id ->
        if (id != FaceAppearance.NULL_ID) faces += face
    }
    overrides?.keys?.let { faces += it }
    if (faces.isEmpty()) return 0
    var h = 0
    for (face in faces) {
        val base = materialIds.getOrNull(face)
            ?.takeIf { it != FaceAppearance.NULL_ID }
            ?.let { baseMaterials[it] }
        h = h * 31 + face
        h = h * 31 + ResolvedPbr.resolve(base, overrides?.get(face)).fingerprint()
    }
    return h
}
