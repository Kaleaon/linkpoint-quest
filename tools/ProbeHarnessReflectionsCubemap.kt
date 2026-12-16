package app.linkpoint.quest.tools

import app.linkpoint.core.env.DynamicCubemap
import app.linkpoint.core.env.DynamicSH
import app.linkpoint.core.env.RegionEnvironment
import app.linkpoint.quest.render.REFLECTIONS_TEXTURE_USAGE
import app.linkpoint.quest.render.TEXTURE_USAGE_UPLOADABLE
import app.linkpoint.quest.render.WorldEnvironment
import app.linkpoint.quest.render.planReflections
import app.linkpoint.quest.render.reflectionsNeedsGenerate
import java.io.File
import java.security.MessageDigest

/**
 * ProbeHarness section 457 (M6 step 403) lives in
 * its own file, like sections 332-456.
 * UNVERIFIED-ON-DEVICE.
 *
 * The reflections cubemap: the trunk
 * DynamicCubemap vendored byte-identical (SEAM
 * pin below), the pure plan (trunk fingerprint
 * gate, 64px/7-level/6-face shape, usage carrying
 * UPLOADABLE — the #758 lesson), generation from
 * a real sample packing every level whole, and
 * the installed/requested regeneration gate.
 * Docs: docs/M6-REFLECTIONS-CUBEMAP.md.
 */
private fun reflectionsBlobSha(bytes: ByteArray): String {
    val md = MessageDigest.getInstance("SHA-1")
    md.update("blob ${bytes.size}\u0000".toByteArray(Charsets.UTF_8))
    md.update(bytes)
    return md.digest().joinToString("") { "%02x".format(it) }
}

internal fun reflectionsCubemapChecks(seed: File) {
    // --- 457. M6, reflections cubemap, step 403
    // (docs/M6-REFLECTIONS-CUBEMAP.md).
    check("DynamicCubemap vendored byte-identical, SEAM pin") {
        val f = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/core/env/" +
                "DynamicCubemap.kt",
        )
        reflectionsBlobSha(f.readBytes()) ==
            "4a9e98f843462fd2cdec3886bbee9a78da06218b"
    }
    check("fromSample carries sky and state for generation") {
        val sample = RegionEnvironment.FALLBACK.sample(0.0)
        val env = WorldEnvironment.fromSample(sample, 20f)
        env.ibl!!.sky === sample.sky &&
            env.ibl!!.state === sample.state
    }
    check("plan carries trunk shape and fingerprint gate") {
        val sample = RegionEnvironment.FALLBACK.sample(0.0)
        val env = WorldEnvironment.fromSample(sample, 20f)
        val plan = planReflections(env)!!
        plan.sky === sample.sky &&
            plan.state === sample.state &&
            plan.fingerprint == DynamicSH.fingerprint(
                env.ibl!!.shIrradiance, env.ibl!!.intensity,
            ) &&
            plan.size == 64 && plan.levels == 7 &&
            plan.faceCount == 6 &&
            plan.levelSize(0) == 64 &&
            plan.levelSize(6) == 1 &&
            plan.levelBytes(0) == 6 * 64 * 64 * 4 &&
            plan.levelBytes(6) == 6 * 4
    }
    check("usage is DEFAULT and carries UPLOADABLE (#758)") {
        val sample = RegionEnvironment.FALLBACK.sample(0.0)
        val plan = planReflections(
            WorldEnvironment.fromSample(sample, 20f),
        )!!
        REFLECTIONS_TEXTURE_USAGE == 24 &&
            TEXTURE_USAGE_UPLOADABLE == 8 &&
            plan.usage == REFLECTIONS_TEXTURE_USAGE &&
            plan.usage and TEXTURE_USAGE_UPLOADABLE != 0
    }
    check("plan refuses hand-built and malformed input") {
        val sample = RegionEnvironment.FALLBACK.sample(0.0)
        val env = WorldEnvironment.fromSample(sample, 20f)
        val noIbl = env.copy(ibl = null)
        val noSky = env.copy(
            ibl = env.ibl!!.copy(sky = null, state = null),
        )
        val nanSh = env.copy(
            ibl = env.ibl!!.copy(
                shIrradiance = env.ibl!!.shIrradiance.copyOf()
                    .also { it[0] = Float.NaN },
            ),
        )
        planReflections(null) == null &&
            planReflections(noIbl) == null &&
            planReflections(noSky) == null &&
            planReflections(nanSh) == null
    }
    check("generation packs every level whole") {
        val sample = RegionEnvironment.FALLBACK.sample(0.0)
        val plan = planReflections(
            WorldEnvironment.fromSample(sample, 20f),
        )!!
        val cubemap = DynamicCubemap.generate(
            plan.sky, plan.state,
        )
        cubemap.size == plan.size &&
            cubemap.levels == plan.levels &&
            (0 until plan.levels).all { level ->
                cubemap.levelBytes(level) ==
                    plan.levelBytes(level) &&
                    cubemap.levelBuffer(level).remaining() ==
                    plan.levelBytes(level)
            }
    }
    check("regeneration gate: installed and in-flight stand") {
        val sample = RegionEnvironment.FALLBACK.sample(0.0)
        val plan = planReflections(
            WorldEnvironment.fromSample(sample, 20f),
        )!!
        reflectionsNeedsGenerate(plan, null, null) &&
            !reflectionsNeedsGenerate(
                plan, plan.fingerprint, null,
            ) &&
            !reflectionsNeedsGenerate(
                plan, null, plan.fingerprint,
            ) &&
            reflectionsNeedsGenerate(
                plan, plan.fingerprint + 1, null,
            )
    }
}
