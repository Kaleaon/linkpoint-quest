package app.linkpoint.quest.tools

import app.linkpoint.core.scene.AlphaMode
import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.ResolvedPbr
import app.linkpoint.core.scene.TextureSlot
import app.linkpoint.core.scene.TextureTransform
import app.linkpoint.quest.render.PbrSlot
import app.linkpoint.quest.render.pbrSlotBindings
import app.linkpoint.quest.render.planPbrLit
import java.io.File
import java.util.UUID

/**
 * ProbeHarness section 455 (M6 step 401) lives in
 * its own file, like sections 332-454.
 * UNVERIFIED-ON-DEVICE.
 *
 * The PBR slot texture feed: the plan carries the
 * per-slot KHR transforms, the pure feed answers
 * which slots are feedable assets (null / blank /
 * null-id refused, the rest in slot order), and
 * the Filament half's sampler/use-flag parameter
 * contract is pinned in source. Docs:
 * docs/M6-PBR-SLOT-FEED.md.
 */
internal fun pbrSlotFeedChecks(seed: File) {
    val normalId = UUID.fromString("11111111-1111-1111-1111-111111111111")
    val mrId = UUID.fromString("22222222-2222-2222-2222-222222222222")
    val emissiveId = UUID.fromString("33333333-3333-3333-3333-333333333333")

    fun app() = FaceAppearance(
        FaceAppearance.NULL_ID, floatArrayOf(1f, 1f, 1f, 1f),
        1f, 1f, 0f,
    )

    fun pbr(
        textures: Map<TextureSlot, UUID>,
        transforms: Map<TextureSlot, TextureTransform> = emptyMap(),
    ) = ResolvedPbr(
        baseColor = floatArrayOf(1f, 1f, 1f, 1f),
        metallic = 1f,
        roughness = 1f,
        emissive = floatArrayOf(0f, 0f, 0f),
        alphaMode = AlphaMode.OPAQUE,
        alphaCutoff = 0.5f,
        doubleSided = false,
        textures = textures,
        transforms = transforms,
    )

    fun plan(
        textures: Map<TextureSlot, UUID>,
        transforms: Map<TextureSlot, TextureTransform> = emptyMap(),
    ) = planPbrLit(
        app(), floatArrayOf(1f, 1f, 1f, 1f),
        pbr(textures, transforms),
        blend = false, baseTextureFromMaterial = true,
    )!!

    // --- 455. M6, PBR slot texture feed, step 401
    // (docs/M6-PBR-SLOT-FEED.md).
    check("all three slots feed in slot order with their ids") {
        val bindings = pbrSlotBindings(
            plan(
                mapOf(
                    TextureSlot.EMISSIVE to emissiveId,
                    TextureSlot.NORMAL to normalId,
                    TextureSlot.METALLIC_ROUGHNESS to mrId,
                ),
            ),
        )
        bindings.map { it.slot } == listOf(
            PbrSlot.NORMAL,
            PbrSlot.METALLIC_ROUGHNESS,
            PbrSlot.EMISSIVE,
        ) && bindings.map { it.textureId } ==
            listOf(normalId, mrId, emissiveId)
    }
    check("per-slot KHR transforms ride the plan and the bindings") {
        val normalKhr = TextureTransform(
            offsetU = 0.25f, scaleU = 2f, rotation = 0.5f,
        )
        val emissiveKhr = TextureTransform(offsetV = 0.75f, scaleV = 4f)
        val lit = plan(
            mapOf(
                TextureSlot.NORMAL to normalId,
                TextureSlot.METALLIC_ROUGHNESS to mrId,
                TextureSlot.EMISSIVE to emissiveId,
            ),
            mapOf(
                TextureSlot.NORMAL to normalKhr,
                TextureSlot.EMISSIVE to emissiveKhr,
            ),
        )
        val bindings = pbrSlotBindings(lit)
        lit.normalKhr == normalKhr &&
            lit.metallicRoughnessKhr == TextureTransform() &&
            lit.emissiveKhr == emissiveKhr &&
            bindings[0].khr == normalKhr &&
            bindings[1].khr == TextureTransform() &&
            bindings[2].khr == emissiveKhr
    }
    check("null, blank and absent slots never feed; real ones stand") {
        val bindings = pbrSlotBindings(
            plan(
                mapOf(
                    TextureSlot.NORMAL to FaceAppearance.NULL_ID,
                    TextureSlot.METALLIC_ROUGHNESS to
                        FaceAppearance.BLANK_ID,
                    TextureSlot.EMISSIVE to emissiveId,
                ),
            ),
        )
        bindings.size == 1 &&
            bindings[0].slot == PbrSlot.EMISSIVE &&
            bindings[0].textureId == emissiveId &&
            pbrSlotBindings(plan(emptyMap())).isEmpty()
    }
    check("slot sampler and use-flag parameter contract pinned") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/render/" +
                "WorldMaterials.kt",
        ).readText()
        listOf(
            "\"uUseNormalMap\" to \"uNormalMap\"",
            "\"uUseMetallicRoughnessMap\" to " +
                "\"uMetallicRoughnessMap\"",
            "\"uUseEmissiveMap\" to \"uEmissiveMap\"",
            "\"uKhrNormalXform\"",
            "\"uKhrMrXform\"",
            "\"uKhrEmissiveXform\"",
        ).all { it in src }
    }
    check("scene feeds slots through get, peek and the destroy callback") {
        val src = File(
            seed,
            "app/src/main/kotlin/app/linkpoint/quest/render/" +
                "SyncedWorldScene.kt",
        ).readText()
        "pbrSlotBindings(it)" in src &&
            "gpu.get(slot.textureId)" in src &&
            "peekResident(slot.textureId)" in src &&
            "binding.slotBound[slot.slot] === old" in src &&
            "pbrSlotTexturesBound = slotBoundCount" in src
    }
}
