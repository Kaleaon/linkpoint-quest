# M6 step 400 — PBR lit material faces

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 388+389 resolved every prim face's GLTF
material whole (override → base asset →
sDefault) and step 390 fed the resolved
base-colour texture, but the drawn face still
went through the unlit prim subset: metallic,
roughness, emissive, the MASK alpha-cutoff
discard, the double-sided flag and the material
UV transform had no shader to land in, and MASK
read as opaque.

The trunk piece exists whole. At trunk main
`b985a09924d0083a095d4caf31195d0797f19661` the
lit path is `Materials.faceLit` /
`faceLitMasked` / `faceLitBlend` over the
compiled `prim_lit` / `prim_lit_mask` /
`prim_lit_blend` materials, the pure
`LitMaterial` selection rule, a directional sun
entity and an `IndirectLight` rebuilt from the
environment sample's irradiance SH
(`IndirectLightManager`). The android-seed
snapshot predates all of it (its `Materials.kt`
is the 83-line unlit loader), so this step
vendored from trunk main directly and records
that provenance in docs/SEAM.md. The sample
already computes everything the rig needs —
`EnvSample.shIrradiance` (the vendored
`DynamicSH`) was simply dropped by
`WorldEnvironment.fromSample`, the same shape as
the water (397) and sky (398) fields.

What the shell's resolved values cannot fill
yet, and is therefore not faked: the normal /
metallic-roughness / emissive slot textures
(the plan carries their ids; instances bind
white with use-flags at 0, the viewer's
always-bound fallback reduced to the factors),
the spot projector, the analytic amblit
additive, legacy specular, emissive strength
and normal/occlusion scale (the vendored
`ResolvedPbr` has no such fields; normal scale
and occlusion strength sit at their glTF
defaults of 1). The reflections cubemap is
likewise absent — the indirect light carries
irradiance only, so metallic faces reflect the
sky's irradiance, not a mirrored scene.

One deliberate divergence from the trunk: it
routes legacy faces with no material through
the lit path too (`LEGACY_PRIM_PBR`, matte
dielectric). This shell keeps legacy faces on
the unlit prim path exactly as they draw today
and lights only faces carrying a resolved
material, so nothing changes for the
unmaterialled world. The legacy-lit switch is
its own chunk, with its own on-device
calibration (it changes every prim's lighting
model at once).

## What landed

- Vendored byte-identical from trunk main
  `b985a099`: `prim_lit.filamat` (blob
  `e29d82be…`), `prim_lit_mask.filamat` (blob
  `2a4506dc…`), `prim_lit_blend.filamat` (blob
  `9ac7b9e0…`), SEAM pins harness-asserted.
- Pure `PbrLitPlan.kt`: the trunk `LitMaterial`
  variant rule (fullbright unlit; MASK masked
  regardless of TE alpha; BLEND transparent;
  OPAQUE opaque only when actually opaque, else
  blend), the lit colour as linearised TE colour
  × base-colour factor (alpha linear — the
  step-388 appearance colour already carries the
  factor in display space and must not be
  multiplied again), factors/emissive/cutoff/
  double-sided, the base-colour KHR transform
  only when the material supplied the sampled
  texture, slot ids for the feed chunk, and
  `minimumAlpha`. Plus `planSceneLight`: sun
  direction negated and normalised, trunk
  intensity 3.0, SH + IBL intensity, refusing
  hand-built/non-finite/degenerate input.
- `ResolvedFace` carries the resolved `pbr`, the
  raw TE colour, and whether the sampled texture
  is the material's BASE_COLOR slot.
- `WorldEnvironment` carries `IblEnvironment`
  (SH copy + `DynamicSH.iblIntensity` over the
  raw ambient, probe-weighted) from the sample;
  the sync change-check compares it, so a
  resampled sky (step 399) relights the rig.
- `WorldMaterials.unsharedLitFace`: the trunk
  `applyLitParams` subset this shell can fill,
  whole — every parameter the three materials
  declare is set, the unfilled ones at the
  trunk's no-projector / no-amblit / white-slot
  defaults; MASK threshold via
  `setMaskThreshold`, double-sided per instance.
- `SyncedWorldScene`: the sun entity built at
  init from the `Lighting` defaults (shadowless)
  and following each environment change; the
  `IndirectLight` rebuilt only when the SH
  fingerprint moves (intensity updates in
  place), removed whole when no environment
  stands; material faces build lit (owning their
  instance even with no texture feed), texture
  arrival/promotion/eviction rebinds the sampler
  in place (the variant never swaps on texture
  alpha), environment changes refresh the lit
  fog block instead of the unlit light trio, and
  `pbrLitFaces` counts the lit faces drawn.

Harness section 454
(`tools/ProbeHarnessPbrLit.kt`), 14 checks.

## Landing

Step landed Dec 16, 2026: remote
f5197da875931170574e7c3b7d85f0474f9c9c8e, tree
c26ff7eee7339a9e9b3c568f137d6b2c6b394700 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: run 1 SIGTERM in the Android compile
after all harness checks passed (section 454,
14 checks, all PASS); run 2 exit 0, "M2 verify
OK", 5421 total.
UNVERIFIED-ON-DEVICE.
