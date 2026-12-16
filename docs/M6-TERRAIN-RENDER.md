# M6 step 395 — terrain mesh/render

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 394 decoded the retained LayerData stream
into the session heightfield and held
`TerrainComposition` for this chunk. The trunk
(android-seed snapshot, same provenance caveat as
step 394: single import commit `df950a1`, upstream
drift unverified) renders terrain in
`viewer/world/Terrain.kt` (`TerrainRenderer`):
256x256 grid mesh, central-difference normals,
composition texture from `TerrainComposition`,
four detail textures with fallback colours, the
compiled `terrain.filamat` material, rebuild on
heightmap version throttled to about once a second
while patches stream. Its closure is the trunk's
full `Materials` + `GpuTextures`; quest's
`WorldMaterials` is the deliberate prim subset, so
the renderer itself does not vendor — its
upload/parameter/throttle contract does.

Two honesty findings shaped the chunk:

- The trunk uploads the whole grid even while
  patches arrive, so unarrived ground draws flat at
  height 0 — invented terrain. The planner here
  emits a vertex only where its patch arrived and
  a quad only where all four corners arrived:
  incomplete terrain draws with holes.
- The shell still does not read the RegionHandshake
  terrain detail/start-height fields (its
  `RegionInfo` carries name/access/water/handle/
  position only; the trunk model's `TerrainInfo`
  is never populated here). No fields are invented:
  composition is the trunk's own no-info fallback
  (flat 1.5) and the detail textures stay unbound
  (`uDetailUse` 0, fallback colours) until the
  handshake chunk supplies real values. The draw
  already takes `TerrainInfo?` + grid coordinates,
  so that chunk is wiring, not rework.

## What landed

- Vendored byte-identical from the android-seed
  snapshot: `core/terrain/TerrainComposition.kt`
  (blob `558de230de7634d114ee1ace37b54b8670a77be1`)
  and `assets/materials/terrain.filamat` (blob
  `e72241a8572dceb22ad0078ce8275b0fa04ad0de`); pins
  in docs/SEAM.md, asserted by the harness.
  `WorldMaterials` loads the terrain material
  beside the prim pair and destroys it with them.
- Pure `TerrainMeshPlan.kt` (quest/render):
  compact vertices over arrived patches, quads over
  fully-arrived corners (counter-clockwise from
  above, as the trunk), normals from arrived
  neighbours only (a missing neighbour contributes
  nothing, never height 0), uv = sample/255,
  composition bytes via the vendored
  `TerrainComposition` (real compose when info is
  supplied, marked fallback when not), and
  `completeTerrain` carrying step 394's rule — a
  full grid from an overflowed/damaged stream plans
  a full mesh but never claims complete.
  `terrainRebuildDue` is the trunk throttle over
  the heightfield version.
- `TerrainDraw.kt` (quest/render): the Filament
  half — material instance with the trunk's
  parameter contract, composition R8 texture,
  `Geometry.upload`, entity swap on rebuild,
  `setLight` point-light placement as the trunk.
  Empty heightfield removes the entity whole.
- `SyncedWorldScene` owns the draw, reads the
  heightfield through a new `terrainProvider`
  (activity passes `viewerSession?.terrainHeightfield`)
  ahead of the snapshot check, so a crossing clear
  or disconnect removes the ground the same frame;
  scene counters expose drawn patch count and the
  completeness claim. Destroyed with the scene,
  before `materials.destroy()`.
- Harness section 449
  (tools/ProbeHarnessTerrainRender.kt), 12 checks:
  both SEAM blob pins, empty plans nothing, one
  patch = 256 vertices/225 quads/up normals,
  fallback composition marked + byte-exact,
  adjacent patches share seam quads, separated
  patches leave a hole, slope normals, full grid
  complete, full-grid-from-overflowed refusing
  completeness, handshake-info compose
  deterministic and non-fallback, rebuild throttle
  (version/interval/completeness/empty).

## Still owed

First run on a Quest. Next terrain chunks: read
the RegionHandshake terrain detail/start-height
fields into a real `TerrainInfo` (composition +
detail texture binding then light up through the
existing seam), water plane. PBR shader chunk
(MASK cutoff/slots/UV) and media playback remain
recorded gaps. Asset Blacklist only if Joe wants it.

## Landing

Step landed Dec 15, 2026: remote
8533bc5841b1f6ff8c511d40522b46d0a77d24e5, tree
64ba71186aab4e33b0e313552815a559a5783bed verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: run 1 exit 0, "M2 verify OK", harness
section 449 (12 checks), 5359 total.
Vendored-trunk change: SEAM entry added.
UNVERIFIED-ON-DEVICE.
