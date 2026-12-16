package app.linkpoint.quest.tools

import app.linkpoint.core.model.TerrainInfo
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.net.Messages
import app.linkpoint.core.net.Msg
import app.linkpoint.core.net.WireWriter
import app.linkpoint.core.terrain.BitWriter
import app.linkpoint.core.terrain.TerrainDecoder
import app.linkpoint.quest.render.planTerrainMesh
import app.linkpoint.quest.render.terrainCompositionKey
import app.linkpoint.quest.render.terrainRebuildDue
import app.linkpoint.quest.session.RegionInfo
import app.linkpoint.quest.session.ViewerSession
import app.linkpoint.quest.session.regionGridX
import app.linkpoint.quest.session.regionGridY
import app.linkpoint.quest.session.terrainDetailIds
import app.linkpoint.quest.session.terrainInfoFromHandshake
import java.util.UUID

/**
 * ProbeHarness section 450 (M6 step 396) lives in
 * its own file, like sections 332-449.
 * UNVERIFIED-ON-DEVICE.
 *
 * RegionHandshake terrain detail/start-height
 * fields into a real TerrainInfo: the vendored
 * decoder already reads the block, the conversion
 * guard is linkpoint-base's, the session holds it
 * per-region, composition + detail binding light
 * up through the step-395 seam. Docs:
 * docs/M6-TERRAIN-HANDSHAKE.md.
 */
