# M3 — Skinned Bento mesh, part 1: the wearer's system body

Landed Dec 4, 2026 (UNVERIFIED-ON-DEVICE). The second chunk of
the avatar mesh: the wearer's classic system body, drawn as a
real skinned mesh and GPU-skinned every frame from the driven
pose. The first chunk (docs/M3-AVATAR-PROXY.md) drew the driven
bones as boxes; this chunk replaces the boxes with the body.

## The discovery that reshaped this chunk

The mesh-asset fetch this chunk was supposed to start with turned
out to be unnecessary for the wearer's own body. Since the seed's
SEAM pin, the trunk grew a full avatar rig seam the shell consumes
instead of re-deriving:

- **`AvatarRig.kt`** — the full Bento skeleton (157 joints,
  `JOINTS` / `JOINT_INDEX` / `REST_POSITIONS` /
  `ATTACHMENT_ANCHORS`), `computePose` (procedural locomotion +
  `BlendedPose` layering), `AvatarPose`, and `MeshSkinner`
  (palette = `jointWorld × inverseBind × bindShape`,
  `flattenPalette` for Filament's `setBonesAsMatrices`, CPU
  `skinFace`). Coordinate convention: +X forward, +Y left, +Z
  up; 4x4 matrices column-major. `REST_HEIGHT = 1.90 m`,
  `SOLE_TO_PELVIS = 1.09 m`.
- **`AvatarBodyMesh.kt`** — the procedural articulated system
  avatar body mesh, aligned to `AvatarRig`'s bind pose: four
  faces (`HEAD` / `UPPER` / `LOWER` / `EYES` → baked slots
  8/9/10/11), every vertex skin-weighted into `SKIN` (identity
  bindShape + inverse-bind translations from the rest
  positions), `skinFor(pose)` CPU-skins it.

**Consequence: the wearer's classic system body needs NO grid
fetch at all** — it is procedural. The mesh-asset fetch
(GetMesh2) was still owed, but only for worn mesh attachments
(mesh bodies / heads / clothing), which landed as its own
follow-up chunk (docs/M3-MESH-FETCH.md) — not this one.

## What lands here

**Vendored, byte-identical from trunk main `0f7a0472`** (see
docs/SEAM.md for the pins):

- `core/scene/LlMesh.kt` — the `.llmesh` decoder (`MeshFace` /
  `MeshSkin`, u16 positions, skin joints/weights, inverse-bind
  matrices). Needed now for the canned-decode harness check and
  later for the worn-attachment fetch; not yet called by any
  scene code.
- `core/scene/AvatarSkeleton.kt` — the base skeleton name list
  (`BONES` + collision volumes); Bento extras (face, wings,
  tail) are unknown to it, which is informational, never a
  rejection.
- `core/scene/AvatarRig.kt` — the skeleton + `MeshSkinner`.
- `core/scene/AvatarBodyMesh.kt` — the procedural body mesh.
- `core/scene/AnimationPlayer.kt` — home of `BlendedPose`
  (`AvatarRig.computePose`'s layering type).
- `core/scene/VisualParams.kt` — home of `AvatarShapeMorph`
  (the shape system `computePose` consults).
- `core/scene/AnimDecoder.kt` — home of `KeyframeAnim`, which
  `AnimationPlayer` samples. `KeyframeAnim` has no file of its
  own in the trunk; a first compile failed on the missing type
  and the fix was to vendor this file, not to fork the type.
- `core/cache/DiskByteCache.kt` + `core/net/CapabilityAssetCache.kt`
  — `AnimDecoder`'s fetch closure (its `AnimFetcher` takes a
  disk cache and a capability-asset cache). These three files
  are also the closure the worn-attachment fetch chunk needs,
  so that chunk starts one step ahead. Nothing in the shell
  calls the fetcher yet.

**`AvatarPoseBridge`** (`app.linkpoint.core.tracking`, pure
Kotlin) — the bridge from the driven bone map to an
`AvatarPose` the rig can skin:

- Works in AvatarRig space (pelvis-relative, unscaled,
  `REST_HEIGHT` 1.90 m). The shape scale does NOT live in the
  bone matrices — the palette is identity at rest; the scene
  applies the scale once on the entity transform.
- `heightScale = shape.totalHeight / AvatarRig.REST_HEIGHT`
  (default shape 1.78 m → 0.937).
- Pelvis placement: standing mesh pelvis height
  (`SOLE_TO_PELVIS` = 1.09) plus the live crouch/stand delta
  `(rootPosition.z - shape.pelvisHeight) / heightScale`;
  horizontal pelvis offset passes through the same scale. Feet
  sit on the floor when standing; crouch drops the pelvis by
  the tracked amount.
- Rotations compose straight onto the rig's parents (drive
  parent table and rig agree on all 19 driven joints; eye
  bones are head-relative in the drive, so they compose onto
  mHead; finger bends are the per-joint bends `HandMapper`
  promises). Undriven joints (spine segments, skull, face
  bones, wings, tail, collision volumes) keep identity local
  rotations at rest offsets — never filled. Returns null when
  rootPosition is null or there is no `mPelvis` bone (same
  anchor rule as the kinematics).
