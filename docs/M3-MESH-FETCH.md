# M3 — Worn mesh-attachment fetch (GetMesh2 via `MeshFetcher` + caps store)

Landed Dec 4, 2026 (UNVERIFIED-ON-DEVICE). The mesh-asset fetch
the system-body chunk deferred: the wearer's worn mesh
attachments (mesh bodies / heads / clothing) are now fetched
from the grid. The draw of the fetched meshes is the next
chunk — this one fetches, resolves, and anchors; nothing here
puts a mesh on screen yet.

## What lands here

**Vendored, byte-identical from trunk main `b5d51ec9`**
("fix(ci): restore CI #65 — Gestures chip wiring …", Dec 5,
2026) — the trunk moved since the `0f7a0472` avatar-rig pin;
these five are pinned at the new head, the rest stay at their
pins (see docs/SEAM.md):

- `core/scene/AssetFetcher.kt` — blob `02d8a88a…`:
  `MeshFetcher` (GetMesh2/GetMesh → `LlMesh.decode`, LOD-aware
  `peek(id, preferredLod)`, raw bytes bounded in RAM via
  `CapabilityAssetCache` + optional `DiskByteCache`, decoded
  entries LRU-capped at 192), `MaterialFetcher` (ViewerAsset →
  `GltfMaterial::parseAsset` — the baked-texture follow-up's
  route, vendored but not called yet), and `SculptFetcher`
  (GetTexture → J2K sculpt maps — the world sync's sculpt
  follow-up, vendored but not called yet). This is a NEWER
  `AssetFetcher` than the local `android-seed` copy: the trunk
  grew the capability-cache + LOD layers since that seed was
  taken, which is why the vendor comes from remote main, not
  the local tree.
- `core/image/J2kDecoder.kt` — blob `fbb46b51…` (the J2K
  codestream decoder `SculptFetcher` calls).
- `core/image/J2kEntropy.kt` — blob `920d25f2…` (home of
  `J2kImage` + `J2kException`, which the decoder returns).
- `core/image/TextureData.kt` — blob `962a1b22…` (home of
  `J2kHeader` — `discardLevelsFor` — plus `TextureData` /
  `TextureFetcher`, the baked-texture follow-up's closure;
  vendored but not called yet).
- `core/image/TextureEviction.kt` — blob `6eab8701…`
  (`TextureEviction.gpuBytes`, which `TextureData` calls —
  the closure was incomplete without it; found by the first
  verify compile).

**Caps store on `RegionConnect`** — the region's capability map
is now fetched once per connect and stored (`capabilities`),
instead of being fetched separately by every consumer: after
movement completes, one seed POST serves both the caps store
and the environment fetch (`EnvironmentFetch` gains a caps-map
overload; the seed-based overload delegates to it). The mesh
capability is `GetMesh2` falling back to `GetMesh` (the trunk
`ViewerHost`'s rule). The `MeshFetcher` is created over that
capability once the caps land — a fetcher created before the
caps land simply waits, and a request with no capability
returns null, never a faked mesh. Disconnect (or a re-enter
teardown) clears the caps and the fetcher's cache, so the next
region never fetches on the old region's URLs. A failed caps
fetch leaves the fetcher uncreated and the connect standing —
the resolver reports PENDING, never a failure.

**`WornMeshAttachments`** (`app.linkpoint.quest.session`, pure
Kotlin) — the resolver: an attachment is a `SimObject`
parented to our own avatar with a body attachment point and a
sculpt block of kind MESH (sculpt type 5 — the mesh asset id).
HUD points (31–38) are screen-space and never fetched; prim
and sculpt-map attachments are the world sync's concern, not
this class's. `update(pose)` rebuilds the entry list from the
store every call (an attachment that leaves drops out),
requests each mesh through the fetcher (deduped — one download
per asset, failures remembered), and anchors each entry at the
driven pose's `attachmentTransform` (the trunk's
`avatar_lad.xml` table via `AvatarRig.ATTACHMENT_ANCHORS`).
A null fetcher (no caps yet) leaves entries PENDING; a null
pose still fetches, with the anchor resolving when a pose
exists. The state carries `readyAttachmentIds` — the exact
input `AvatarAppearanceResolver.hiddenClassicSlots` wants for
Bakes on Mesh auto-hide (a ready mesh head/body hides the
classic slots it covers); the hiding itself is the draw
chunk's job.

**Wiring** — the activity builds the resolver at login with the
session + the region connect's fetcher, and passes it into the
world scene, which ticks it once per frame from `updateAvatar`
with the bridged driven pose (before the proxy early-return, so
fetches start even while the system body draws). The scene
keeps the latest `WornMeshState` for the draw chunk.

## What does NOT ride this path

- **Drawing the attachments.** Ready meshes are fetched and
  anchored, not uploaded: the draw chunk uploads each decoded
  face via `Geometry.upload` (the trunk `WorldRenderer`'s
  `facesFor` discipline — `meshes.request` → `meshes.peek` →
  `decoded.faces.map { Geometry.upload }`) and places it at the
  entry's anchor, with rigged faces skinned through
  `MeshSkinner` over the driven pose. Until then the wearer
  still shows the procedural system body only.
- **Baked textures.** `MaterialFetcher` is vendored, not
  called: the four system-body faces still wear the placeholder
  skin tone, and attachment faces will too until the
  baked-texture fetch lands (ViewerAsset + `TextureFetcher`).
- **Mesh-head BoM auto-hide.** The `readyAttachmentIds` input
  is exposed; the scene does not hide classic slots yet — that
  rides the draw chunk (a mesh head must hide the system head
  face, or the wearer gets two heads).
- **Other avatars.** Only the wearer's own attachments fetch.
  Other residents still draw as the trunk's placeholder prim
  until their poses arrive (Layer 2).
- **Disk cache.** The fetcher runs without a `DiskByteCache`
  (null) — every session re-downloads its meshes. A cache
  instance (files dir from the activity) is a follow-up.
- **Nothing has seen a live signal.** No Quest, no runtime, no
  grid login in this run — the harness proves the fetch against
  canned mesh bytes, not the grid.

## Verification (host — no runtime, no headset)

- ProbeHarness section 31 (15 checks): five blob-SHA checks
  pin the vendored files; the connect stores the caps map,
  prefers GetMesh2, creates the fetcher, still lands the
  environment, and posts the seed exactly once; GetMesh is the
  fallback when GetMesh2 is absent; disconnect clears the map
  + fetcher; a worn mesh attachment resolves, starts PENDING,
  and reaches READY with the decoded faces + skin + the driven
  pose's anchor (Chest, point 1); without a pose it still
  fetches with a null anchor; without a fetcher it stays
  PENDING, never FAILED; a 404 is FAILED with the error kept;
  HUD / prim / sculpt-map attachments are ignored with zero
  mesh calls; no own avatar is an empty state; a detached
  attachment drops out of the next update.
- `hidden_files/verify.sh` green: 551 harness checks, Android
  compile clean, NDK compile (real + stub), host C++ tests.

## Tooling fix this run found

`fetch_trunk.py`'s stripped subprocess env 401'd every GitHub
contents call ("Bad credentials") while direct `gh.py` calls
worked: the PAT surrogate is a placeholder the egress proxy
swaps for the real token, so without `HTTP(S)_PROXY` in the
environment the `hsurr:` token reaches GitHub raw and fails.
The script now carries the proxy + CA-bundle vars through from
the caller's environment (allowlist, never hardcoded). See the
session note.
