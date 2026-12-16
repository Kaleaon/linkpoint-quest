# M6 step 397 — water plane

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 396 named the water plane next: the
handshake water height already stood in
`RegionInfo` and the environment sample. The
survey found the whole trunk piece, nothing to
invent:

- The trunk (android-seed snapshot, same
  provenance caveat as steps 394-395: single
  import commit `df950a1`, upstream drift
  unverified) draws water in
  `EnvironmentRenderer.buildWater`/`update` over
  the compiled `water.filamat`: one quad centred
  (128, 128) reaching 1536 m each way at z = 0,
  the vertex stage lifting it to `uWaterHeight`,
  four-wave tables from the web renderer, the
  atmosphere block plus water fog/fresnel and
  the sun/moon light trio (surface ambient
  keeping the cloud-shadow raise) as material
  parameters, camera position, time, and pixel
  angle per update. Its closure is the trunk's
  full `Materials`; quest's `WorldMaterials` is
  the deliberate subset, so the renderer itself
  does not vendor — its geometry, tables, and
  parameter contract do, over the vendored
  material (the terrain step's shape).
- The height source is real: RegionConnect
  passes the RegionHandshake water height into
  the environment fetch (20 only as its
  pre-handshake default, the trunk's own), and
  `WorldEnvironment.fromSample` already carried
  it — but dropped every other sample field the
  water material needs. The sample itself is
  the region's EEP answer; no field is invented.
- Two trunk behaviours do not copy. The trunk
  builds its water entity at renderer init, so
  a plane stands at the default height before
  any region answers; here the entity exists
  only while a real environment stands. And its
  pixel angle is a flat 60-degree viewport
  guess; here it derives from the left eye's
  real projection and viewport height.

## What landed

- Vendored byte-identical from the android-seed
  snapshot: `assets/materials/water.filamat`
  (blob `de78fd313cf504a499878fa073f263988f11bbd5`);
  pin in docs/SEAM.md, asserted by the harness.
  `WorldMaterials` loads the water material
  beside the prim pair and terrain, destroys it
  with them.
- `WorldEnvironment` carries the sample's water
  fields whole (`WaterPlaneEnvironment`, filled
  by `fromSample` following the trunk update
  mapping; null on a hand-built environment).
  The sync's environment-change check compares
  them content-wise, so a water-only change
  relights and re-plans.
- Pure `WaterPlanePlan.kt` (quest/render): trunk
  quad constants and wave tables, the planner
  (no sample fields, non-finite height/camera/
  time, or a missing/non-positive pixel angle
  plan no water — never garbage to the shader),
  `waterPixelAngle` from the eye projection
  (`2*atan(1/projection[5]) / viewportHeight`,
  null when unanswerable), and the water clock
  (never negative across a predicted-time
  reset).
- `WaterDraw.kt` (quest/render): the Filament
  half — trunk quad upload, wave tables at
  init, every material parameter per frame,
  entity built on the first real environment
  and removed whole when none stands.
- `SyncedWorldScene` owns the draw: camera/time
  refresh every frame over the last applied
  environment, ahead of the sync-throttle
  return so waves never freeze between syncs; a
  null snapshot (disconnect / no session) clears
  the plane and the stored environment the same
  frame. Scene counters: `waterDrawn`,
  `waterDrawnHeight`. The renderer seam
  (`FilamentWorldScene.update`) now carries the
  left eye's pixel angle, computed at both call
  sites (copy and zero-copy) from the eye frame.
- Harness section 451
  (tools/ProbeHarnessWaterPlane.kt), 12 checks:
  SEAM blob pin, trunk quad/wave constants,
  fromSample carriage whole, surface-ambient
  raise, plan carriage with camera copied,
  no-sample-fields refusal, non-finite refusal,
  pixel-angle derivation and refusals, clock,
  sync noticing a water-only change and staying
  quiet when unchanged, content equality.

## Still owed

First run on a Quest. The environment sample
is still applied once per fetch, not resampled
as the day cycle turns (the trunk resamples at
1 Hz) — water waves animate, the sky/water
settings stand until the next fetch; that
resample is its own chunk. Sky dome (the other
half of the trunk EnvironmentRenderer), PBR
shader chunk (MASK cutoff/slots/UV), and media
playback remain recorded gaps. Asset Blacklist
only if Joe wants it.

## Landing

Step landed Dec 16, 2026: remote
017251723019bc4c0b2b0bf6f517bc7771064a35, tree
113e9fcdf18413acd696bd2997d7c57c31bbce89 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: exit 0, "M2 verify OK", harness
section 451 (12 checks), 5383 total.
UNVERIFIED-ON-DEVICE.
