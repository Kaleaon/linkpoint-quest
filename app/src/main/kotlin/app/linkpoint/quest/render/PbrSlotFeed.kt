package app.linkpoint.quest.render

import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.TextureTransform
import java.util.UUID

/**
 * The PBR slot texture feed's pure decisions (M6
 * step 401, docs/M6-PBR-SLOT-FEED.md).
 *
 * Step 400 drew material faces lit but bound the
 * normal / metallic-roughness / emissive samplers
 * white with their use-flags at 0 — the factors
 * alone. The resolved material already carries the
 * slot texture ids (steps 388+389) and the plan
 * carries them with their per-slot KHR transforms;
 * this file decides which of them the scene may
 * feed, and [SyncedWorldScene] drives the Filament
 * side through the same `GpuTextures` shape as the
 * base-colour feed (step 390): resident binds at
 * build, arrival/promotion/eviction rebinds in
 * place on the per-frame pass, and the destroy
 * callback unbinds ahead of a texture's death so
 * no instance samples a destroyed texture.
 *
 * Slot ids are always asset ids — media never
 * supplies a slot — so there is no media
 * provenance case here; the only refusal is the
 * null / blank-white id, which samples nothing
 * (the shader's white fallback IS that texture,
 * exactly as [primTextureFeed] rules for the base).
 * A slot with no feedable id simply never binds:
 * its sampler stays white, its use-flag stays 0,
 * and the factor alone stands.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/** One lit slot sampler a material face can feed. */
enum class PbrSlot { NORMAL, METALLIC_ROUGHNESS, EMISSIVE }

/** One feedable slot: which sampler, which asset, which KHR transform. */
data class PbrSlotBinding(
    val slot: PbrSlot,
    val textureId: UUID,
    val khr: TextureTransform,
) {
    // The slot texture id and KHR transform
    // never ride a toString (M6 step 517).
    override fun toString(): String =
        "PbrSlotBinding(slot=$slot, " +
            "textureId=<redacted>, khr=<redacted>)"
}

/**
 * The feedable slots of one lit [plan], in slot
 * order: every slot whose resolved id is a real
 * asset (not null, not the null id, not the blank
 * white id). An unlit face has no plan and never
 * reaches here.
 */
fun pbrSlotBindings(plan: PbrLitPlan): List<PbrSlotBinding> {
    fun feedable(id: UUID?): UUID? = id?.takeIf {
        it != FaceAppearance.NULL_ID &&
            it != FaceAppearance.BLANK_ID
    }
    return listOfNotNull(
        feedable(plan.normalTextureId)?.let {
            PbrSlotBinding(PbrSlot.NORMAL, it, plan.normalKhr)
        },
        feedable(plan.metallicRoughnessTextureId)?.let {
            PbrSlotBinding(
                PbrSlot.METALLIC_ROUGHNESS, it,
                plan.metallicRoughnessKhr,
            )
        },
        feedable(plan.emissiveTextureId)?.let {
            PbrSlotBinding(PbrSlot.EMISSIVE, it, plan.emissiveKhr)
        },
    )
}
