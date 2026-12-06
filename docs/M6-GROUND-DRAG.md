# M6 ground-plane modifier drag — step 26 (Dec 6, 2026)

Step 26 landed Dec 6, 2026 (remote d101ebe0a6a86b3b82be76a24e0ded22fb0e1686).

Dragging a world object with a modifier — the official
viewer's other drag mode, rebuilt for VR. The flat viewer
drags along the ground plane while a modifier key is held;
here the modifier is the held hand's grip (squeeze): while
the wearer squeezes, the object slides on the horizontal
plane through the grab point, at its grab height, instead of
on the viewer-facing plane. Releasing the grip returns to
the viewer-facing plane, mid-hold, without re-grabbing.

## What landed

- The pure-Kotlin `VrObjectDrag`
  (`app/linkpoint/quest/xr/VrObjectDrag.kt`): the ground
  plane rides the step-24 hold:
  - the modifier: the held hand's grip value (0..1, already
    in the sample wire — no native change), past
    `OBJECT_DRAG_GROUND_GRIP_PRESS` (0.75) the drag is on
    the ground plane, under
    `OBJECT_DRAG_GROUND_GRIP_RELEASE` (0.25) it is back on
    the viewer-facing plane, in between it stays where it
    was — the trigger's hysteresis, so a squeeze hovering
    at the threshold cannot flap the plane every frame.
    The other hand's grip never engages the hold: the
    modifier is the held hand's, as the trigger is.
  - the plane: the ground plane is the horizontal plane
    through the grab point, normal region +Z
    (`OBJECT_DRAG_GROUND_NORMAL` — SL world is z-up), fixed
    like the viewer plane: both planes pass through the
    grab point, only the normal differs, so a squeeze held
    at grab time starts the hold on the ground plane with
    no jump to re-anchor (the hit point is on both planes).
  - the switch: live mid-hold, per frame. The frame the
    plane flips re-anchors silently — the last sent
    position becomes the new plane's intersection, no
    update is emitted — so the object never teleports
    when the wearer squeezes. A switch whose ray misses
    the new plane (a level ray runs parallel to the ground
    plane) sets a re-anchor flag, and the first frame the
    ray reaches the plane re-anchors instead of emitting
    the jump as an update. A parallel ray, a ray pointing
    away, or a null full id still emits nothing — the hold
    stands, as in step 24.
  - the state: `ObjectDragState.groundPlane` (true while a
    grab is held and the grip has the drag on the ground
    plane) and `ObjectDragEvent.Moved.groundPlane`, so the
    frame loop, the status line, and the harness can tell
    which plane an update rode. The wire is unchanged:
    ObjectGrabUpdate carries the same fields either way —
    the plane is a pointer-side choice, not a sim-side one.
- The frame loop (`app/linkpoint/quest/xr/FrameLoop.kt`):
  step 6b3 passes the controllers' grip values through to
  `ObjectDrag.step` — the sampler already carried them
  (`XrControllerSample.gripValue`); nothing else in the
  loop changes. The laser still ends at the drag point
  while held, so the beam follows the object on either
  plane; the highlight still follows the held object.
- The activity (`QuestVrActivity.kt`): the touch status
  line reads "ground plane" after the hover while a grab
  is held on the ground plane, so the flat screen names
  the mode the wearer is in.
- Host-verified by ProbeHarness section 80 (6 checks,
  harness 1329 total). Section 78 keeps the step-24 checks
  (its `Moved` construction carries `groundPlane = false`,
  the viewer plane); section 79 keeps the highlight checks.

## Honesty notes

- The ground plane is through the grab point, not through
  the object's position or the region floor: the object
  keeps its grab height while it slides. That is the
  official viewer's behaviour for the ground-plane drag
  (the plane is parallel to the ground at the grab), and it
  is what the step's checks assert — a downward ray keeps
  z = 31.2 on the ground plane and drops to z = 31.0 on the
  viewer plane for the same hand move.
- A level aim meets no ground plane: squeezing while
  pointing at the horizon holds the object still until the
  hand dips. That is the geometry, not a bug — the same
  rule as the viewer plane's parallel ray — and the status
  line still reads "ground plane" while it holds, so the
  wearer can see the mode is engaged but the ray has
  nothing to meet.
- The grip is the only modifier: there is no second
  modifier (no thumbstick-click or face-button plane), and
  the two planes are the whole set — no vertical-plane or
  axis-locked drag. Those are later steps if Joe wants
  them; the official viewer's modifier set is wider than
  this one drag mode.
- The step-24 honesty notes still hold: a no-modify object
  still receives the grab and the sim refuses the move; the
  update's SurfaceInfo is still the grab's surface; the
  object still moves only as fast as the 1 cm updates.

## Still owed

- First run on a Quest (the squeeze, the plane switch, and
  the re-anchor against a real movable prim; a level aim
  while squeezed, for the parallel case above).
