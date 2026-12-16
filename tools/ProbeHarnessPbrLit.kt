package app.linkpoint.quest.tools

import app.linkpoint.core.env.DynamicSH
import app.linkpoint.core.env.RegionEnvironment
import app.linkpoint.core.scene.AlphaMode
import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.MaterialOverride
import app.linkpoint.core.scene.PCode
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.ResolvedPbr
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.TextureEntry
import app.linkpoint.core.scene.TextureSlot
import app.linkpoint.core.scene.TextureTransform
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.render.PBR_SUN_INTENSITY
import app.linkpoint.quest.render.PbrLitVariant
import app.linkpoint.quest.render.WorldEnvironment
import app.linkpoint.quest.render.WorldSnapshot
import app.linkpoint.quest.render.WorldSync
import app.linkpoint.quest.render.planPbrLit
import app.linkpoint.quest.render.planSceneLight
import app.linkpoint.quest.render.resolvedFaceAppearance
import java.io.File
import java.security.MessageDigest
import java.util.UUID
import kotlin.math.abs

/**
 * ProbeHarness section 454 (M6 step 400) lives in
 * its own file, like sections 332-453.
 * UNVERIFIED-ON-DEVICE.
 *
 * The PBR lit chunk: the trunk lit materials
 * vendored byte-identical (SEAM pins below), the
 * pure lit plan (trunk variant rule, linearised
 * colour times the factor, MASK cutoff, KHR only
 * on the material's own base texture, legacy and
 * fullbright faces unlit), the resolved face
 * carrying the values the plan reads, the
 * environment sample's irradiance SH + intensity
 * carried whole, the scene-light plan (sun
 * direction negated and normalised, trunk
 * intensity, refusals), and the sync noticing an
 * IBL-only environment change. Docs:
 * docs/M6-PBR-LIT.md.
 */
private fun pbrLitBlobSha(bytes: ByteArray): String {
    val md = MessageDigest.getInstance("SHA-1")
    md.update("blob ${bytes.size}\u0000".toByteArray(Charsets.UTF_8))
    md.update(bytes)
    return md.digest().joinToString("") { "%02x".format(it) }
}

