# M6 step 391 — texture-alpha blend switch

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Step 390 fed each drawn prim face its resolved
texture, and recorded the gap plainly: "a texture
with alpha does not switch its face to the blend
material" — so a foliage or window texture on a
full-alpha face drew opaque, alpha ignored. The
metadata the switch needs already existed, no
trunk change required: `TextureData` scans decoded
pixels for any non-opaque alpha (`hasAlpha`), and
the trunk `GpuTextures` carries it on every
uploaded `GpuTexture` beside the Filament texture.
Nothing in this shell read it.

Two provenance traps shaped the decision:

- A face with a GLTF material (override or arrived
  base asset) follows its alpha mode, per the
  trunk resolve step 388 already honours: OPAQUE
  ignores texture alpha, MASK is a cutoff discard
  (still the PBR shader chunk's), BLEND already
  blends. Letting texture alpha blend those faces
  would override the material author's choice.
  Only the legacy TextureEntry path — no override,
  no arrived base — lets the texture decide, which
  is the classic diffuse-alpha rule. A face whose
  base asset is still pending resolves legacy
  today, so its TE texture alpha blends until the
  asset lands and the step-389 signature fold
  rebuilds it material-governed.
- Media textures register with a hardcoded
  `hasAlpha = true` (`GpuTextures.createMediaTexture`),
  so the flag carries no information for a media
  face; media never switches on it. Media alpha
  semantics belong to the playback chunk.

Blend itself is material-level (`prim` vs
`prim_blend` in `WorldMaterials`), so switching
means replacing the face's caller-owned instance
on its renderable primitive — Filament 1.81's
`RenderableManager.setMaterialInstanceAt`, checked
against the vendored jar — not flipping a
parameter.

## What landed

- Pure `primFaceBlend` in `PrimTextureFeed.kt`:
  the appearance's own blend choice (colour alpha
  or material BLEND) always stands; on top of it,
  a bound asset texture with alpha blends the face
  only where the resolver allows it. Unbound
  (downloading, evicted to the white fallback)
  answers the appearance choice alone, so eviction
  switches back and re-arrival switches again.
- `ResolvedFace.textureAlphaBlends` carries the
  allowance: true on the legacy path, false for
  null appearances and every material-resolved
  face.
- `SyncedWorldScene`: the prim-face binding now
  carries the entity + primitive, the appearance,
  the base blend choice, the allowance, the current
  blend state, and the bound texture's last-known
  alpha presence. `buildDrawn` blends a resident
  alpha texture from the first frame. The per-frame
  rebind pass reconciles blend from the available
  texture every frame — arrival, preview-to-full
  promotion revising alpha presence, eviction —
  and `applyPrimFaceState` swaps the instance on
  the primitive when the decision moves (fresh
  instance configured whole, old destroyed only
  after the swap) or rebinds the sampler in place
  when it does not. The destroy callback reverts
  to the appearance choice on eviction; on
  promotion it keeps the old texture's alpha
  presence (the callback carries none for the
  replacement, same asset) and the next rebind
  pass reconciles from the uploaded texture.
  `primTextureAlphaBlendFaces` counts faces
  blending on texture alpha beyond their
  appearance choice.
- Relight and destroy already walked
  `binding.material`, so swapped instances stay
  lit and die with their object.

Recorded gaps, not faked: attachment and baked
avatar faces still blend by colour alone (their
precedent step 390 noted; this step is the prim
gap); MASK discard, PBR slots and UV transform
still need the PBR shader chunk; media playback
registration still owed. Alpha presence is
any-non-opaque-pixel, so a texture with a single
translucent pixel blends whole — the same
granularity `TextureData` has always reported.

No trunk change, no SEAM entry owed. Harness
section 445 (`tools/ProbeHarnessTextureAlphaBlend.kt`),
12 checks.

## Landing

Step landed Dec 15, 2026: remote
14473a35eb4b1bef7a9b9a2a68e315024286d18d, tree
3499fb222798e3fd3840d55a589a0cab751fda1e verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify run 1 exit 0, "M2 verify OK", harness
section 445 (12 checks, all PASS), 5303 total;
Android compile and native host suites green in
the same run.
No vendored-trunk change, no SEAM entry owed.
UNVERIFIED-ON-DEVICE.
