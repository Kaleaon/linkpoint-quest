# M6 step 398 — sky dome

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 397 named the sky dome next: the water
plane's sibling in the same trunk renderer. The
survey found the whole trunk piece, nothing to
invent:

- The trunk (android-seed snapshot, same
  provenance caveat as steps 394-397: single
  import commit `df950a1`, upstream drift
  unverified) draws the sky in
  `EnvironmentRenderer.buildSky`/`update` over
  the compiled `sky.filamat`: a unit icosphere
  subdivided twice (162 vertices, 320 faces),
  triangles wound inward as seen from inside
  the dome, bounding box half-extent 1.0e6,
  priority 0, culling off, no shadows. The
  atmosphere block (blue horizon/density,
  ambient, sunlight, glow, light norm, haze,
  density multiplier, maxY, cloud shadow,
  sun-up, sun/moon glow) plus the sun/moon
  directions, disc radii (0.0095 × sun/moon
  scale), moon brightness, and moon-up flag are
  the material parameters. Its closure is the
  trunk's full `Materials`; quest's
  `WorldMaterials` is the deliberate subset, so
  the renderer itself does not vendor — its
  geometry and parameter contract do, over the
  vendored material (the water step's shape).
- The field source is real: the region
  environment sample already reaches
  `WorldEnvironment.fromSample`, which carried
  the water fields from step 397 but dropped
  the sky-only fields (sun/moon directions,
  disc scales, moon brightness/up). No field
  is invented; a hand-built environment without
  sample fields plans no dome.
- One trunk behaviour does not copy. The trunk
  builds its sky entity at renderer init, so a
  dome stands before any region answers; here
  the entity exists only while a real
  environment stands, removed whole on a null
  snapshot / disconnect. The flat skybox colour
  stays behind the dome as the clear colour,
  exactly as the trunk keeps its horizon colour
  for pixels the dome does not cover.

## What landed

- `sky.filamat` vendored byte-identical from
  the android-seed snapshot (blob
  `302249f68990ceb64b7b8a63ff79214a82686ff6`),
  SEAM pin harness-asserted;
  `WorldMaterials.sky` loads/destroys it.
- `WorldEnvironment.skyDome`
  (`SkyDomeEnvironment`) carried by
  `fromSample` following the trunk mapping
  whole; null on a hand-built environment. The
  sync change-check compares sky content, so a
  sky-only environment change is noticed.
- Pure `SkyDomePlan`: trunk constants,
  `planSkyDome` refusing no-sample/non-finite
  inputs, and `skyDomeGeometry` — the trunk
  icosphere whole, pure so the harness checks
  counts, unit radii, and inward winding.
- `SkyDraw`: trunk dome/parameter contract,
  built on the first real environment, removed
  whole when none stands. The scene updates it
  over the last applied environment beside the
  water plane, clears it with the water on a
  null snapshot, and counts `skyDomeDrawn`.
- Harness section 452
  (`tools/ProbeHarnessSkyDome.kt`), 12 checks.

## Still owed

- Environment resample: the sample is still
  applied once per fetch, not resampled at
  1 Hz as the trunk does, so the sun/moon do
  not move with the day cycle between fetches.
  That is the environment step's gap, recorded
  since step 397.
- First run on a Quest (everything here is
  UNVERIFIED-ON-DEVICE).

## Landing

Step landed Dec 16, 2026: remote
331b858ddc4c3fd8b064a6e4447bfb1600eb0699, tree
04d6d9fc93a8023ce7c9bac2a50696a0668da8cb verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: exit 0, "M2 verify OK", harness
section 452 (12 checks), 5395 total.
UNVERIFIED-ON-DEVICE.
