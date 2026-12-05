# M3 — Avatar mesh rendering, first chunk: forward kinematics + pose proxy

Landed Dec 4, 2026 (UNVERIFIED-ON-DEVICE). The first chunk of the
avatar mesh that draws the driven bones (docs/M3-LOCAL-DRIVE.md
named it the follow-up): forward kinematics over the driven Bento
bone map, plus a visible pose proxy in the world scene that consumes
it. This is the spec's build-order step 4 continued
(tracking-spec.md): the core pose package (chunk 1), capture
(chunks 3–4), Layer 1 egress shell half (chunk 2) and the local
avatar drive already landed; this chunk makes the driven pose
visible in-world.

## What lands here

**`AvatarKinematics`** (`app.linkpoint.core.tracking`, pure Kotlin)
— the skeleton math the real mesh needs anyway:

- **The canonical Bento parent table** (`BENTO_PARENT`).
  `LocalAvatarDrive` used to carry its own private copy; the table
  now lives here once and the drive references it, so the drive and
  the kinematics can never disagree about the skeleton.
- **`forwardKinematics(bones, rootPosition, shape)`** — world-space
  (avatar-local) joint transforms from a driven bone map: the
  pelvis world rotation is its bone rotation, its world position
  is the drive's root position; every other joint's world rotation
  is its nearest present ancestor's world rotation composed with
  its own driven (parent-relative) bone rotation, and its world
  position is the ancestor's position plus the ancestor's rotation
  applied to the rest-pose offset between the two joints. These
  are exactly the joint world transforms a skinned mesh consumes
  as bone matrices (times the inverse bind pose) — the next chunk
  reuses them unchanged.
- **Honest absence, the drive's rule.** A joint whose bone — or
  whose every ancestor bone — is absent is omitted, never filled.
  A joint whose *direct* parent bone is absent but a higher
  ancestor is present is still placed: the missing link
  contributes identity (its rest offset still positions the
  joint), so an elbow still drives when the collar-less sampler
  omits the shoulder — the common case without body tracking.
  Its provenance is the bone's own, never upgraded.
- **`proxyParts(fk)`** — the renderable plan: one joint box per
  joint (centred on the joint, sized by a proxy radius — head
  0.10 m, chest 0.13 m, pelvis 0.12 m, torso 0.11 m, neck 0.06 m,
  everything else 0.045 m) and one limb box per parent→child pair
  both present (a unit cube stretched along the segment — long
  axis +Z rotated onto the segment direction, length the joint
  distance; spine limbs 0.05 m radius, arms/legs 0.035 m). The
  radii are mannequin sizing, not anatomy. The eye bones carry
  rotations only (no joint position in the pose), so they have no
  proxy part — the head box stands for them. A degenerate
  (near-zero-length) segment is skipped, never drawn.
- **`anchorOffset(headPosition, fkHeadPosition)`** — the
  translation that lands the FK head onto the rig head position.
  The avatar's yaw in avatar-local space is the play-space yaw
  (the sampler solves in the runtime's LOCAL space), so no yaw
  calibration is invented here.
- **`unitCubeFace()`** — a unit cube centred on the origin (faces
  at ±0.5), 24 vertices with face normals, UVs 0..1 per face, 36
  indices, outward winding on every triangle (each triangle's
  `(b-a) × (c-a)` points along its face normal — checked by the
  harness). The scene uploads one copy and shares it across all
  proxy parts.

**Scene wiring** — `SyncedWorldScene` gains an optional
`avatarPoseProvider: () -> LocalAvatarPose?` (the same provider
pattern as the snapshot provider) and the activity passes
`{ frameLoop?.lastDriven }`. Each frame, before the object sync
(the proxy needs no region snapshot — it draws whenever a driven
frame exists, even before login), the scene runs the kinematics
over the latest driven pose, anchors the plan on the LEFT eye
position, and draws one unit-cube entity per proxy part in the
avatar placeholder appearance (skin tone, opaque — the same
`AVATAR_APPEARANCE` the object sync uses for avatar objects).
The cube is uploaded once; entities are rebuilt only when the
part count changes (a joint appearing or dropping), otherwise
their transforms are updated in place. No driven pose — or a pose
with no head to anchor on — hides the proxy. The scene exposes
`avatarParts` (parts currently drawn). The proxy path does no I/O;
if it throws, the renderer's eye render fails that eye (counted)
and the loop continues. `destroy()` removes the proxy entities
and the shared cube before the materials and scene go down.

## What does NOT ride this path

- **The skinned Bento mesh.** The proxy is boxes, not the
  wearer's avatar: no mesh asset is fetched, no skinning runs.
  The real mesh needs the avatar's mesh asset from the grid (an
  LLMesh/.llmesh fetch through the asset caps — no fetcher exists
  in the shell yet), a decoder into `MeshFace` with skin joints /
  weights, and Filament skinning (`Geometry.uploadRigged` +
  `RenderableManager.setBonesAsMatrices` with the FK transforms
  from this chunk). That is the next mesh chunk — see
  docs/M3-AVATAR-MESH.md, where the system body landed as a
  procedural mesh needing no grid fetch, and the worn-attachment
  fetch is the remaining piece.
