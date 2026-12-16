package app.linkpoint.quest.tools

import app.linkpoint.core.scene.AlphaMode
import app.linkpoint.core.scene.FaceAppearance
import app.linkpoint.core.scene.GltfMaterial
import app.linkpoint.core.scene.MaterialOverride
import app.linkpoint.core.scene.OverridePayload
import app.linkpoint.core.scene.PCode
import app.linkpoint.core.scene.Quat
import app.linkpoint.core.scene.SimObject
import app.linkpoint.core.scene.TextureEntry
import app.linkpoint.core.scene.TextureSlot
import app.linkpoint.core.scene.Vec3
import app.linkpoint.quest.render.WorldSnapshot
import app.linkpoint.quest.render.WorldSync
import app.linkpoint.quest.render.overrideSignature
import app.linkpoint.quest.render.resolvedFaceAppearance
import app.linkpoint.quest.session.ViewerSession
import java.util.UUID

/**
 * ProbeHarness section 442 (M6 step 388) lives in
 * its own file, like sections 332-441:
 * ProbeHarness.kt's file class hit the JVM
 * class-size limit, so new sections go in sibling
 * files and verify.sh compiles them beside
 * ProbeHarness.kt. UNVERIFIED-ON-DEVICE.
 *
 * The gap: step 386 cached GLTF material overrides
 * in the scene store, but nothing read them back —
 * a cached override never touched a drawn face.
 * Now resolvedFaceAppearance resolves each face
 * through its override (trunk rule: override →
 * base → sDefault, face colour × factor, media →
 * material → TE texture), the snapshot carries the
 * overrides, and the sync signature folds them so
 * landing/clearing rebuilds the drawn object.
 * Docs: docs/M6-MATERIAL-OVERRIDE-RENDER.md.
 */
