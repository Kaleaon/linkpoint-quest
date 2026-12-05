# M3 — Draw ready worn-mesh attachments + BoM auto-hide

Landed Dec 5, 2026 (UNVERIFIED-ON-DEVICE). The draw chunk the
fetch chunk deferred: the wearer's worn mesh attachments (mesh
bodies / heads / clothing), fetched through GetMesh2
(docs/M3-MESH-FETCH.md), now draw in the world scene. A ready
mesh head also hides the system head face it covers (Bakes on
Mesh auto-hide). The trunk `AvatarRig` re-vendor at `b5d51ec9`
(the CI #65 procedural-pose factoring the fetch chunk queued
alongside) rides this chunk too.

## What lands here

**Re-vendored, byte-identical from trunk main `b5d51ec9`**
(blob `7f54b711172f8c06be9482ef8076132029a6d072` — see
docs/SEAM.md):

- `core/scene/AvatarRig.kt` — the CI #65 fix restores the
  Phase 1 deviation-2 procedural-pose factoring the
  `0f7a0472` rig dropped: `computePose` now calls the two
  factored halves, `proceduralLocalRotations(motion, phase)`
  (idle breathing, walk/run swing, sit, fly, hover/fall/jump,
  crouch) and `proceduralPelvisOffsetZ(motion, phase, hScale)`
  (the only procedural term that depends on the height scale).
  The factoring is behaviour-identical — the harness checks
  the halves compose back to the same pelvis heights
  (STAND 0.14 m, CROUCH −0.18 m at 1.90 m) — and nothing in
  the shell calls the halves yet; they are the seam
  `AnimationPlayer.evaluate`'s `baseRotations` will feed on.
  Joints, rest positions, `MeshSkinner`, attachment anchors,
  and the `computePose` signature are unchanged, so the
  bridge and the kinematics need no change.

**`WornMeshDrawPlan`** (`quest/render`, pure Kotlin) — the
plan the scene draws from, host-harness-checkable with no
Filament in the room:

- `planWornMeshDraw(state, avatarAnchor, heightScale)` —
  only READY entries with a decoded mesh AND an anchor draw.
  PENDING has nothing to upload, FAILED stays undrawn, and an
  entry with no anchor (no driven pose yet) is skipped, never
  placed at the origin; a null avatar anchor (no bridged
  pose) plans nothing. Placement follows the system body:
  the anchor is rig space (pelvis-relative, unscaled), so the
  world position is `avatarAnchor + anchorPosition *
  heightScale` with the same scale on the entity transform
  and the anchor rotation untouched. `rigged` is true when
  the decoded mesh carries a skin; `boneCount` is the skin's
  joint count.
- `hiddenBodyFaceIndices(hiddenSlots)` — baked slots to
  system-body face indices via
  `AvatarBodyMesh.FACE_TO_BAKED_SLOT` (head 8 → face 0,
  upper 9 → face 1, lower 10 → face 2, eyes 11 → face 3).
  Skirt / hair / aux slots have no body face and map to
  nothing.
- `faceIsRigged(face, skin)` / `attachmentPalette(drawn,
  pose)` — the per-face upload choice and the per-attachment
  bone palette (`MeshSkinner.palette` over the mesh's own
  skin), null when unrigged.

