package app.linkpoint.quest.tools

import app.linkpoint.core.llsd.LlsdBinary
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.scene.METHOD_GLTF_MATERIAL_OVERRIDE
import app.linkpoint.core.scene.SceneStore
import app.linkpoint.quest.session.applyGenericStreamingMessage

/**
 * ProbeHarness section 440 (M6 step 386) lives in
 * its own file, like sections 332-439:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: GenericStreaming (High 31) sat decoded in
 * the trunk with parseOverridePayload +
 * SceneStore.applyOverride ready, but RegionConnect
 * had no dispatch arm for it, so every GLTF material
 * override (method 0x4175) was dropped on arrival
 * and the store's override cache stayed empty. Now
 * it lands through the pure dispatch in
 * GenericStreamingDispatch.kt; other methods, empty
 * or unparseable payloads and local id 0 touch
 * nothing.
 * Docs: docs/M6-GENERIC-STREAMING-DISPATCH.md.
 */
internal fun genericStreamingDispatchChecks() {
    fun payload(
        id: Int = 1234,
        te: List<Int> = listOf(0, 2),
        od: List<Any?> = listOf(
            mapOf("mf" to 0.5, "rf" to 0.25),
            mapOf("bc" to listOf(1.0, 0.0, 0.0, 1.0)),
        ),
    ): ByteArray = LlsdBinary.encode(mapOf("id" to id, "te" to te, "od" to od))
    fun message(
        data: ByteArray = payload(),
        method: Int = METHOD_GLTF_MATERIAL_OVERRIDE,
    ) = Incoming.GenericStreaming(method, data)

    // --- 440. M6, GenericStreaming GLTF material
    // override dispatch, step 386
    // (docs/M6-GENERIC-STREAMING-DISPATCH.md).
    check("override lands whole: faces, factors, version bump") {
        val store = SceneStore()
        val before = store.version
        val landed = applyGenericStreamingMessage(store, message())
        val faces = store.overridesFor(1234L)
        landed && store.version > before && faces != null &&
            faces.keys == setOf(0, 2) &&
            faces[0]?.metallicFactor == 0.5f &&
            faces[0]?.roughnessFactor == 0.25f &&
            faces[2]?.baseColor?.contentEquals(floatArrayOf(1f, 0f, 0f, 1f)) == true
    }
    check("notation payload lands the same, the wire shape") {
        val store = SceneStore()
        val notation = "{'id':i777,'te':[i1],'od':[{'mf':r0.75,'ds':true}]}"
            .toByteArray(Charsets.UTF_8)
        applyGenericStreamingMessage(store, message(data = notation)) &&
            store.overridesFor(777L)?.get(1)?.metallicFactor == 0.75f &&
            store.overridesFor(777L)?.get(1)?.doubleSided == true
    }
    check("unknown method touches nothing") {
        val store = SceneStore()
        val before = store.version
        !applyGenericStreamingMessage(store, message(method = 0x1234)) &&
            store.overridesFor(1234L) == null && store.version == before
    }
    check("empty payload touches nothing") {
        val store = SceneStore()
        val before = store.version
        !applyGenericStreamingMessage(store, message(data = ByteArray(0))) &&
            store.overridesFor(1234L) == null && store.version == before
    }
    check("unparseable payload touches nothing, never crashes") {
        val store = SceneStore()
        val before = store.version
        !applyGenericStreamingMessage(
            store,
            message(data = byteArrayOf(1, 2, 3, 4)),
        ) && store.overridesFor(1234L) == null && store.version == before
    }
    check("payload with no id touches nothing") {
        val store = SceneStore()
        val before = store.version
        !applyGenericStreamingMessage(
            store,
            message(data = LlsdBinary.encode(mapOf("te" to listOf(0)))),
        ) && store.version == before
    }
    check("payload with no te array touches nothing") {
        val store = SceneStore()
        val before = store.version
        !applyGenericStreamingMessage(
            store,
            message(data = LlsdBinary.encode(mapOf("id" to 1234))),
        ) && store.overridesFor(1234L) == null && store.version == before
    }
    check("local id zero names no object, touches nothing") {
        val store = SceneStore()
        val before = store.version
        !applyGenericStreamingMessage(store, message(data = payload(id = 0))) &&
            store.overridesFor(0L) == null && store.version == before
    }
    check("second payload replaces the face map wholesale") {
        val store = SceneStore()
        applyGenericStreamingMessage(store, message())
        applyGenericStreamingMessage(
            store,
            message(data = payload(te = listOf(1), od = listOf(mapOf("rf" to 0.9)))),
        )
        val faces = store.overridesFor(1234L)
        faces?.keys == setOf(1) && faces[1]?.roughnessFactor == 0.9f
    }
    check("empty face list clears every override, a real answer") {
        val store = SceneStore()
        applyGenericStreamingMessage(store, message())
        applyGenericStreamingMessage(
            store,
            message(data = payload(te = emptyList(), od = emptyList())),
        ) && store.overridesFor(1234L)?.isEmpty() == true
    }
    check("face without an od entry gets a default override") {
        val store = SceneStore()
        applyGenericStreamingMessage(
            store,
            message(data = payload(te = listOf(3), od = emptyList())),
        )
        val face = store.overridesFor(1234L)?.get(3)
        face != null && face.metallicFactor == null && face.baseColor == null
    }
    check("two objects keep independent overrides") {
        val store = SceneStore()
        applyGenericStreamingMessage(store, message())
        applyGenericStreamingMessage(store, message(data = payload(id = 5678)))
        store.overridesFor(1234L)?.keys == setOf(0, 2) &&
            store.overridesFor(5678L)?.keys == setOf(0, 2)
    }
    check("override caches before the object is known") {
        val store = SceneStore()
        applyGenericStreamingMessage(store, message()) &&
            store.get(1234L) == null && store.overridesFor(1234L) != null
    }
    check("faces beyond the MAX_TES ceiling are dropped") {
        val store = SceneStore()
        val te = (0 until 50).toList()
        applyGenericStreamingMessage(
            store,
            message(data = payload(te = te, od = te.map { mapOf("mf" to 0.1) })),
        )
        store.overridesFor(1234L)?.size == 45
    }
    check("store clear drops dispatched overrides, region-change shape") {
        val store = SceneStore()
        applyGenericStreamingMessage(store, message())
        store.clear()
        store.overridesFor(1234L) == null
    }
    check("rejected payload after a landed one keeps the landed map") {
        val store = SceneStore()
        applyGenericStreamingMessage(store, message())
        val before = store.version
        !applyGenericStreamingMessage(store, message(data = byteArrayOf(9, 9))) &&
            store.overridesFor(1234L)?.keys == setOf(0, 2) &&
            store.version == before
    }
}