internal fun materialOverrideRenderChecks() {
    val teTexture = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa")
    val overrideTexture = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb")
    val mediaTexture = UUID.fromString("cccccccc-cccc-cccc-cccc-cccccccccccc")
    val baseTexture = UUID.fromString("dddddddd-dddd-dddd-dddd-dddddddddddd")
    val materialId = UUID.fromString("eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee")

    fun prim(
        color: FloatArray = floatArrayOf(0.8f, 0.5f, 0.25f, 1f),
        textureId: UUID = teTexture,
        materialIds: List<UUID> = emptyList(),
        mediaTextureIds: List<UUID> = emptyList(),
        pcode: Int = PCode.PRIM,
        withTe: Boolean = true,
    ) = SimObject(
        localId = 7L,
        position = Vec3(10f, 20f, 30f),
        rotation = Quat.IDENTITY,
        pcode = pcode,
        textures = if (withTe) {
            TextureEntry(
                FaceAppearance(textureId, color, 1f, 1f, 0f),
                emptyMap(),
            )
        } else {
            null
        },
        materialIds = materialIds,
        mediaTextureIds = mediaTextureIds,
    )

    // --- 442. M6, GLTF material-override renderer
    // reader, step 388
    // (docs/M6-MATERIAL-OVERRIDE-RENDER.md).
    check("no override and no base leaves the TE appearance standing") {
        val obj = prim()
        val resolved = resolvedFaceAppearance(obj, 0, null)
        resolved.appearance == obj.textures!!.face(0) && !resolved.blend
    }
    check("no override keeps the legacy alpha blend rule") {
        val resolved = resolvedFaceAppearance(
            prim(color = floatArrayOf(1f, 1f, 1f, 0.5f)), 0, emptyMap(),
        )
        resolved.blend && resolved.appearance!!.color[3] == 0.5f
    }
    check("override base colour multiplies the face colour") {
        val overrides = mapOf(
            0 to MaterialOverride(baseColor = floatArrayOf(0.5f, 0.5f, 1f, 1f)),
        )
        val resolved = resolvedFaceAppearance(prim(), 0, overrides)
        resolved.appearance!!.color.contentEquals(
            floatArrayOf(0.4f, 0.25f, 0.25f, 1f),
        ) && !resolved.blend
    }
    check("override alpha multiplies and blends under the opaque line") {
        val overrides = mapOf(
            0 to MaterialOverride(baseColor = floatArrayOf(1f, 1f, 1f, 0.5f)),
        )
        val resolved = resolvedFaceAppearance(prim(), 0, overrides)
        resolved.appearance!!.color[3] == 0.5f && resolved.blend
    }
    check("multiplied colour clamps to the appearance range") {
        val overrides = mapOf(
            0 to MaterialOverride(baseColor = floatArrayOf(4f, 4f, 4f, 4f)),
        )
        val resolved = resolvedFaceAppearance(prim(), 0, overrides)
        resolved.appearance!!.color.contentEquals(
            floatArrayOf(1f, 1f, 1f, 1f),
        )
    }
    check("override base-colour texture replaces the TE texture") {
        val overrides = mapOf(
            0 to MaterialOverride(textures = listOf(overrideTexture)),
        )
        val resolved = resolvedFaceAppearance(prim(), 0, overrides)
        resolved.appearance!!.textureId == overrideTexture
    }
    check("override without a texture keeps the TE texture") {
        val overrides = mapOf(
            0 to MaterialOverride(baseColor = floatArrayOf(1f, 0f, 0f, 1f)),
        )
        val resolved = resolvedFaceAppearance(prim(), 0, overrides)
        resolved.appearance!!.textureId == teTexture
    }
    check("media texture wins over the override texture") {
        val overrides = mapOf(
            0 to MaterialOverride(textures = listOf(overrideTexture)),
        )
        val obj = prim(mediaTextureIds = listOf(mediaTexture))
        // Step 404: media wins only while PLAYING.
        val resolved = resolvedFaceAppearance(
            obj, 0, overrides, mediaPlaying = true,
        )
        resolved.appearance!!.textureId == mediaTexture
    }
    check("BLEND alpha mode blends at full alpha") {
        val overrides = mapOf(0 to MaterialOverride(alphaMode = AlphaMode.BLEND))
        val resolved = resolvedFaceAppearance(prim(), 0, overrides)
        resolved.blend && resolved.appearance!!.color[3] == 1f
    }
    check("MASK reads opaque at full alpha until the PBR shader chunk") {
        val overrides = mapOf(
            0 to MaterialOverride(alphaMode = AlphaMode.MASK, alphaCutoff = 0.5f),
        )
        val resolved = resolvedFaceAppearance(prim(), 0, overrides)
        !resolved.blend
    }
    check("base material factor and texture apply without an override") {
        val obj = prim(materialIds = listOf(materialId))
        val base = GltfMaterial(
            baseColor = floatArrayOf(0.5f, 1f, 1f, 1f),
            textures = mapOf(TextureSlot.BASE_COLOR to baseTexture),
        )
        val resolved = resolvedFaceAppearance(obj, 0, null) { id ->
            if (id == materialId) base else null
        }
        resolved.appearance!!.color[0] == 0.4f &&
            resolved.appearance.textureId == baseTexture
    }
    check("override wins per field over the base material") {
        val obj = prim(materialIds = listOf(materialId))
        val base = GltfMaterial(
            baseColor = floatArrayOf(0.5f, 0.5f, 0.5f, 1f),
            textures = mapOf(TextureSlot.BASE_COLOR to baseTexture),
        )
        val overrides = mapOf(
            0 to MaterialOverride(baseColor = floatArrayOf(1f, 1f, 1f, 1f)),
        )
        val resolved = resolvedFaceAppearance(obj, 0, overrides) { base }
        // Colour from the override, texture still the base's.
        resolved.appearance!!.color.contentEquals(
            floatArrayOf(0.8f, 0.5f, 0.25f, 1f),
        ) && resolved.appearance.textureId == baseTexture
    }
    check("null material id is never looked up") {
        var lookedUp = false
        val obj = prim(materialIds = listOf(FaceAppearance.NULL_ID))
        val resolved = resolvedFaceAppearance(obj, 0, null) {
            lookedUp = true
            null
        }
        !lookedUp && resolved.appearance!!.textureId == teTexture
    }
    check("avatar and textureless faces keep the null appearance") {
        val avatar = resolvedFaceAppearance(
            prim(pcode = PCode.AVATAR),
            0,
            mapOf(0 to MaterialOverride(baseColor = floatArrayOf(1f, 0f, 0f, 1f))),
        )
        val bare = resolvedFaceAppearance(prim(withTe = false), 0, null)
        avatar.appearance == null && !avatar.blend &&
            bare.appearance == null && !bare.blend
    }
    check("override signature folds faces order-independently") {
        val red = MaterialOverride(baseColor = floatArrayOf(1f, 0f, 0f, 1f))
        val blue = MaterialOverride(baseColor = floatArrayOf(0f, 0f, 1f, 1f))
        overrideSignature(null) == 0 && overrideSignature(emptyMap()) == 0 &&
            overrideSignature(mapOf(0 to red, 2 to blue)) ==
            overrideSignature(mapOf(2 to blue, 0 to red)) &&
            overrideSignature(mapOf(0 to red)) != overrideSignature(mapOf(1 to red)) &&
            overrideSignature(mapOf(0 to red)) != overrideSignature(mapOf(0 to blue))
    }
    check("sync create carries overrides and a change rebuilds") {
        val sync = WorldSync()
        val obj = prim()
        val head = floatArrayOf(0f, 0f, 30f)
        val t0 = 1_000_000_000L
        val red = mapOf(
            7L to mapOf(0 to MaterialOverride(baseColor = floatArrayOf(1f, 0f, 0f, 1f))),
        )
        val blue = mapOf(
            7L to mapOf(0 to MaterialOverride(baseColor = floatArrayOf(0f, 0f, 1f, 1f))),
        )
        val first = sync.sync(WorldSnapshot(listOf(obj), null, 1, red), head, t0)
        val same = sync.sync(WorldSnapshot(listOf(obj), null, 2, red), head, t0)
        val changed = sync.sync(WorldSnapshot(listOf(obj), null, 3, blue), head, t0)
        val cleared = sync.sync(WorldSnapshot(listOf(obj), null, 4), head, t0)
        first.creates.size == 1 &&
            first.creates[0].overrides == red[7L] &&
            same.creates.isEmpty() && same.destroys.isEmpty() &&
            changed.destroys == listOf(7L) && changed.creates.size == 1 &&
            changed.creates[0].overrides == blue[7L] &&
            cleared.destroys == listOf(7L) && cleared.creates.size == 1 &&
            cleared.creates[0].overrides.isEmpty()
    }
    check("session snapshot carries the store overrides") {
        val session = ViewerSession(
            "First Last", "00000000-0000-0000-0000-000000000001",
        )
        session.store.putForTest(prim())
        val before = session.snapshot()
        session.store.applyOverride(
            OverridePayload(
                7,
                listOf(0 to MaterialOverride(baseColor = floatArrayOf(1f, 0f, 0f, 1f))),
            ),
        )
        val after = session.snapshot()
        before != null && before.overrides.isEmpty() &&
            after != null && after.overrides[7L]?.get(0)?.baseColor
                ?.contentEquals(floatArrayOf(1f, 0f, 0f, 1f)) == true &&
            after.version > before.version
    }
}
