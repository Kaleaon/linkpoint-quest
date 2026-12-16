# M6 step 390 — prim texture feed

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## Survey

Steps 388+389 resolved each drawn face whole —
override → base material asset → sDefault, media
over material BASE_COLOR over TextureEntry, face
colour × factor, BLEND choice — but
`SyncedWorldScene.buildDrawn` bound every face
with a null texture (`uUseTexture` 0), so world
prims drew flat colour. The machinery to sample
already stood: the region `TextureFetcher` over
GetTexture and the trunk `GpuTextures` upload
(preview mips, per-frame upload budget, LRU
eviction, `onBeforeDestroyTexture`) serve the
wearer's baked and attachment face textures every
frame. What was missing was the feed from the
resolved appearance to a bound texture, plus the
lifetime care the shared material cache cannot
give: `WorldMaterials.face` keys instances on the
texture's native object, so a face whose texture
lands, promotes from preview, or evicts must
rebind its own instance, never a shared one.

One provenance trap: a media texture id is
viewer-local (`LLMediaEntry::getMediaID`, minted
per object face), not an asset id. Feeding it to
the fetcher would fire a bogus GetTexture
download. The resolved appearance carries the
media id exactly when the material path chose
media (`effectiveBaseColorTexture`), so equality
with the face's media id is the test.

## What landed

- Pure `PrimTextureFeed.kt`: `primTextureFeed`
  answers None (null appearance, null/blank id),
  Asset (TextureEntry or BASE_COLOR id — fetch +
  upload), or Media (viewer-local id —
  resident-only, never fetched); a blank/null
  media id never claims a blank face, and media
  present beside a raw TE texture leaves the asset
  feeding. `primTextureAction` is the identity
  rebind decision: bind on arrival/promotion,
  unbind on eviction, keep otherwise.
- `buildDrawn`: a face with a feed gets a
  caller-owned unshared instance
  (`WorldMaterials.unsharedFace`, the baked-face
  precedent) with a resident texture bound at
  build (`peekResident` only — an upload/eviction
  inside buildDrawn could destroy a texture the
  avatar faces bound earlier that frame); a face
  without a feed keeps the shared instance.
- A per-frame rebind pass at the head of
  `update`, before the avatar faces (so its
  evictions/promotions are rebuilt on fresh
  references the same frame): asset faces ask
  `GpuTextures.get` (requests the download, shows
  the preview mip, bounds uploads; asking marks
  the texture used, so the LRU never evicts what
  is drawn), media faces `peekResident`. It opens
  the upload budget's frame (`beginFrame` moved
  here from the avatar tick, once per update), so
  prim/baked/attachment uploads share one bound.
  `primTexturesBound` counts faces sampling a real
  texture.
- `GpuTextures.onBeforeDestroyTexture` is wired
  at creation: prim faces bound to a dying texture
  rebind to the replacement (promotion) or the
  white fallback (eviction, re-fetched next
  frame) before the destroy — no instance samples
  a destroyed texture.
- Environment relight reaches the owned prim
  instances beside the shared cache; the instances
  die with their drawn object, and scene destroy
  now destroys drawn objects before the uploaded
  textures.

Recorded gaps, not faked: a texture with alpha
does not switch its face to the blend material
(the shell's baked/attachment precedent — blend
stays the colour/material choice; foliage-style
alpha faces are the PBR/alpha chunk's call);
media faces sample only once the media playback
chunk registers frames in `GpuTextures`;
metallic/roughness/emissive/normal slots, the
MASK discard, and the material UV transform still
need the PBR shader chunk.

No trunk change, no SEAM entry owed. Harness
section 444 (`tools/ProbeHarnessPrimTextureFeed.kt`),
10 checks.

## Landing

Step landed Dec 15, 2026: remote
4325e86fb0220b0e51ca95aef783460330a54ff4, tree
af21cff5b797a640500e755ad08d52766f953268 verified
local = remote, sync gate OK, 422 ref-create
standing, patch_ref 200, head re-read separately.
Verify: runs 1, 2 and 4 each failed one unrelated
RegionConnect timing check under VM load (a
different check each run; section 444's 10 checks
passed in every run), run 3 SIGTERM-interrupted
during the harness compile, run 5 exit 0, "M2
verify OK", harness section 444 (10 checks, all
PASS), 5291 total; Android compile and native
host suites green in the same run.
No vendored-trunk change, no SEAM entry owed.
UNVERIFIED-ON-DEVICE.