internal fun pbrLitChecks(seed: File) {
    val normalId = UUID.fromString("11111111-1111-1111-1111-111111111111")
    val mrId = UUID.fromString("22222222-2222-2222-2222-222222222222")
    val emissiveId = UUID.fromString("33333333-3333-3333-3333-333333333333")
    val baseId = UUID.fromString("44444444-4444-4444-4444-444444444444")
    val mediaId = UUID.fromString("55555555-5555-5555-5555-555555555555")

    fun app(
        color: FloatArray = floatArrayOf(0.8f, 0.5f, 0.25f, 1f),
        fullbright: Boolean = false,
    ) = FaceAppearance(
        FaceAppearance.NULL_ID, color, 1f, 1f, 0f,
        fullbright = fullbright,
    )

    fun pbr(
        alphaMode: AlphaMode = AlphaMode.OPAQUE,
        alphaCutoff: Float = 0.5f,
    ) = ResolvedPbr(
        baseColor = floatArrayOf(0.5f, 1f, 1f, 0.8f),
        metallic = 0.9f,
        roughness = 0.35f,
        emissive = floatArrayOf(0.1f, 0.2f, 0.3f),
        alphaMode = alphaMode,
        alphaCutoff = alphaCutoff,
        doubleSided = true,
        textures = mapOf(
            TextureSlot.BASE_COLOR to baseId,
            TextureSlot.NORMAL to normalId,
            TextureSlot.METALLIC_ROUGHNESS to mrId,
            TextureSlot.EMISSIVE to emissiveId,
        ),
        transforms = mapOf(
            TextureSlot.BASE_COLOR to TextureTransform(
                offsetU = 0.25f, scaleU = 2f, rotation = 0.5f,
            ),
        ),
    )

    // --- 454. M6, PBR lit material faces, step 400
    // (docs/M6-PBR-LIT.md).
    check("vendored prim_lit.filamat blob sha") {
        val bytes = File(
            seed, "app/src/main/assets/materials/prim_lit.filamat",
        ).readBytes()
        pbrLitBlobSha(bytes) ==
            "e29d82be77c74db05e70fbf17425f06d3805e8d8"
    }
    check("vendored prim_lit_mask.filamat blob sha") {
        val bytes = File(
            seed, "app/src/main/assets/materials/prim_lit_mask.filamat",
        ).readBytes()
        pbrLitBlobSha(bytes) ==
            "2a4506dc6d64a060f22bb920130a02d662b286dc"
    }
    check("vendored prim_lit_blend.filamat blob sha") {
        val bytes = File(
            seed, "app/src/main/assets/materials/prim_lit_blend.filamat",
        ).readBytes()
        pbrLitBlobSha(bytes) ==
            "9ac7b9e0a3485ab2b9edf60d654de78259b05820"
    }
    check("fullbright and no-real-face stay unlit; legacy lights since step 402") {
        val raw = floatArrayOf(1f, 1f, 1f, 1f)
        planPbrLit(app(), raw, null, blend = false, true) != null &&
            planPbrLit(
                app(fullbright = true), raw, pbr(),
                blend = false, true,
            ) == null &&
            planPbrLit(
                app(fullbright = true), raw, null,
                blend = false, true,
            ) == null &&
            planPbrLit(app(), null, pbr(), blend = false, true) == null &&
            planPbrLit(app(), null, null, blend = false, true) == null
    }
    check("opaque material face takes the opaque lit variant, colour linearised") {
        val plan = planPbrLit(
            app(), floatArrayOf(1f, 0.5f, 0f, 1f), pbr(),
            blend = false, baseTextureFromMaterial = true,
        )!!
        // Linearised TE colour x factor: 1x0.5,
        // sRGB 0.5 -> 0.21404114 x1, 0, alpha linear.
        plan.variant == PbrLitVariant.OPAQUE &&
            abs(plan.color[0] - 0.5f) < 1e-6f &&
            abs(plan.color[1] - 0.21404114f) < 1e-6f &&
            plan.color[2] == 0f &&
            abs(plan.color[3] - 0.8f) < 1e-6f &&
            plan.minimumAlpha == -1.0f
    }
    check("MASK takes the masked variant regardless of TE alpha") {
        val plan = planPbrLit(
            app(color = floatArrayOf(1f, 1f, 1f, 0.25f)),
            floatArrayOf(1f, 1f, 1f, 0.25f),
            pbr(AlphaMode.MASK, alphaCutoff = 0.35f),
            blend = true, baseTextureFromMaterial = false,
        )!!
        plan.variant == PbrLitVariant.MASKED &&
            plan.alphaCutoff == 0.35f &&
            plan.minimumAlpha == 0.35f
    }
    check("BLEND and translucent OPAQUE take the blend lit variant") {
        val raw = floatArrayOf(1f, 1f, 1f, 1f)
        val blendPlan = planPbrLit(
            app(), raw, pbr(AlphaMode.BLEND),
            blend = true, baseTextureFromMaterial = false,
        )!!
        val translucent = planPbrLit(
            app(color = floatArrayOf(1f, 1f, 1f, 0.5f)), raw, pbr(),
            blend = true, baseTextureFromMaterial = false,
        )!!
        blendPlan.variant == PbrLitVariant.BLEND &&
            translucent.variant == PbrLitVariant.BLEND &&
            blendPlan.minimumAlpha == -1.0f
    }
    check("factors, emissive, double-sided and slot ids ride the plan") {
        val plan = planPbrLit(
            app(), floatArrayOf(1f, 1f, 1f, 1f), pbr(),
            blend = false, baseTextureFromMaterial = true,
        )!!
        plan.metallic == 0.9f && plan.roughness == 0.35f &&
            plan.emissive.contentEquals(floatArrayOf(0.1f, 0.2f, 0.3f)) &&
            plan.doubleSided &&
            plan.normalTextureId == normalId &&
            plan.metallicRoughnessTextureId == mrId &&
            plan.emissiveTextureId == emissiveId
    }
    check("KHR transform only on the material's own base texture") {
        val raw = floatArrayOf(1f, 1f, 1f, 1f)
        val own = planPbrLit(
            app(), raw, pbr(), blend = false,
            baseTextureFromMaterial = true,
        )!!
        val other = planPbrLit(
            app(), raw, pbr(), blend = false,
            baseTextureFromMaterial = false,
        )!!
        own.khr.offsetU == 0.25f && own.khr.scaleU == 2f &&
            own.khr.rotation == 0.5f &&
            other.khr == TextureTransform()
    }
    check("resolved face carries pbr, raw colour and base provenance") {
        val obj = SimObject(
            localId = 7L,
            position = Vec3(10f, 20f, 30f),
            rotation = Quat.IDENTITY,
            pcode = PCode.PRIM,
            textures = TextureEntry(
                FaceAppearance(
                    baseId, floatArrayOf(0.8f, 0.5f, 0.25f, 1f),
                    1f, 1f, 0f,
                ),
                emptyMap(),
            ),
            mediaTextureIds = listOf(mediaId),
        )
        val override = MaterialOverride(
            textures = listOf(baseId),
        )
        // Step 404: media provenance only while PLAYING.
        val withMedia = resolvedFaceAppearance(
            obj, 0, mapOf(0 to override), mediaPlaying = true,
        )
        val noMedia = resolvedFaceAppearance(
            obj.copy(mediaTextureIds = emptyList()),
            0, mapOf(0 to override),
        )
        val legacy = resolvedFaceAppearance(obj, 0, null)
        withMedia.pbr != null &&
            withMedia.rawColor!!.contentEquals(
                floatArrayOf(0.8f, 0.5f, 0.25f, 1f),
            ) &&
            !withMedia.baseTextureFromMaterial &&
            noMedia.baseTextureFromMaterial &&
            legacy.pbr == null &&
            legacy.rawColor!!.contentEquals(
                floatArrayOf(0.8f, 0.5f, 0.25f, 1f),
            )
    }
    check("fromSample carries the irradiance SH and intensity whole") {
        val sample = RegionEnvironment.FALLBACK.sample(0.0)
        val env = WorldEnvironment.fromSample(sample, 20f)
        val ibl = env.ibl!!
        ibl.shIrradiance.size == 27 &&
            ibl.shIrradiance.contentEquals(sample.shIrradiance) &&
            ibl.intensity == DynamicSH.iblIntensity(
                FloatArray(3) { sample.ambientColor[it].toFloat() },
                sample.sky.reflectionProbeAmbiance,
            )
    }
    check("scene light plan negates and normalises the sun direction") {
        val sample = RegionEnvironment.FALLBACK.sample(0.0)
        val env = WorldEnvironment.fromSample(sample, 20f)
        val plan = planSceneLight(env)!!
        val d = env.lightDir
        val len = kotlin.math.sqrt(
            d[0] * d[0] + d[1] * d[1] + d[2] * d[2],
        )
        plan.sunIntensity == PBR_SUN_INTENSITY &&
            PBR_SUN_INTENSITY == 3.0f &&
            abs(plan.sunDirection[0] + d[0] / len) < 1e-6f &&
            abs(plan.sunDirection[1] + d[1] / len) < 1e-6f &&
            abs(plan.sunDirection[2] + d[2] / len) < 1e-6f &&
            plan.sunColor.contentEquals(env.lightColor) &&
            plan.shIrradiance.contentEquals(env.ibl!!.shIrradiance) &&
            plan.iblIntensity == env.ibl!!.intensity
    }
    check("scene light plan refuses hand-built and degenerate input") {
        val sample = RegionEnvironment.FALLBACK.sample(0.0)
        val env = WorldEnvironment.fromSample(sample, 20f)
        val handBuilt = env.copy(ibl = null)
        val nanSh = env.copy(
            ibl = env.ibl!!.copy(
                shIrradiance = env.ibl!!.shIrradiance.copyOf()
                    .also { it[0] = Float.NaN },
            ),
        )
        val zeroDir = env.copy(lightDir = floatArrayOf(0f, 0f, 0f))
        planSceneLight(null) == null &&
            planSceneLight(handBuilt) == null &&
            planSceneLight(nanSh) == null &&
            planSceneLight(zeroDir) == null
    }
    check("sync notices an IBL-only environment change") {
        val sample = RegionEnvironment.FALLBACK.sample(0.0)
        fun env() = WorldEnvironment.fromSample(sample, 20f)
        val head = floatArrayOf(128f, 128f, 30f)
        val sync = WorldSync()
        val first = sync.sync(
            WorldSnapshot(emptyList(), env(), 1L),
            head, 1_000_000_000L,
        )
        val changed = env().let {
            it.copy(ibl = it.ibl!!.copy(intensity = it.ibl!!.intensity + 0.5f))
        }
        val second = sync.sync(
            WorldSnapshot(emptyList(), changed, 2L),
            head, 2_000_000_000L,
        )
        val third = sync.sync(
            WorldSnapshot(emptyList(), env(), 3L),
            head, 3_000_000_000L,
        )
        first.environmentChanged && second.environmentChanged &&
            third.environmentChanged
    }
}
