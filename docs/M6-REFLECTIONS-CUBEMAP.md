# M6 step 403 — reflections cubemap

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 400–402 lit prim faces through the scene
sun + an `IndirectLight` carrying irradiance SH
only, so metallic faces reflected the sky's
irradiance, not a mirrored sky. The reflections
cubemap was the recorded next chunk.

Survey found it genuinely workable in one step.
The trunk piece is whole at trunk main
`b985a099`: `DynamicCubemap` (pure Kotlin,
GGX-prefiltered cubemap rendered from the same
analytic sky `DynamicSH.skyRadiance` evaluates,
64px faces, 7 mip levels, R11F_G11F_B10F packed
words), `ReflectionsManager` (async generation
on a worker thread, fingerprint-gated, format
checked, stale results dropped) and
`IndirectLightManager` (the cubemap attaches
through `Builder.reflections` at build time —
no post-hoc attach — so a new texture forces an
indirect-light rebuild even when the SH
fingerprint stands). `DynamicCubemap` depends
only on `DynamicSH.skyRadiance`/`srgbToLinear`,
both already in this shell's vendored
`DynamicSH`, so it vendors byte-identical
against the older env closure. The one input
the shell dropped was the sample's sky/state —
`WorldEnvironment.fromSample` now carries them
on `IblEnvironment`, the same shape as the
water (397), sky (398) and SH (400) fields.

Two deliberate differences from the trunk, not
faked:

- **No cubemap skybox.** The trunk installs the
  cubemap as the scene skybox too; here the sky
  dome (step 398) already draws the sky, so a
  cubemap skybox under it would double-draw.
  Reflections only; the flat skybox colour
  stands behind the dome.
- **Upload shape.** This shell's Filament
  (1.81) has no `Texture.uploadImage`; levels
  upload through `setImage` with one contiguous
  6-face slab per mip level (depth 6), the same
  packing the trunk submits. No pooled staging
  buffers (the trunk's `NativeBufferPool` slab
  reuse is a later optimisation); each rebuild
  packs fresh direct buffers, at most once per
  fingerprint move.

The #758 lesson is pinned, not just noted: the
flat viewer's shipped crash (Dec 14, 2026) was
a reflections cubemap built without UPLOADABLE
usage — SIGABRT "Texture is not uploadable".
The trunk builder now uses `Usage.DEFAULT`
(UPLOADABLE | SAMPLEABLE); the pure plan
carries that value whole, the scene passes it
to the builder, and the harness asserts the
UPLOADABLE bit.

One build note: the vendored file uses unnamed
local variables (`val _ = …`), still experimental
at Kotlin 2.4, so both the Gradle compiler
options and the verify script enable
`-XXLanguage:+UnnamedLocalVariables` rather
than diverging the byte-identical vendor.

What still does not land: local reflection
probes (the trunk's probe cubemaps + ambiance
attenuation), the spot projector and the amblit
additive. An unsupported R11F_G11F_B10F format
leaves the irradiance-only light standing.

## What landed

- Vendored byte-identical from trunk main
  `b985a099`: `core/env/DynamicCubemap.kt`
  (blob `4a9e98f8…`), SEAM pin harness-asserted.
- `IblEnvironment` carries the sample `sky` +
  `state` (outside `contentEquals` — the SH +
  intensity fingerprint is the change gate, as
  in the trunk).
- Pure `ReflectionsPlan.kt`: the trunk
  fingerprint gate (`DynamicSH.fingerprint`
  over SH + intensity), trunk shape (64/7/6,
  per-level sizes/bytes), usage DEFAULT with
  UPLOADABLE pinned, refusals for hand-built /
  malformed input, and the installed/in-flight
  regeneration gate.
- `SyncedWorldScene`: generation dispatched to
  a daemon worker on fingerprint move (format
  checked once), install polled at the head of
  `update` (stale generations dropped, every
  level uploaded, old texture retired only
  after the indirect light rebuilds around the
  new one), `reflectionsRebuilds` /
  `reflectionsInstalled` counters, teardown
  with the indirect light (no environment, no
  cubemap; worker shut down on destroy).

Harness section 457
(`tools/ProbeHarnessReflectionsCubemap.kt`),
7 checks.

## Landing

Step landed Dec 16, 2026: remote
c5b512e40048f33d95e6bc8d26c21d5edc8d33ff, tree
da1a224dbeae01614cbdc96b9acd050b2a84c064 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: run 1 failed in the harness compile on
the vendored file's unnamed local variables
(fixed by the compiler flag above, vendor kept
byte-identical); run 2 exit 0, "M2 verify OK",
5440 total. UNVERIFIED-ON-DEVICE.
