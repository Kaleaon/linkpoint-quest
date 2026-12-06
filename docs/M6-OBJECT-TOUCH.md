# M6 object touch — step 23 (Dec 6, 2026)

Step 23 landed Dec 6, 2026 (remote c648b2305bdf3135b7f7a2b3b31b6114cc8a5c01).

Touching world objects with the laser pointer — the flat
viewer's click-to-touch, rebuilt for VR. The pointer's
trigger is the in-world click while no panel is up: the aim
ray finds the object, the tap sends the grab+degrab pair,
and the laser ends at the hit.

## What landed

- The pure-Kotlin `VrObjectTouch`
  (`app/linkpoint/quest/xr/VrObjectTouch.kt`): the ray–OBB
  hit (`rayObjectHit` — the slab test in the object's local
  frame, the entry face from the slab the ray entered
  through, the exit face when the ray starts inside the box),
  the nearest-hit pick (`pickObjectTouch` — only plain prims
  count: `pcode == PCode.PRIM`, not an avatar, not worn on an
  attachment point; linkset children count, their world
  transform + own local id are in the snapshot), the face
  number from the entry slab (the SL box order —
  wiki.secondlife.com/wiki/Face: +Z → 0, -Y → 1, +X → 2,
  +Y → 3, -X → 4, -Z → 5, for the uncut box), the face UV
  (0..1 across the face: u along the first in-plane axis in
  x/y/z order, v along the second) + the TE-transformed st
  (the viewer's texture-matrix order — translate(offset) ·
  rotate(rotation) · scale(repeat) — from the face's
  `FaceAppearance`; no TextureEntry reads as the identity
  transform), and the `ObjectTouch` state machine (the nearer
  hand points, a tie goes right; the trigger's press edge
  while hovering fires one tap, a held trigger never repeats,
  the trigger must fall under the release threshold to re-arm,
  and `idle` tracks the edges while a panel is up so a press
  held through a show / hide fires nothing when the world
  returns). The ray reaches 32 m; the laser helper
  (`objectTouchLaser`) ends the beam at the hit, or at 3 m
  when nothing is hit. The LOCAL aim becomes a region ray
  (`regionTouchRay`) through the rig placement — the placed
  rotation's forward is region +X, so the aim direction is
  the placed rotation applied to +X, never to -Z (the first
  verify run caught the -Z version pointing the ray down).
- The region connect
  (`app/linkpoint/quest/session/RegionConnect.kt`):
  `touchObject` — the grab + degrab pair Lumiya's
  TouchObjectFace sends (`Messages.objectGrab` /
  `objectDeGrab`, Low 117 / 119, both reliable, the hit's
  local id + face + object-local position + uv + st) —
  false, sending nothing, when not CONNECTED or with no
  circuit.
- The frame loop
  (`app/linkpoint/quest/xr/FrameLoop.kt`): the object-touch
  step (6b3) — after the capture sample and the rig
  placement, the controllers' aim rays (from the sampler's
  `lastControllers` — the Touch state carries neither aim
  poses nor triggers) are placed into region space and
  stepped against the snapshot's objects, but only while no
  panel is up (the panel pointer owns the trigger while a
  panel is shown); a null placement or snapshot idles the
  model instead. The LOCAL laser is built from the LOCAL aim
  pose + the hit distance (the placement is rigid, so the
  distance is the same in both spaces) and mirrored in
  `lastObjectTouchLaser`; each new tap is delivered once to
  `onObjectTouch`, and a handler failure never fails the
  frame.
- The activity (`QuestVrActivity.kt`): the loop is wired
  with the snapshot provider + the touch delivery; the
  scene's laser provider returns the panel laser while a
  panel is up and the touch laser otherwise (the scene
  places it like the panel laser); `onObjectTouch` sends the
  pair and reports "TOUCHED <localId> face <n>" or "NOT
  CONNECTED" on the status line's touch line (hover + send
  result), cleared on a fresh login.
- Host-verified by ProbeHarness section 77 (19 checks,
  harness 1305 total).

## Honesty notes

- The hit is the object's oriented bounding box — the
  prim's scale as its full size — not its sculpted or mesh
  shape. A sculpt or mesh prim is still a box here: a tap
  may land on empty space inside the box, and a thin sculpt
  may be missed where its mesh sticks out of the box. The
  box is the first touch surface, not the final one.
- The face number is the uncut box's numbering. A path cut
  or a hollow removes faces and shifts the numbers after it;
  a twisted prim's faces move with the twist — this step
  accounts for neither, so a cut / hollow / twisted prim's
  touch may name the wrong face. That is an on-device check
  item (a scripted prim with a touch handler on each face),
  not a silent correction.
- The face UV orientation (which corner is u=0, v=0 per
  face) is this step's convention — u along the first
  in-plane axis in x/y/z order, v along the second — not
  verified against the official viewer's mesh UVs. A script
  reading `llDetectedTouchUV` may see a mirrored face until
  that is checked on-device.
- The touch is a tap only: grab followed at once by degrab.
  Grab-and-hold (dragging an object, moving it) is a later
  step — the grab is released the same frame it is sent.
  **Landed as step 24 (docs/M6-OBJECT-DRAG.md):** the press
  edge now grabs and holds, the release degrabs, and the moves
  in between ride ObjectGrabUpdate — a tap is a short hold
  through the drag state machine (`VrObjectDrag.kt`), and the
  step-23 `ObjectTouch` state machine + `RegionConnect
  .touchObject` are retired. The pick in this doc (ray–OBB,
  face numbers, UV / st, laser) is unchanged.
- Touching another resident's avatar is selection, not a
  grab, and is not in this step; HUDs have their own touch
  path (their faces are not world objects).

## Still owed

- First run on a Quest (the ray, the face number, the UV
  orientation, and the grab+degrab pair against a real
  scripted prim).
- Grab-and-hold / drag — **landed as step 24
  (docs/M6-OBJECT-DRAG.md)**.
- A touch highlight on the struck object (the laser ends at
  the hit; the object itself does not answer yet).
