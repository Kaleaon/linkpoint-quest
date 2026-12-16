package app.linkpoint.quest.render

import app.linkpoint.core.model.TerrainInfo
import app.linkpoint.core.scene.MeshFace
import app.linkpoint.core.terrain.Heightmap
import app.linkpoint.core.terrain.TerrainComposition
import app.linkpoint.quest.session.TerrainHeightfield
import kotlin.math.sqrt

/**
 * Terrain mesh planning (M6 step 395 —
 * docs/M6-TERRAIN-RENDER.md): the pure half of the
 * terrain draw, split from the Filament upload
 * ([TerrainDraw]) so the harness can check it.
 *
 * Geometry follows the trunk's `TerrainRenderer`
 * (android-seed snapshot, viewer/world/Terrain.kt):
 * one vertex per height sample at (i, j, height) in
 * region metres, normals from height differences,
 * uv = sample / 255, counter-clockwise quads seen
 * from above. One honest difference from the trunk:
 * the trunk uploads the whole 256x256 grid even
 * while patches are still arriving, so unarrived
 * ground draws flat at height 0 — invented terrain.
 * Here a vertex exists only where its patch arrived
 * and a quad only where all four corners arrived,
 * so incomplete terrain draws with holes, never as
 * a finished plain. [TerrainMeshPlan.completeTerrain]
 * carries the heightfield's own completeness (full
 * grid AND whole stream, step 394) — a full grid
 * from an overflowed or damaged stream plans a full
 * mesh but still does not claim complete terrain.
 *
 * Colour composition is the vendored trunk
 * [TerrainComposition]. With no [TerrainInfo] — the
 * shell does not read the RegionHandshake terrain
 * detail/start-height fields yet — the composition
 * is the trunk's own no-info fallback (flat 1.5,
 * the middle layers' fallback colours), not
 * invented start heights. When the handshake fields
 * land, [planTerrainMesh] takes the real info and
 * grid coordinates unchanged.
 *
 * UNVERIFIED-ON-DEVICE until a real Quest runs it.
 */
class TerrainMeshPlan(
    /** The mesh, region space (x east, y north, z up). */
    val face: MeshFace,
    /** Patches the plan was built from, 1..256. */
    val patchCount: Int,
    /** Heightfield completeness at plan time (step 394 rule). */
    val completeTerrain: Boolean,
    /** Quads emitted (two triangles each); holes where patches are missing. */
    val quadCount: Int,
    /** Composition bytes, one per sample, row = y (trunk texture layout). */
    val compositionBytes: ByteArray,
    /** True when [compositionBytes] is the no-info fallback, not region data. */
    val compositionIsFallback: Boolean,
)

/**
 * Plan the terrain mesh for [heightfield], or null
 * when no patch has arrived (nothing honest to draw).
 * [info] is the RegionHandshake terrain parameters
 * when the region sent them (null on a short
 * handshake); [gridX] / [gridY] are the region's
 * grid coordinates, used only to offset the
 * composition noise.
 */
