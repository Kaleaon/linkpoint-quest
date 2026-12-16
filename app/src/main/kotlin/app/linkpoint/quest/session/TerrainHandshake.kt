package app.linkpoint.quest.session

import app.linkpoint.core.model.TerrainInfo
import app.linkpoint.core.net.Incoming
import app.linkpoint.core.scene.FaceAppearance
import java.util.UUID

/**
 * RegionHandshake terrain fields into a real
 * [TerrainInfo] (M6 step 396 —
 * docs/M6-TERRAIN-HANDSHAKE.md): the pure half.
 *
 * Nothing here is re-derived. The vendored trunk
 * decoder (`Messages.parse`, Msg.RegionHandshake)
 * already reads the terrain block — four detail
 * texture ids, then start heights and height
 * ranges at the SW, SE, NW, NE corners (message
 * order 00, 01, 10, 11) — and leaves them empty /
 * null on a short message. The conversion guard
 * is linkpoint-base's own (`ViewerSession`
 * RegionHandshake arm): a [TerrainInfo] exists
 * only when both arrays arrived and exactly four
 * detail ids did. The array-size half is spelled
 * out here too, so a hand-built message cannot
 * hand the composition or the detail binding a
 * short array to index past. A short or partial
 * block yields null — the trunk's no-info
 * composition fallback stands, never invented
 * start heights.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
fun terrainInfoFromHandshake(
    message: Incoming.RegionHandshake,
): TerrainInfo? {
    val starts = message.terrainStartHeights ?: return null
    val ranges = message.terrainHeightRanges ?: return null
    if (message.terrainDetail.size != 4) return null
    if (starts.size != 4 || ranges.size != 4) return null
    // Copies: the session keeps these across frames,
    // so they must not alias the message's arrays.
    return TerrainInfo(
        message.terrainDetail.toList(),
        starts.copyOf(),
        ranges.copyOf(),
    )
}

/**
 * The detail texture ids worth fetching, lowest
 * layer first: exactly four slots, a null slot
 * where the region named no texture (the zero
 * UUID, the trunk renderer's own skip rule) or
 * where there is no [TerrainInfo] at all. A null
 * slot keeps its fallback colour — it is never
 * fetched and never bound.
 */
fun terrainDetailIds(info: TerrainInfo?): List<UUID?> =
    List(4) { i ->
        info?.detailTextureIds?.getOrNull(i)
            ?.takeUnless { it == FaceAppearance.NULL_ID }
    }

/**
 * Region grid coordinates from the region handle,
 * the core model's own derivation
 * (`core/model/Models.kt` RegionInfo.gridX/gridY):
 * the handle packs the region's south-west corner
 * in metres, so each half divided by the 256 m
 * region size is the grid index the composition
 * noise is offset by.
 */
fun regionGridX(regionHandle: Long): Int =
    ((regionHandle ushr 32) / 256).toInt()

fun regionGridY(regionHandle: Long): Int =
    ((regionHandle and 0xFFFFFFFFL) / 256).toInt()
