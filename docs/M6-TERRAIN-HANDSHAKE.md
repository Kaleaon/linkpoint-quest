# M6 step 396 — RegionHandshake terrain fields

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 395 drew the ground with the trunk's no-info
composition fallback and unbound detail textures,
because the shell never read the RegionHandshake
terrain fields. The survey found nothing to
invent:

- The vendored trunk decoder already reads the
  whole terrain block (`Messages.parse`,
  `Msg.RegionHandshake`): billable factor, cache
  id, four terrain base textures (skipped), four
  detail texture ids, then start heights and
  height ranges at the SW, SE, NW, NE corners
  (message order 00, 01, 10, 11). A short message
  leaves the detail list empty and both arrays
  null. `Incoming.RegionHandshake` already
  carries all three fields; the shell simply
  dropped them.
- linkpoint-base already pins the conversion
  (`ViewerSession` RegionHandshake arm): a
  `TerrainInfo` exists only when both arrays
  arrived and exactly four detail ids did, else
  null. Its `RegionInfo` also pins the grid
  derivation from the region handle (each packed
  metre half divided by 256).
- The trunk renderer (`TerrainRenderer.update` /
  `updateDetail`, android-seed snapshot) pins the
  consumption: composition from
  `TerrainComposition.Params(startHeights,
  heightRanges, gridX*256, gridY*256)`, detail
  layers bound from `GpuTextures` as they
  download, the zero UUID skipped, fallback
  colour per unbound layer. Its `updateDetail`
  binds once and never unbinds, though — a
  crossing would keep the old region's layers,
  and an evicted/promoted texture would leave
  the instance sampling a destroyed handle. The
  quest prim feed (step 390) already solved both
  by reconciling per frame plus a destroy
  callback; the detail binding follows that
  shape instead.

## What landed

- Pure `TerrainHandshake.kt` (quest/session):
  `terrainInfoFromHandshake` (base's guard, plus
  the array-size half spelled out so a hand-built
  message cannot hand composition a short array;
  copies, never aliases), `terrainDetailIds`
  (four slots, zero id → null slot, never fetched
  or bound), `regionGridX/Y` (the core model's
  derivation).
- `ViewerSession` holds `terrainInfo` +
  `terrainGridX/Y` per region:
  `applyTerrainHandshake` lands them when the
  region is entered (movement complete — patches
  may already have drawn under the fallback, see
  below), a no-block handshake lands null info
  with real grid coordinates, and `clearWorld` /
  `disconnect` drop all three so one region's
  detail textures never colour another's ground.
  Apply after disconnect is refused.
- Shell `RegionInfo` carries `terrain` plus
  derived `gridX/gridY`; `RegionConnect` builds
  both from the stored handshake at movement
  complete and lands them in the session.
- Composition lights up through the step-395
  seam unchanged (`TerrainFrame` now carries
  heightfield + info + grid in one per-frame
  read). `terrainCompositionKey` +
  `terrainRebuildDue(compositionChanged)` rebuild
  at once when the info lands after patches drew
  under the fallback — past the same-version and
  throttle rules; equal content rebuilds nothing.
- Detail binding in `TerrainDraw`: reconciled
  every frame through the scene's `GpuTextures`
  (asking marks a layer used, so the LRU never
  evicts the ground's own textures; a crossing's
  new ids rebind; an evicted layer unbinds to its
  fallback and re-fetches), `uDetailUse` naming
  which layers are real, and
  `onTextureDestroyed` wired into the scene's
  destroy callback so promotion/eviction rebinds
  ahead of the destroy. Binding reconciles even
  with no ground drawn, so layers download while
  patches stream and a crossing unbinds the old
  region's layers the frame the ground clears.
  No GetTexture cap yet → fallback colours, never
  a failure. Scene counter:
  `terrainBoundDetailCount`.
- No trunk change, no SEAM entry owed: every
  protocol field, guard, derivation, and material
  parameter consumed here already existed in the
  vendored trunk / base.
- Harness section 450
  (tools/ProbeHarnessTerrainHandshake.kt), 12
  checks: conversion whole + copied, short and
  partial blocks yield null, a wire body built
  with the vendored writer decodes into info,
  session land/clear/disconnect, no-block lands
  null with real grid, grid derivation +
  `RegionInfo` carriage, detail-id slots,
  composition key equality/change, rebuild-at-once
  on composition landing, session info composing
  non-fallback through the plan seam.

## Still owed

First run on a Quest. Next terrain chunk: water
plane (the handshake water height already stands
in `RegionInfo` / the environment sample). PBR
shader chunk (MASK cutoff/slots/UV) and media
playback remain recorded gaps. Asset Blacklist
only if Joe wants it.

## Landing

Step landed Dec 15, 2026: remote
cabd5c94cad457e3fb74921c3cc954e9e4770fbe, tree
1d819bf6395a815bfb3f85e72bb59d656bd1deaf verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: run 1 exit 0, "M2 verify OK", harness
section 450 (12 checks), 5371 total.
No trunk change, no SEAM entry owed.
UNVERIFIED-ON-DEVICE.
