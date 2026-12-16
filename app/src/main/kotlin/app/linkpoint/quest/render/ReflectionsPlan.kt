package app.linkpoint.quest.render

import app.linkpoint.core.env.DynamicCubemap
import app.linkpoint.core.env.DynamicSH
import app.linkpoint.core.env.Sky
import app.linkpoint.core.env.SkyState

/**
 * The reflections cubemap plan (M6 step 403 —
 * docs/M6-REFLECTIONS-CUBEMAP.md): the trunk
 * `ReflectionsManager` rule reduced to what this
 * shell can drive. The cubemap is the vendored
 * [DynamicCubemap] (GGX-prefiltered, regenerated
 * from the resolved sky), attached to the scene
 * `IndirectLight` through `Builder.reflections`
 * — the Java API has no post-hoc attach, so a
 * new cubemap texture forces an indirect-light
 * rebuild even when the SH fingerprint stands
 * (the trunk `IndirectLightManager` rule).
 *
 * Unlike the trunk, the cubemap does NOT become
 * the skybox here: the sky dome (step 398)
 * already draws the sky, and a cubemap skybox
 * under it would double-draw. Reflections only.
 */

/**
 * Filament `Texture.Usage.DEFAULT` (24 =
 * UPLOADABLE 8 | SAMPLEABLE 16), carried as a
 * plain int so this plan stays pure and the
 * harness can pin it. UPLOADABLE is load-bearing:
 * the flat viewer's shipped #758 crash
 * (Dec 14, 2026) was a reflections cubemap built
 * without it — SIGABRT "Texture is not
 * uploadable" on the first upload. The scene
 * passes this value to the texture builder
 * whole, so the pin guards the real build.
 */
const val REFLECTIONS_TEXTURE_USAGE: Int = 24

/** Filament `Texture.Usage.UPLOADABLE`. */
const val TEXTURE_USAGE_UPLOADABLE: Int = 8

/**
 * One reflections cubemap to generate: the sky it
 * renders from, the fingerprint that gates
 * regeneration, and the texture shape the scene
 * uploads (trunk values whole: 64px faces, 7 mip
 * levels, 6 faces, R11F_G11F_B10F packed words).
 */
data class ReflectionsPlan(
    val sky: Sky,
    val state: SkyState,
    val fingerprint: Long,
    val size: Int = DynamicCubemap.BASE_SIZE,
    val levels: Int = DynamicCubemap.levelsFor(),
    val faceCount: Int = DynamicCubemap.FACE_COUNT,
    val usage: Int = REFLECTIONS_TEXTURE_USAGE,
) {
    /** Edge length of mip [level] in texels. */
    fun levelSize(level: Int): Int = size shr level

    /** Bytes of all faces at [level] packed contiguously. */
    fun levelBytes(level: Int): Int {
        val s = levelSize(level)
        return faceCount * s * s * 4
    }
}

/**
 * Plan the reflections cubemap for one
 * environment, or null when no real sample
 * stands (hand-built environment, missing
 * sky/state, malformed SH) — no invented sky
 * reflections. The fingerprint is the trunk
 * `ReflectionsManager` gate: [DynamicSH.fingerprint]
 * over the SH plus the IBL intensity, so the
 * cubemap regenerates exactly when the sky the
 * irradiance came from actually moved.
 */
fun planReflections(env: WorldEnvironment?): ReflectionsPlan? {
    val ibl = env?.ibl ?: return null
    val sky = ibl.sky ?: return null
    val state = ibl.state ?: return null
    if (ibl.shIrradiance.size != 27) return null
    if (!ibl.shIrradiance.all { it.isFinite() }) return null
    if (!ibl.intensity.isFinite() || ibl.intensity < 0f) return null
    return ReflectionsPlan(
        sky = sky,
        state = state,
        fingerprint = DynamicSH.fingerprint(
            ibl.shIrradiance, ibl.intensity,
        ),
    )
}

/**
 * Whether a plan's cubemap still needs
 * generating: neither installed nor already in
 * flight under the same fingerprint (the trunk
 * scheduler's installed/requested gate).
 */
fun reflectionsNeedsGenerate(
    plan: ReflectionsPlan,
    installedFingerprint: Long?,
    requestedFingerprint: Long?,
): Boolean =
    plan.fingerprint != installedFingerprint &&
        plan.fingerprint != requestedFingerprint
