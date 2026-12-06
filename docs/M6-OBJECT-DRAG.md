# M6 grab-and-hold / drag — step 24 (Dec 6, 2026)

Step 24 landed Dec 6, 2026 (remote dad75433faa29c405387a6f83bdb52098c23dc93).

Grabbing a world object with the laser pointer and moving it —
the flat viewer's click-drag, rebuilt for VR. The pointer's
trigger is the in-world grab while no panel is up: the press
edge grabs the object and holds it, the hand's moves ride
ObjectGrabUpdate, and the release degrabs it. A quick
press-release is still a touch (the script sees grab then
degrab, as the step-23 tap did).

## What landed

- The pure-Kotlin `VrObjectDrag`
  (`app/linkpoint/quest/xr/VrObjectDrag.kt`): the `ObjectDrag`
  state machine, stepping the step-23 pick
  (`pickObjectTouch` / `regionTouchRay` — the ray–OBB hit, the
  face numbers, the UV / st are unchanged) with the hold
  discipline:
  - the grab: the trigger's press edge (rising past
    `PANEL_TRIGGER_PRESS`) while the same hand hovers starts
    the grab; a press that starts before the hand hovers
    starts nothing — the edge, not the level, is the grab. The
    nearer hand points, a tie goes right, the same rule as the
    panel pointer and the step-23 touch. One grab at a time:
    the other hand's press is tracked but starts no second
    grab.
  - the plane: fixed at grab time, through the grab point,
    with the aim ray's direction at grab time as its normal —
    the plane facing the viewer when the grab started. Each
    frame the held hand's current ray is intersected with it
    (`rayPlaneHit`); the intersection is the new grab
    position. The plane never follows the object (the sim
    moves the object under the hand); the grab offset initial
    (`hit.point - object.position`, region space) never
    changes for the hold.
  - the update: an intersection at least 1 cm
    (`OBJECT_DRAG_MIN_MOVE_M`) from the last sent position
    emits one `ObjectDragEvent.Moved` with the grab position
    and the milliseconds since the last update (or the grab,
    for the first), capped at 100
    (`OBJECT_DRAG_MAX_DT_MS` — the sim caps it there, per the
    base's `Messages.objectGrabUpdate`). A ray parallel to
    the plane, a ray pointing away, or an object with no full
    id emits nothing — the hold stands and the next frame
    tries again.
  - the release: the held hand's trigger falling under
    `PANEL_TRIGGER_RELEASE` releases; `idle` releases too, so
    a panel opening cancels the hold (the panel pointer owns
    the trigger while a panel is shown, and a grab must never
    outlive the world's attention). A release always sends —
    even a hold that never moved, which is the tap
    (`Released.updatesSent == 0`).
  - the laser distance: while held, the state carries the
    distance from the held hand's ray origin to the current
    drag point, so the beam follows the held object; with no
    fresh plane hit the laser stays on the last drag point.
- The vendored trunk (`app/linkpoint/core/net/Messages.kt`):
  `objectGrab` now takes the real grab offset
  (`grabOffset`, default zero — the touch's call is
  unchanged), and the new `objectGrabUpdate` builder
  (ObjectGrabUpdate, Low 118, zerocoded): AgentData +
  ObjectData{ObjectID LLUUID, GrabOffsetInitial, GrabPosition,
  TimeSinceLast U32} + the grab's SurfaceInfo, inlined the way
  this file's `objectGrab` inlines it — ported field-for-field
  from linkpoint-base's `Messages.objectGrabUpdate` (the
  android trunk carries no builder for Low 118). The blob
  moved; docs/SEAM.md records the new SHA.
- The region connect
  (`app/linkpoint/quest/session/RegionConnect.kt`):
  `grabObject` (ObjectGrab with the real offset),
  `updateGrabbedObject` (ObjectGrabUpdate — false, sending
  nothing, when the grab never carried a full id, the
  template takes the full id, not the local id) and
  `releaseGrabbedObject` (ObjectDeGrab with the grab's
  surface) — each false, sending nothing, when not CONNECTED
  or with no circuit. The step-23 `touchObject` (grab+degrab
  pair) is retired: the drag is the primitive now, and the
  tap is a short hold through it.
- The frame loop
  (`app/linkpoint/quest/xr/FrameLoop.kt`): the object-drag
  step (6b3) — the same gating as the step-23 touch (only
  while no panel is up, a fresh capture sample, a placement
  and a snapshot, else idle — and the idle now releases a
  held grab and delivers the release). Each new event is
  delivered once to `onObjectDrag` (a handler failure never
  fails the frame: it is counted and the event is lost); the
  laser ends at the drag point while held, at the hit while
  hovering, at 3 m otherwise.
- The activity (`QuestVrActivity.kt`): `onObjectDrag` sends
  each event on the region connect — a grab reports
  "GRABBED <localId>", a move changes no status (the grab's
  report stands), a release reports "MOVED <localId>" when
  the hold moved the object, "TOUCHED <localId> face <n>"
  when it never did, or "NOT CONNECTED" — and the touch
  status line follows the drag state (hover + the last
  result, "grabbed ×N" when no result stands), cleared on a
  fresh login.
- Host-verified by ProbeHarness section 78 (18 checks,
  harness 1315 total). Section 77 keeps the step-23 pick
  checks (11); its tap-machine, wire and loop checks are
  superseded by section 78.

## Honesty notes

- The drag moves the object in the plane facing the viewer
  at grab time. That is the standard drag plane, but it is a
  choice, not the official viewer's whole behaviour: the
  official viewer also drags along the ground plane with a
  modifier and constrains by the object's permissions — this
  step does neither. A no-modify object still receives the
  grab; the sim refuses the move, and the wearer sees the
  laser follow a hand the object does not follow. That
  mismatch is an on-device check item (a no-modify prim),
  not a silent correction.
- The update's SurfaceInfo is the grab's surface, unchanged
  — the moving point is GrabPosition. Whether the official
  viewer re-picks the surface per update is unverified; a
  script reading `llDetectedTouchUV` during a drag may see
  the grab face's UV throughout, and that is this step's
  documented behaviour until checked on-device.
- The object moves only as fast as the updates: one per
  frame at most, and only once the grab point moved 1 cm.
  A slow drag sends nothing until it accumulates the
  centimetre, so the object follows in 1 cm steps; a fast
  drag sends every frame. The sim caps `timeSinceLast` at
  100 ms — a frame gap longer than that still sends 100.
- The hold is the only grab in flight: a second hand's
  press while one object is held does nothing. Two-handed
  drag is not a thing here.
- The step-23 honesty notes still hold for the pick itself:
  the hit is the OBB, the face is the uncut box's numbering,
  the UV orientation is this step's convention — all
  on-device check items against a real scripted prim.

## Still owed

- First run on a Quest (the grab, the drag plane, and the
  updates against a real movable prim; a no-modify prim for
  the mismatch above).
- A touch highlight on the struck object — LANDED as step 25
  (Dec 6, 2026, docs/M6-OBJECT-HIGHLIGHT.md): the struck
  object's twelve-edge OBB outline in the laser's teal.
- Dragging with a modifier (ground-plane drag) — LANDED as
  step 26 (Dec 6, 2026, docs/M6-GROUND-DRAG.md): the held
  hand's grip (squeeze) swaps the drag plane to the ground
  plane — the horizontal plane through the grab point — live
  mid-hold, re-anchoring silently so the object never
  teleports; releasing the grip returns to the
  viewer-facing plane.