- `anchorFor(rigHeadPosition)` = `rigHead - headPosition *
  heightScale` (the mesh is drawn scaled about the avatar
  origin).

**`SkinnedAvatarMesh`** (`app.linkpoint.quest.render`, Filament
glue) — lazy upload of `AvatarBodyMesh.FACES` via
`Geometry.uploadRigged` (`BONE_INDICES` UBYTE4 +
`BONE_WEIGHTS` FLOAT4); one entity, one primitive per face;
`RenderableManager.Builder.skinning(158)` — 158 joints is
under Filament's 256-bone limit; per-frame
`MeshSkinner.palette` → `flattenPalette` →
`setBonesAsMatrices(entity, bones, boneCount, 0)`; entity
transform `Geometry.transform(anchor, scale = heightScale)`.
Materials come from a caller lambda `(faceIndex) ->
MaterialInstance`. `drawn` flag; `update(null, ...)` hides;
`destroy()` tears down. No I/O in this path.

**Scene wiring** — `SyncedWorldScene` gains `avatarMesh`
(`SkinnedAvatarMesh` over the four faces, placeholder
skin-tone appearance on all four faces) and `avatarMeshDrawn`.
`updateAvatar` now builds the bridge pose from
`avatarPoseProvider` and updates the mesh with the bridged
anchor; on failure it sets `avatarMeshFailed`, destroys the
mesh, and falls back to the proxy for the rest of the session
(a mesh build failure is deterministic — same code, same mesh
— so no per-frame retry). While `avatarMesh.drawn`, the proxy
entities are cleared and the function returns early — the body
replaces the mannequin. Otherwise the proxy path is unchanged
(FK, `anchorOffset` from the FK head, unit-cube parts).
`destroy()` calls `avatarMesh.destroy()` after `clearAvatar()`.

## What does NOT ride this path

- **Baked textures.** The four faces wear the placeholder skin
  tone — including the tiny eye spheres, which are skin-coloured
  blobs, not eyes. The baked-texture fetch (baked slots 8/9/10/11
  through the asset caps) is a follow-up; nothing here fetches a
  texture.
- **Worn mesh attachments.** Mesh bodies / heads / clothing now
  fetch through the GetMesh2 fetch (`AssetFetcher` /
  `MeshFetcher` + a caps store — `RegionConnect` holds the
  stored caps map) and the `LlMesh` decode this chunk
  harness-checked. The fetch landed as its own chunk
  (docs/M3-MESH-FETCH.md); drawing the ready attachments is the
  next mesh chunk.
- **Prim-material skinning on device.** Whether the compiled
  `prim.filamat` material actually skins is a first-run-on-Quest
  verification item — the trunk's `WorldRenderer` renders mesh
  sculpt objects with plain `Geometry.upload` and calls
  `setBonesAsMatrices` nowhere, so the shell's skinning is new
  shell-owned work on the trunk's decode/rig stack, verified
  here only in the host harness.
- **Mesh-head-only / BoM auto-hide.** If the wearer wears a mesh
  head, the system head face must hide — that is the attachment
  chunk's concern, not this one.
- **Other avatars.** Only the wearer's own body draws. Other
  residents still draw as the trunk's placeholder prim until
  their poses arrive (Layer 2) and the mesh lands for them.
- **Nothing has seen a live signal.** No Quest, no runtime, no
  grid login in this run — the harness proves the math, not the
  picture.

## Verification (host — no runtime, no headset)

- ProbeHarness section 30 (15 checks): 157 joints under the
  256-bone limit, pelvis at the origin, head at (−0.01, 0,
  0.616) and ankle at (0.004, 0.082, −1.0) at rest; four rigged
  faces on the rig's skin with normalised weights, head face z
  0.51–0.812, lower face sole at −1.09; inverse-bind is the
  negative rest position; bridge rest pose puts the pelvis at
  sole height (0, 0, 1.09) and the head at (−0.01, 0, 1.706);
  pelvis yaw 90° rotates the chain; a missing elbow still
  places under the shoulder with the rotation inherited; crouch
  drops the pelvis by the tracked amount; null without a pelvis
  position or pelvis bone; the anchor lands the skinned head on
  the rig head; the rest palette is one shared pelvis
  translation for every joint; the palette maps a rest vertex
  to the posed joint; the flattened palette is contiguous
  column-major; CPU skin of the body at rest is the bind pose
  translated to the pelvis; a canned rigged LLMesh (built in
  the harness with `LlsdBinary.encode` + zlib) decodes with its
  skin and normalised weights; a malformed asset fails instead
  of inventing geometry.
- Nine blob-SHA checks pin the vendored files.
- `hidden_files/verify.sh` green: 536 harness checks, Android
  compile check, NDK compile (real + stub), host C++ tests.