fun planTerrainMesh(
    heightfield: TerrainHeightfield,
    info: TerrainInfo?,
    gridX: Int,
    gridY: Int,
): TerrainMeshPlan? {
    val h = heightfield.heightmap
    if (h.patchCount == 0) return null
    val n = Heightmap.SIZE
    val heights = h.heights.copyOf()

    fun present(i: Int, j: Int): Boolean = h.has(i / 16, j / 16)

    // Compact vertex set: only samples whose patch arrived.
    val indexOf = IntArray(n * n) { -1 }
    var vertexCount = 0
    for (j in 0 until n) for (i in 0 until n) {
        if (present(i, j)) indexOf[j * n + i] = vertexCount++
    }
    val pos = FloatArray(vertexCount * 3)
    val nrm = FloatArray(vertexCount * 3)
    val uv = FloatArray(vertexCount * 2)
    for (j in 0 until n) for (i in 0 until n) {
        val k = indexOf[j * n + i]
        if (k < 0) continue
        pos[k * 3] = i.toFloat()
        pos[k * 3 + 1] = j.toFloat()
        pos[k * 3 + 2] = heights[j * n + i]
        // Gradient from arrived neighbours only: a missing
        // neighbour contributes nothing, never height 0.
        val here = heights[j * n + i]
        val dx = when {
            i > 0 && i < n - 1 && present(i - 1, j) && present(i + 1, j) ->
                (heights[j * n + i + 1] - heights[j * n + i - 1]) / 2f
            i < n - 1 && present(i + 1, j) -> heights[j * n + i + 1] - here
            i > 0 && present(i - 1, j) -> here - heights[j * n + i - 1]
            else -> 0f
        }
        val dy = when {
            j > 0 && j < n - 1 && present(i, j - 1) && present(i, j + 1) ->
                (heights[(j + 1) * n + i] - heights[(j - 1) * n + i]) / 2f
            j < n - 1 && present(i, j + 1) -> heights[(j + 1) * n + i] - here
            j > 0 && present(i, j - 1) -> here - heights[(j - 1) * n + i]
            else -> 0f
        }
        val len = sqrt(dx * dx + dy * dy + 1f)
        nrm[k * 3] = -dx / len
        nrm[k * 3 + 1] = -dy / len
        nrm[k * 3 + 2] = 1f / len
        uv[k * 2] = i / (n - 1f)
        uv[k * 2 + 1] = j / (n - 1f)
    }

    var quadCount = 0
    for (j in 0 until n - 1) for (i in 0 until n - 1) {
        if (present(i, j) && present(i + 1, j) &&
            present(i, j + 1) && present(i + 1, j + 1)
        ) quadCount++
    }
    val idx = IntArray(quadCount * 6)
    var t = 0
    for (j in 0 until n - 1) for (i in 0 until n - 1) {
        val a = indexOf[j * n + i]
        val b = indexOf[j * n + i + 1]
        val c = indexOf[(j + 1) * n + i]
        val d = indexOf[(j + 1) * n + i + 1]
        if (a < 0 || b < 0 || c < 0 || d < 0) continue
        // Counter-clockwise seen from above, as the trunk.
        idx[t++] = a; idx[t++] = b; idx[t++] = d
        idx[t++] = a; idx[t++] = d; idx[t++] = c
    }

    val values = if (info != null) {
        TerrainComposition.compose(
            heights, n,
            TerrainComposition.Params(
                info.startHeights, info.heightRanges,
                gridX * 256.0, gridY * 256.0,
            ),
        )
    } else {
        // The trunk's no-info fallback, verbatim.
        FloatArray(n * n) { 1.5f }
    }
    return TerrainMeshPlan(
        face = MeshFace(0, pos, nrm, uv, idx),
        patchCount = h.patchCount,
        completeTerrain = heightfield.isCompleteTerrain,
        quadCount = quadCount,
        compositionBytes = TerrainComposition.toBytes(values),
        compositionIsFallback = info == null,
    )
}

/**
 * Whether the drawn terrain should rebuild now: the
 * trunk's rule (version changed, at most about once
 * a second while patches stream in, immediately once
 * the grid is whole) over the heightfield's version.
 * An empty heightfield never rebuilds — the draw
 * removes itself instead.
 */
fun terrainRebuildDue(
    shownVersion: Int,
    heightfield: TerrainHeightfield,
    lastBuildNanos: Long,
    nowNanos: Long,
    compositionChanged: Boolean = false,
): Boolean {
    val h = heightfield.heightmap
    if (h.patchCount == 0) return false
    // The handshake info can land after patches
    // already drew under the fallback (step 396):
    // a composition change rebuilds at once, past
    // both the same-version and throttle rules —
    // the mesh is the same, its colours are not.
    if (compositionChanged) return true
    if (h.version == shownVersion) return false
    if (nowNanos - lastBuildNanos < 1_000_000_000L && !h.isComplete) {
        return false
    }
    return true
}

/**
 * One frame's terrain inputs (M6 step 396): the
 * session heightfield plus the entered region's
 * handshake [TerrainInfo] and grid coordinates,
 * read together once per frame so the draw never
 * mixes one region's patches with another's
 * detail textures. A null [heightfield] (no
 * session) removes the ground whole.
 */
class TerrainFrame(
    val heightfield: TerrainHeightfield?,
    val info: TerrainInfo?,
    val gridX: Int,
    val gridY: Int,
)

/**
 * What the composition texture was built from, as
 * a comparable value: the detail ids, corner
 * start heights / height ranges, and grid
 * coordinates — or null for the no-info fallback.
 * Equal content keys equal even across distinct
 * [TerrainInfo] instances, so a re-landed
 * handshake with the same values rebuilds
 * nothing; any real change rebuilds (step 396).
 */
fun terrainCompositionKey(
    info: TerrainInfo?,
    gridX: Int,
    gridY: Int,
): List<Any?>? = info?.let {
    listOf<Any?>(
        it.detailTextureIds.toList(),
        it.startHeights.toList(),
        it.heightRanges.toList(),
        gridX, gridY,
    )
}