**`WornMeshDraw`** (`quest/render`, Filament glue) — one
entity per planned attachment, one primitive per decoded
face, placed at the entry's driven-pose anchor. Upload
follows the trunk `WorldRenderer`'s `facesFor` discipline
(`meshes.request` → `meshes.peek` → each decoded face via
`Geometry.upload`, rigged faces via `Geometry.uploadRigged`
with `skinning(boneCount)` and a per-frame palette →
`setBonesAsMatrices`, exactly like the system body but with
the mesh's own skin). A face without skin joints draws
unrigged at the anchor transform; a mesh with no skin at
all is a rigid attachment. Materials are the caller's
(attachment faces still wear the avatar placeholder
appearance — the baked textures land on the system body
first, docs/M3-BAKED-TEXTURES.md, and attachment-face
textures are the next chunk).
Entries are tracked by local id: one that leaves the plan
is destroyed, one whose asset id changed is rebuilt, a
surviving entry keeps its uploaded faces while its transform
(and, when rigged, its bone matrices) follow the live pose
every frame — including the build frame, so a rigged mesh
never shows one frame of bind pose. A null pose hides every
attachment. No I/O in this path.

**BoM auto-hide** — `WornMeshState` gains
`hiddenClassicSlots` (baked slots the ready attachments
hide), computed in `WornMeshAttachments.update` from the
wearer's own non-HUD attachments through the trunk's
official rule (`AvatarAppearanceResolver.hiddenClassicSlots`,
gated on `readyAttachmentIds` so a mesh head hides the
system head face only once its geometry has arrived — never
while it is still streaming in, never for a HUD attachment,
never for a prim attachment whose sentinel has no mesh to
back it). `SkinnedAvatarMesh.update` takes the hidden face
indices and rebuilds the body entity without those faces (a
four-face rebuild, only when the set changes; a fully
mesh-covered body draws no system face at all).

**Scene wiring** — `SyncedWorldScene.updateAvatar` now ticks
the fetch first (so this frame's hidden slots apply to this
frame's body), updates the body with the hidden faces, then
draws the plan from the bridged pose's anchor and height
scale. The draw runs even when the system body failed (the
proxy fallback no longer starves the attachments — the
bridged pose is computed unconditionally now). `destroy()`
tears the draw down with the body.

## What does NOT ride this path

- **Baked textures.** The four system-body faces now wear
  the wearer's baked textures (docs/M3-BAKED-TEXTURES.md);
  attachment faces still wear the placeholder skin tone —
  their texture ids resolve through
  `AvatarAppearanceResolver.resolveTexture` (BoM sentinels
  → the baked UUIDs), which is the next chunk.
- **Disk cache.** The fetcher still runs without a
  `DiskByteCache` — every session re-downloads its meshes.
- **Other avatars.** Only the wearer's own attachments draw.
  Other residents still draw as the trunk's placeholder prim
  until their poses arrive (Layer 2).
- **Layer 2.** The Linkpoint↔Linkpoint pose stream is still
  owed (base surface first); stock viewers do not see the
  wearer's tracked pose and the UI must not imply they do.
- **Nothing has seen a live signal.** No Quest, no runtime,
  no grid login in this run — the harness proves the plan
  against canned mesh bytes, not the grid; whether the
  compiled `prim.filamat` material actually skins on device
  is still a first-run-on-Quest verification item.

## Verification (host — no runtime, no headset)

- ProbeHarness section 32 (13 checks): the re-vendored rig
  blob SHA; the factored halves compose back to the same
  pelvis heights (STAND 0.14 m, CROUCH −0.18 m); the plan
  places a READY attachment at its scaled anchor with the
  anchor rotation, rigged with the skin's 2-bone count;
  PENDING / FAILED / anchorless / decoded-less entries never
  plan; no plan without a bridged pose; plan order follows
  the state; baked slots map to body faces (skirt/hair map
  to nothing); a face is rigged only with skin joints and a
  skin; the attachment palette follows the driven pose and
  is null when unrigged; BoM hides the head slot once the
  mesh head is READY and not while PENDING; HUD attachments
  never hide and explicit-face sentinels count; a prim
  attachment's baked sentinel never hides. The BoM
  PENDING-phase check uses a null fetcher on purpose: a live
  fetcher's instant fake can win the race to READY inside the
  first update, which made the check flaky when it asserted
  PENDING on a real fetch (failed once, then passed on
  re-run with identical sources). The section-31 READY check
  got the same treatment with a gated fake (`GatedMeshHttp`):
  its GET waits for a gate the check completes, so the first
  update is deterministically PENDING. The section-31 caps check
  got the same treatment: its poll now waits for the caps map
  AND the environment sample (the check asserts both landed,
  but the env rides a separate job that can lag the caps map
  under load) with the bound raised 40 → 120 iterations.
- `hidden_files/verify.sh` green: 562 harness checks,
  Android compile clean, NDK compile (real + stub), host
  C++ tests.
