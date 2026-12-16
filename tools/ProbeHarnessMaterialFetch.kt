package app.linkpoint.quest.tools

import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.GltfMaterial
import app.linkpoint.core.scene.MaterialOverride
import app.linkpoint.core.scene.PCode
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.TextureEntry
import app.linkpoint.core.scene.TextureSlot
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.render.WorldSnapshot
import app.linkpoint.quest.render.WorldSync
import app.linkpoint.quest.render.arrivedBaseMaterials
import app.linkpoint.quest.render.neededBaseMaterialIds
import app.linkpoint.quest.render.resolvedFaceAppearance
import app.linkpoint.quest.render.resolvedMaterialSignature
import app.linkpoint.quest.session.ViewerSession
import java.util.UUID

/**
 * ProbeHarness section 443 (M6 step 389) lives in
 * its own file, like sections 332-442:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: step 388 resolved faces through their
 * cached overrides, but the base material asset
 * was never fetched — MaterialFetcher stood
 * uninstantiated, so resolution stopped at
 * override → sDefault and a face whose material
 * lives only in the base asset drew raw. Now
 * RegionConnect creates the trunk MaterialFetcher
 * over ViewerAsset when the caps land and wires
 * the session's snapshot hook to request+peek;
 * the snapshot carries arrived assets, the sync
 * signature folds the resolved fingerprint so
 * arrival rebuilds, and buildDrawn resolves
 * override → base → sDefault.
 * Docs: docs/M6-MATERIAL-FETCH.md.
 */
