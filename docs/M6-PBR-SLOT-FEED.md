# M6 step 401 — PBR slot texture feed

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 400 drew material faces through the trunk
lit materials, but the normal /
metallic-roughness / emissive samplers bound
white with their use-flags at 0 — the factors
alone, so a material's normal detail, roughness
variation and emissive map never showed. The
resolved material already carried everything the
feed needs: steps 388+389 resolve the slot
texture ids and per-slot KHR transforms whole
(`ResolvedPbr.textures` / `.transforms`), the
step-400 plan carried the ids, and the base
texture already feeds through `GpuTextures`
(step 390) with resident-at-build,
arrival/promotion/eviction rebind in place, and
a destroy callback that unbinds ahead of a
texture's death. The slot feed is that same
shape three more times — genuinely workable in
one step, no new vendor, no new constants.

What still does not land, and is not faked:
normal scale and occlusion strength stay at
their glTF defaults of 1 (the vendored
`ResolvedPbr` has no such fields), emissive
strength likewise, and the reflections cubemap
remains its own chunk — metallic faces still
reflect the sky's irradiance, not a mirrored
scene. Legacy faces stay unlit (the step-400
recorded divergence); the legacy-lit switch is
still its own chunk.

## What landed

- Pure `PbrSlotFeed.kt`: `PbrSlot` (NORMAL /
  METALLIC_ROUGHNESS / EMISSIVE),
  `PbrSlotBinding`, and `pbrSlotBindings(plan)` —
  the feedable slots in slot order, refusing the
  null / blank-white ids (the shader's white
  fallback IS that texture, the step-390 rule).
  Slot ids are always asset ids — media never
  supplies a slot — so there is no media
  provenance case.
- `PbrLitPlan` carries the per-slot KHR
  transforms (`normalKhr` /
  `metallicRoughnessKhr` / `emissiveKhr`,
  identity where the material supplies none),
  read from `ResolvedPbr.transforms` in
  `planPbrLit`.
- `WorldMaterials.bindLitSlot`: the sampler +
  use-flag contract per slot (`uNormalMap` /
  `uUseNormalMap`, `uMetallicRoughnessMap` /
  `uUseMetallicRoughnessMap`, `uEmissiveMap` /
  `uUseEmissiveMap`) — white with the use-flag
  at 0 while a slot downloads or after it
  evicts, the factor alone standing.
  `unsharedLitFace` sets each slot's KHR
  transform whole from the plan and binds the
  resident slot textures it is handed.
- `SyncedWorldScene`: a lit face's binding
  carries its feedable slots and the texture
  bound on each; resident slots bind at build
  (`peekResident`, never `get`, for the same
  reason as the base), the per-frame rebind pass
  feeds each slot through `GpuTextures.get`
  under the same identity rule as the base
  (asking every frame marks it used, so the LRU
  never evicts what is drawn), the destroy
  callback rebinds a slot ahead of its texture's
  death (promotion hands the replacement,
  eviction falls back to white + factor), and
  `pbrSlotTexturesBound` counts the slot
  samplers sampling a real texture.

Harness section 455
(`tools/ProbeHarnessPbrSlotFeed.kt`), 5 checks.

## Landing

Step landed Dec 16, 2026: remote
a9bc47b7213b9eb4d6cb4497b2bc793ca9ea3060, tree
7b6f2e861b57fbf9c415d22c2e86a09467442a4a verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: run 1 exit 0, "M2 verify OK", 5426 total.
UNVERIFIED-ON-DEVICE.
