# M3 — Baked textures for the wearer's system body

Landed Dec 5, 2026 (UNVERIFIED-ON-DEVICE). The chunk the
avatar-mesh and mesh-draw chunks deferred: the wearer's
four server-side baked appearance textures (head / upper /
lower / eyes) now fetch over the region's GetTexture
capability and draw on the four system-body faces — the
placeholder skin tone is only the before-they-land state.
A ready mesh head still hides the system head face through
BoM auto-hide; the baked textures do not change that rule.

## What lands here

**Re-vendored, byte-identical from trunk main `b5d51ec9`**
(blob `f59feba20cf4b8898f5aa8a95008cb36ef751c75` — see
docs/SEAM.md):

- `viewer/world/GpuTextures.kt` — the trunk's texture
  upload: decoded `TextureData` → Filament `Texture`
  (RGBA8, full mip chain — level 0 flipped top-row-first
  for Filament's `flipUV`, GPU mipmaps generated, `Usage`
  `GEN_MIPMAPPABLE` when there is more than one level),
  bounded to eight uploads a frame (`MAX_UPLOADS_PER_FRAME`)
  plus a 4 MiB per-frame byte cap (`MAX_UPLOAD_BYTES_PER_FRAME`),
  GPU memory accounted by exact mip-chain bytes
  (`TextureEviction.gpuBytes`) with LRU eviction inside a
  configurable budget (`DEFAULT_BUDGET_BYTES`), a
  predictive preview mip shown while the full decode runs
  and promoted in place when it lands
  (`upgradedOnGpuCount`), and the media-texture registry
  (viewer-local ids, 30 s idle prune) the shell does not
  use yet. Its closure (`TextureData` /
  `TextureFetcher` / `TextureEviction` /
  `ObjectMediaPlayback`) was already vendored. The local
  `android-seed` copy predates all of this (no budget, no
  preview mips, no media registry) — it is not the pin.

**`BakedTextures`** (`quest/session`, shell-owned) — the
resolver: the four baked UUIDs per
`AvatarBodyMesh.FACE_TO_BAKED_SLOT` from the trunk's
official rule (`AvatarAppearanceResolver.bakedTextureFor`
— the baked slot from the `AvatarAppearance` state first,
then the avatar object's TextureEntry, then the classic
layer fallback for legacy simulators sending unbaked
wearables), requested through the vendored
`TextureFetcher` over GetTexture, counted pending /
failed (full-resolution decodes only — a preview mip
still counts as pending; the upload shows the preview
while the full decode runs). A slot resolving to
`IMG_INVISIBLE` hides the face (merged into the BoM
auto-hide set); a slot resolving to the blank white
texture keeps the placeholder — neither is a fetch. A
re-bake changes the UUID, which the scene sees as a new
id and rebuilds the body for. A null fetcher (no caps
yet) leaves every resolved face PENDING; the fetch
starts on the first update after the caps land.

**`RegionConnect`** — the caps map now also serves the
texture fetch: `textureCapability` (`GetTexture`) +
`textureFetcher` (the trunk `TextureFetcher`), created
once the caps land in `fetchCapsAndEnvironment` beside
the mesh fetcher, cleared on disconnect with its cache.
The section-31 caps check's one-seed-POST rule still
holds — one POST serves caps + environment + both
fetchers.

**`SkinnedAvatarMesh`** — the body now takes the
per-face Filament textures (`update(bridged, anchor,
hiddenFaceIndices, faceTextures)`): a face without one
wears the placeholder; a change in the map (a texture
landing, a preview mip promoted in place, a re-bake)
rebuilds the entity with the new textures, so no frame
renders a face bound to a destroyed texture. The
material instances are caller-owned now (created through
`materialFor(faceIndex, texture)` on each build,
destroyed with the entity on rebuild) — see below.

**`WorldMaterials.unsharedFace`** — a fresh material
instance the caller owns and destroys, for faces whose
texture changes over the session. The shared `face()`
cache keys on the texture's native object, and a
destroyed texture's replacement can recycle that native
address — a cached instance could come back bound to a
dead texture. Faces that never change texture keep using
`face()`; the avatar faces use `unsharedFace`.

**Scene + activity wiring** — `SyncedWorldScene` takes
the resolver and a texture-fetcher lambda, creates its
`GpuTextures` lazily on the first non-null fetcher, ticks
the resolver once per frame in `updateAvatar`, and hands
the uploaded textures to the body (an invisible baked
slot joins the BoM hidden-face set). `destroy()` tears
the upload down after the body that references its
textures. The activity builds the resolver at login
(`BakedTextures(session) { rc.textureFetcher }`) and
nulls it on re-login, like the worn-mesh resolver.

## What does NOT ride this path

- **Attachment-face textures.** Worn mesh attachment
  faces still wear the placeholder skin tone: their
  texture ids resolve through `AvatarAppearanceResolver
  .resolveTexture` (BoM sentinels → the baked UUIDs this
  chunk fetches), which is the next chunk — the resolver
  and the upload already exist for it.
- **Disk cache.** The texture fetcher still runs without
  a `DiskByteCache` — every session re-downloads its
  baked textures. (The mesh fetch has the same gap.)
- **Other avatars.** Only the wearer's own baked
  textures fetch. Other residents still draw as the
  trunk's placeholder prim until their poses arrive
  (Layer 2).
- **Layer 2.** The Linkpoint↔Linkpoint pose stream is
  still owed (base surface first); stock viewers do not
  see the wearer's tracked pose and the UI must not imply
  they do.
- **Nothing has seen a live signal.** No Quest, no
  runtime, no grid login in this run — the harness proves
  the resolution + fetch against a canned J2K fixture
  (`tools/j2k/tiny.j2k`, trunk test data at `b5d51ec9`,
  blob `8a8e935c0db7fd7534d673dd0a135063cf5ef353`), not
  the grid; whether the `prim.filamat` material actually
  shows a baked texture on device is still a
  first-run-on-Quest verification item.

## Verification (host — no runtime, no headset)

- ProbeHarness section 33 (12 checks): the re-vendored
  `GpuTextures` blob SHA + the fixture blob SHA; the four
  baked slots resolve from `AvatarAppearance`; the classic
  fallback resolves on legacy sims; `IMG_INVISIBLE`
  hides the face instead of fetching; `BLANK_ID` keeps
  the placeholder; the fetch goes READY over GetTexture
  (URL carries `texture_id=<uuid>`, `Accept:
  image/x-j2c`, decoded `TextureData` with real width /
  height / mip levels); a 404 is FAILED with the error
  kept; no avatar is empty; no fetcher stays PENDING;
  a re-bake changes the id; the connect creates the
  texture fetcher over GetTexture and disconnect clears
  it. The READY check uses a gated fake (the section-31
  lesson: a live fake's instant response can win the race
  to READY inside the first update).
- `hidden_files/verify.sh` green: 574 harness checks,
  Android compile clean, NDK compile (real + stub), host
  C++ tests.
