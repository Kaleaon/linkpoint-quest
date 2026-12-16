package app.linkpoint.quest.session

import app.linkpoint.core.net.Incoming
import app.linkpoint.core.scene.METHOD_GLTF_MATERIAL_OVERRIDE
import app.linkpoint.core.scene.SceneStore
import app.linkpoint.core.scene.parseOverridePayload

/**
 * GenericStreaming GLTF material-override dispatch
 * (M6 step 386 — docs/M6-GENERIC-STREAMING-DISPATCH.md).
 *
 * The gap: `GenericStreaming` (High 31) sat decoded in
 * the vendored trunk, and both halves of its only
 * handled method stood ready beside it —
 * [parseOverridePayload] for the 0x4175 LLSD payload
 * and [SceneStore.applyOverride] for the per-face
 * override cache — but the region connect's message
 * dispatch had no arm for it, so every material
 * override the grid sent fell into the else-drop and
 * the store's override cache stayed empty forever.
 *
 * This function is the whole dispatch rule, kept pure
 * of the circuit so the harness can drive it against
 * a bare store:
 * - a method other than 0x4175
 *   ([METHOD_GLTF_MATERIAL_OVERRIDE]) is not ours to
 *   handle and touches nothing (false);
 * - an empty payload, a payload the parser rejects
 *   (not an LLSD map, no `id`, no `te` array,
 *   truncated notation/binary), or a payload naming
 *   local id 0 — no object — touches nothing (false);
 *   a malformed wire payload must never take the
 *   circuit loop down with it;
 * - any other payload lands in the store whole
 *   (true) — the store owns the merge: the object's
 *   face map is replaced wholesale, faces not listed
 *   have any existing override nulled, and the entry
 *   is cached even when the object itself is not yet
 *   known. An empty face list is a real answer — the
 *   grid cleared every override — and lands as an
 *   empty map.
 * Nothing is sent back: a material override is the
 * grid telling us, never a question to answer.
 *
 * Known trunk limit, recorded not papered over:
 * [parseOverridePayload] carries the object id as an
 * `Int`, while object local ids are U32 `Long`s in
 * the store, so an id above 2^31 would sign-extend
 * in [SceneStore.applyOverride] and miss its object.
 * Simulator local ids are small in practice; widening
 * the trunk payload type is a later chunk, not this
 * dispatch.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */

/**
 * Land one decoded `GenericStreaming` in [store] when
 * it carries a GLTF material override. Returns false,
 * store untouched, for any other method, an empty or
 * unparseable payload, or a payload naming local
 * id 0.
 */
fun applyGenericStreamingMessage(
    store: SceneStore,
    message: Incoming.GenericStreaming,
): Boolean {
    if (message.method != METHOD_GLTF_MATERIAL_OVERRIDE) return false
    if (message.data.isEmpty()) return false
    val payload = try {
        parseOverridePayload(message.data)
    } catch (e: IllegalArgumentException) {
        return false
    }
    if (payload.localId == 0) return false
    store.applyOverride(payload)
    return true
}