internal fun terrainHandshakeChecks() {
    fun session() =
        ViewerSession("First Last", "00000000-0000-0000-0000-000000000001")
    val detail = List(4) { UUID(0L, (it + 1).toLong()) }
    val starts = floatArrayOf(10f, 11f, 12f, 13f)
    val ranges = floatArrayOf(40f, 41f, 42f, 43f)
    fun handshake(
        d: List<UUID> = detail,
        s: FloatArray? = starts,
        r: FloatArray? = ranges,
    ) = Incoming.RegionHandshake(
        "Test Region", 0, 0L, 20f, null, d, s, r,
    )

    // --- 450. M6, terrain handshake, step 396
    // (docs/M6-TERRAIN-HANDSHAKE.md).
    check("full handshake converts whole, copied not aliased") {
        val mutableDetail = detail.toMutableList()
        val mutableStarts = starts.copyOf()
        val info = terrainInfoFromHandshake(
            handshake(mutableDetail, mutableStarts, ranges),
        )!!
        mutableDetail[0] = UUID(9L, 9L)
        mutableStarts[0] = 99f
        info.detailTextureIds == detail &&
            info.startHeights.contentEquals(starts) &&
            info.heightRanges.contentEquals(ranges)
    }
    check("short handshake (no terrain block) yields no info") {
        terrainInfoFromHandshake(
            Incoming.RegionHandshake("R", 0, 0L, 20f, null),
        ) == null
    }
    check("partial terrain block yields no info, never padded") {
        terrainInfoFromHandshake(handshake(detail.take(3))) == null &&
            terrainInfoFromHandshake(
                handshake(s = floatArrayOf(1f, 2f, 3f)),
            ) == null &&
            terrainInfoFromHandshake(handshake(r = null)) == null &&
            terrainInfoFromHandshake(handshake(s = null)) == null
    }
    check("wire body with terrain block decodes into info") {
        // The decoder's field order, built with the
        // vendored writer: flags, access, name, sim
        // owner, estate flag, water, billable factor,
        // cache id, four base textures (unused), four
        // detail ids, four starts, four ranges.
        val w = WireWriter().u32(0).u8(0).str1("Test Region")
            .uuid(UUID(3L, 3L)).bool(false).f32(20f)
            .f32(1f).uuid(UUID(4L, 4L))
        repeat(4) { w.uuid(UUID(5L, 5L)) }
        detail.forEach { w.uuid(it) }
        starts.forEach { w.f32(it) }
        ranges.forEach { w.f32(it) }
        val parsed = Messages.parse(Msg.RegionHandshake, w.toByteArray())
        val info = (parsed as? Incoming.RegionHandshake)
            ?.let { terrainInfoFromHandshake(it) }
        info != null && info.detailTextureIds == detail &&
            info.startHeights.contentEquals(starts) &&
            info.heightRanges.contentEquals(ranges)
    }
    check("session lands info + grid, clearWorld drops both") {
        val s = session()
        val handle = (1000L * 256 shl 32) or (1001L * 256)
        s.applyTerrainHandshake(handshake(), handle)
        val landed = s.terrainInfo?.detailTextureIds == detail &&
            s.terrainGridX == 1000 && s.terrainGridY == 1001
        s.clearWorld()
        landed && s.terrainInfo == null &&
            s.terrainGridX == 0 && s.terrainGridY == 0
    }
    check("no-block handshake lands null info with real grid") {
        val s = session()
        s.applyTerrainHandshake(handshake(), (7L * 256 shl 32) or (8L * 256))
        s.applyTerrainHandshake(
            Incoming.RegionHandshake("R", 0, 0L, 20f, null),
            (9L * 256 shl 32) or (10L * 256),
        )
        s.terrainInfo == null && s.terrainGridX == 9 && s.terrainGridY == 10
    }
    check("disconnect drops info; apply after disconnect refused") {
        val s = session()
        s.applyTerrainHandshake(handshake(), 256L shl 32)
        s.disconnect()
        val dropped = s.terrainInfo == null && s.terrainGridX == 0
        s.applyTerrainHandshake(handshake(), 256L shl 32)
        dropped && s.terrainInfo == null
    }
    check("grid derivation matches the core model; RegionInfo carries terrain") {
        val handle = (1000L * 256 shl 32) or (1001L * 256)
        val info = terrainInfoFromHandshake(handshake())
        val region = RegionInfo(
            "Test Region", 0, 20f, handle,
            floatArrayOf(128f, 128f, 30f), floatArrayOf(1f, 0f, 0f),
            terrain = info,
        )
        regionGridX(handle) == 1000 && regionGridY(handle) == 1001 &&
            region.gridX == 1000 && region.gridY == 1001 &&
            region.terrain === info &&
            RegionInfo(
                "R", 0, 20f, handle,
                floatArrayOf(0f, 0f, 0f), floatArrayOf(1f, 0f, 0f),
            ).terrain == null
    }
    check("detail ids: zero id is a null slot, no info is all null") {
        val withZero = TerrainInfo(
            listOf(detail[0], UUID(0L, 0L), detail[2], detail[3]),
            starts, ranges,
        )
        terrainDetailIds(withZero) ==
            listOf(detail[0], null, detail[2], detail[3]) &&
            terrainDetailIds(null) == listOf(null, null, null, null) &&
            terrainDetailIds(terrainInfoFromHandshake(handshake())) == detail
    }
    check("composition key: equal content equal, any change differs") {
        val a = terrainInfoFromHandshake(handshake())
        val b = terrainInfoFromHandshake(handshake())
        val moved = terrainInfoFromHandshake(
            handshake(s = floatArrayOf(10f, 11f, 12f, 14f)),
        )
        terrainCompositionKey(a, 1000, 1001) ==
            terrainCompositionKey(b, 1000, 1001) &&
            terrainCompositionKey(a, 1000, 1001) !=
            terrainCompositionKey(moved, 1000, 1001) &&
            terrainCompositionKey(a, 1000, 1001) !=
            terrainCompositionKey(a, 1001, 1001) &&
            terrainCompositionKey(null, 0, 0) == null &&
            terrainCompositionKey(null, 1000, 1001) !=
            terrainCompositionKey(a, 1000, 1001)
    }
    check("rebuild due at once when composition lands after patches") {
        val s = session()
        val w = BitWriter()
        w.bits(264, 16); w.bits(16, 8); w.bits(TerrainDecoder.LAYER_LAND, 8)
        w.bits(0x80, 8); w.float(20f); w.bits(2, 16); w.bits(0, 10)
        w.bits(2, 2); w.bits(97, 8)
        s.applyTerrainLayer(
            Incoming.TerrainLayer(TerrainDecoder.LAYER_LAND, w.toByteArray()),
            1L,
        )
        val hf = s.terrainHeightfield
        val v = hf.heightmap.version
        // Same version, inside the throttle: only a
        // composition change rebuilds.
        !terrainRebuildDue(v, hf, 5_000_000_000L, 5_100_000_000L) &&
            terrainRebuildDue(
                v, hf, 5_000_000_000L, 5_100_000_000L,
                compositionChanged = true,
            )
    }
    check("session info composes non-fallback through the plan seam") {
        val s = session()
        val w = BitWriter()
        w.bits(264, 16); w.bits(16, 8); w.bits(TerrainDecoder.LAYER_LAND, 8)
        w.bits(0x80, 8); w.float(20f); w.bits(2, 16); w.bits(0, 10)
        w.bits(2, 2); w.bits(97, 8)
        s.applyTerrainLayer(
            Incoming.TerrainLayer(TerrainDecoder.LAYER_LAND, w.toByteArray()),
            1L,
        )
        val handle = (1000L * 256 shl 32) or (1001L * 256)
        val before = planTerrainMesh(
            s.terrainHeightfield, s.terrainInfo,
            s.terrainGridX, s.terrainGridY,
        )!!
        s.applyTerrainHandshake(handshake(), handle)
        val after = planTerrainMesh(
            s.terrainHeightfield, s.terrainInfo,
            s.terrainGridX, s.terrainGridY,
        )!!
        before.compositionIsFallback && !after.compositionIsFallback &&
            !before.compositionBytes.contentEquals(after.compositionBytes)
    }
}