- **Eye markers.** The eye bones have no proxy part; gaze is
  visible in the status line ("eyes tracked / eyes head-gaze")
  and in the driven bone map, not as pixels.
- **Calibration.** The anchor is the LEFT eye position, not the
  head joint centre, so the proxy hangs a few centimetres (the
  eye offset) from truth; the ground/root calibration is still
  owed (docs/M3-LOCAL-DRIVE.md). The avatar faces play-space +X
  as the sampler defines it.
- **Other avatars.** Only the wearer's own driven pose draws.
  Other residents' avatars still draw as the trunk's placeholder
  prim until their poses arrive (Layer 2) and the mesh lands.

## Verification (host — no runtime, no headset)

- ProbeHarness section 29 (12 checks): FK rest pose puts all 19
  joints at rest positions with identity rotations; pelvis yaw
  90° rotates the whole chain about the pelvis (shoulder to
  (−0.21, 0, 1.36), ankle to (0.095, 0, −0.03)); head yaw 90°
  with body identity moves only the head rotation; chest pitch
  30° leans the neck back over the chest (neck to (−0.12, 0,
  1.4878) — the canned pelvis rides at z = 1, 0.1 above rest);
  missing collar omits the shoulder but still places the elbow
  under the chest at its rest offset from the chest, with the
  wrist following; empty bone map is empty
  and a pose with no pelvis anchors nothing; FK carries the bone
  provenance, weakened across the parent like the drive
  (TRACKED elbow under an ESTIMATED shoulder → ESTIMATED);
  proxy plan for the rest pose is 19 joints + 18 limbs with the
  right sizes (head box 0.2 m, pelvis→torso limb 0.14 m long);
  proxy plan with no shoulder has 5 joints + 3 limbs and no
  shoulder part; the limb box stretches along the segment
  (upper arm 0.3027 m, +Z rotated onto the shoulder→elbow
  direction); anchor offset lands the FK head on the rig head
  position; unit cube face is 24 verts / 36 indices with outward
  winding on every triangle.
- Harness total: 512 checks (was 500). Android compile clean,
  NDK compile clean (real + stub), host probe 5/5 + 4/4,
  session 20/20 + 22/22, swapchain 17/17 + 18/18, copy 22/22 +
  23/23, frame 19/19 + 20/20, sample 18/18 + 19/19, filament
  13/13 + 19/19, quad 34/34 + 35/35.

## Honest gaps (owed, not hidden)

- **Boxes, not a body.** The wearer sees their pose as a
  mannequin of skin-tone boxes — joints and limbs in the right
  places, moving with the driven bones — not their avatar. The
  mesh chunk closes it.
- **Anchor is the eye, not the head centre.** A few centimetres
  of offset until the head-centre anchor lands.
- **Nothing here has seen a live signal.** All of the above
  is host-verified against canned poses and fakes.
  UNVERIFIED-ON-DEVICE until a real Quest runs it.