internal fun materialFetchChecks() {
    val teTexture = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")
    val baseTexture = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd")
    val materialId = UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee")
    val otherMaterialId = UUID.fromString("ffffffff-ffff-ffff-ffff-ffffffffffff")

    fun prim(
        localId: Long = 7L,
        materialIds: List<UUID> = emptyList(),
        pcode: Int = PCode.PRIM,
    ) = SimObject(
        localId = localId,
        position = Vec3(10f, 20f, 30f),
        rotation = Quat.IDENTITY,
        pcode = pcode,
        textures = TextureEntry(
            FaceAppearance(
                teTexture, floatArrayOf(0.8f, 0.5f, 0.25f, 1f), 1f, 1f, 0f,
            ),
            emptyMap(),
        ),
        materialIds = materialIds,
    )

    val base = GltfMaterial(
        baseColor = floatArrayOf(0.5f, 1f, 1f, 1f),
        textures = mapOf(TextureSlot.BASE_COLOR to baseTexture),
    )

    // --- 443. M6, MaterialFetcher wiring, step 389
    // (docs/M6-MATERIAL-FETCH.md).
    check("needed ids fold duplicates and drop null ids") {
        val objects = listOf(
            prim(materialIds = listOf(materialId, FaceAppearance.NULL_ID, materialId)),
            prim(localId = 8L, materialIds = listOf(otherMaterialId)),
            prim(localId = 9L),
        )
        neededBaseMaterialIds(objects) == setOf(materialId, otherMaterialId)
    }
    check("avatars never need a base material fetch") {
        val avatar = prim(
            materialIds = listOf(materialId), pcode = PCode.AVATAR,
        )
        neededBaseMaterialIds(listOf(avatar)).isEmpty()
    }
    check("arrived asks once per distinct id, pending stays out") {
        val asked = ArrayList<UUID>()
        val objects = listOf(
            prim(materialIds = listOf(materialId, materialId)),
            prim(localId = 8L, materialIds = listOf(otherMaterialId)),
        )
        val arrived = arrivedBaseMaterials(objects) { id ->
            asked += id
            if (id == materialId) base else null
        }
        asked == listOf(materialId, otherMaterialId) &&
            arrived == mapOf(materialId to base)
    }
    check("resolved signature is zero with nothing to fold") {
        resolvedMaterialSignature(emptyList(), null, emptyMap()) == 0 &&
            resolvedMaterialSignature(
                listOf(FaceAppearance.NULL_ID), emptyMap(), emptyMap(),
            ) == 0
    }
    check("base arrival moves the resolved signature") {
        val pending = resolvedMaterialSignature(
            listOf(materialId), null, emptyMap(),
        )
        val arrived = resolvedMaterialSignature(
            listOf(materialId), null, mapOf(materialId to base),
        )
        pending != 0 && pending != arrived
    }
    check("a bare sDefault asset owes no rebuild") {
        val pending = resolvedMaterialSignature(
            listOf(materialId), null, emptyMap(),
        )
        val arrived = resolvedMaterialSignature(
            listOf(materialId), null, mapOf(materialId to GltfMaterial()),
        )
        pending == arrived
    }
    check("base arrival moves the signature under an override") {
        val overrides = mapOf(
            0 to MaterialOverride(baseColor = floatArrayOf(1f, 0f, 0f, 1f)),
        )
        val pending = resolvedMaterialSignature(
            listOf(materialId), overrides, emptyMap(),
        )
        val arrived = resolvedMaterialSignature(
            listOf(materialId), overrides, mapOf(materialId to base),
        )
        // The override wins the colour, but the base
        // still supplies the BASE_COLOR texture.
        pending != arrived
    }
    check("sync signature folds the arrived base") {
        val sync = WorldSync()
        val obj = prim(materialIds = listOf(materialId))
        sync.signature(obj) !=
            sync.signature(obj, null, mapOf(materialId to base)) &&
            sync.signature(obj, null, mapOf(materialId to base)) ==
            sync.signature(obj, null, mapOf(materialId to base))
    }
    check("arrival rebuilds the drawn object, create carries the base") {
        val sync = WorldSync()
        val obj = prim(materialIds = listOf(materialId))
        val head = floatArrayOf(0f, 0f, 30f)
        val t0 = 1_000_000_000L
        val first = sync.sync(WorldSnapshot(listOf(obj), null, 1), head, t0)
        val arrivedMap = mapOf(
            materialId to base,
            otherMaterialId to GltfMaterial(
                baseColor = floatArrayOf(0f, 1f, 0f, 1f),
            ),
        )
        val arrived = sync.sync(
            WorldSnapshot(listOf(obj), null, 2, baseMaterials = arrivedMap),
            head, t0,
        )
        val same = sync.sync(
            WorldSnapshot(listOf(obj), null, 3, baseMaterials = arrivedMap),
            head, t0,
        )
        first.creates.size == 1 && first.creates[0].baseMaterials.isEmpty() &&
            arrived.destroys == listOf(7L) && arrived.creates.size == 1 &&
            arrived.creates[0].baseMaterials == mapOf(materialId to base) &&
            same.creates.isEmpty() && same.destroys.isEmpty()
    }
    check("session snapshot asks the hook and carries arrived bases") {
        val session = ViewerSession(
            "First Last", "00000000-0000-0000-0000-000000000001",
        )
        session.store.putForTest(prim(materialIds = listOf(materialId)))
        val unwired = session.snapshot()
        var asked = 0
        session.baseMaterialFetch = { id ->
            asked++
            if (id == materialId) base else null
        }
        val wired = session.snapshot()
        unwired != null && unwired.baseMaterials.isEmpty() &&
            wired != null && wired.baseMaterials == mapOf(materialId to base) &&
            asked == 1
    }
    check("disconnect drops the fetch hook") {
        val session = ViewerSession(
            "First Last", "00000000-0000-0000-0000-000000000001",
        )
        session.baseMaterialFetch = { base }
        session.disconnect()
        session.baseMaterialFetch == null && session.snapshot() == null
    }
    check("arrived base resolves colour and texture on the face") {
        val obj = prim(materialIds = listOf(materialId))
        val arrived = mapOf(materialId to base)
        val resolved = resolvedFaceAppearance(obj, 0, null) { arrived[it] }
        resolved.appearance!!.color.contentEquals(
            floatArrayOf(0.4f, 0.5f, 0.25f, 1f),
        ) && resolved.appearance.textureId == baseTexture && !resolved.blend
    }
}
