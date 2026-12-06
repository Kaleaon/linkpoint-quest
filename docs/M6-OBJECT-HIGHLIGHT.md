# M6 touch highlight on the struck object — step 25 (Dec 6, 2026)

Step 25 landed Dec 6, 2026 (remote 3e7bbc7945e5337ea9365802df9f6a446efcfbe7).

Until this step the laser ended at the hit but the object
itself did not answer: the wearer saw a beam stop at a
surface and had to trust it was the object they meant. Now
the struck object wears an outline, so the pointer's target
is visible on the object itself — and, while a grab is held,
which object is being dragged.

## What landed

- The pure-Kotlin `VrObjectHighlight`
  (`app/linkpoint/quest/xr/VrObjectHighlight.kt`): the
  `ObjectHighlightPlan` (the struck object's local id, whether
  a grab is held on it, and its twelve edges) planned from the
  drag state + the snapshot each frame:
  - the outline is the object's oriented bounding box — the
    same box the pick uses (the prim's scale as its full size,
    its position + rotation as the box's frame;
    docs/M6-OBJECT-TOUCH.md) — as its twelve edges: for each
    of the three box axes, the four edges parallel to it (the
    two signs on each of the other two axes), in a stable
    order.
  - each edge is a thin box (the same centre + rotation +
    scale shape the laser plan uses): its long axis is the
    edge's length, its cross-section square at
    `OBJECT_HIGHLIGHT_THICKNESS_M` (10 mm), its rotation from
    `aimRotation` (+X along the edge's direction — the twist
    around the edge never shows on a square cross-section).
  - the box is expanded by `OBJECT_HIGHLIGHT_MARGIN_M`
    (15 mm) on every side, so the edges sit just outside the
    object's faces instead of z-fighting them.
  - the plan follows the drag state: while a grab is held it
    outlines the held hit; otherwise the hover hit. It is
    recomputed from the snapshot each frame, so a dragged
    object carries its outline as the sim moves it under the
    hand. Null when nothing is struck, when the struck object
    left the snapshot, or when it has no volume to outline (a
    zero scale component, or a non-finite transform — no box
    is ever guessed).
- The frame loop (`app/linkpoint/quest/xr/FrameLoop.kt`):
  `lastObjectHighlight` (mirrored, `@Volatile`, like
  `lastObjectTouchLaser`), planned in step 6b3 from the same
  state + snapshot as the drag, and cleared in the idle
  branches — a panel opening takes the outline with the drag,
  so the highlight never outlives the world's attention.
- The world scene (`app/linkpoint/quest/render/SyncedWorldScene.kt`):
  the `highlightProvider` (the loop's mirrored plan) draws
  the outline in `updateAvatar` alongside the laser and the
  capture indicator — twelve entities sharing the proxy's
  unit cube in the highlight appearance, built once and their
  transforms updated per frame (a plan appearing from nothing
  rebuilds them; a plan changing object only moves them), and
  removed when the plan clears. `highlightDrawn` (edge count)
  + `highlightLocalId` + `highlightHeld` report what is
  outlined. The plan is already region space — the snapshot's
  objects live there — so it draws as-is, unlike the laser,
  which is LOCAL and placed by the rig placement.
- The appearance (`app/linkpoint/quest/render/WorldSync.kt`):
  `HIGHLIGHT_APPEARANCE` — the laser's teal, opaque — so the
  outline reads as the beam's object, not a second pointer.
- The activity (`QuestVrActivity.kt`): the scene factory
  passes `highlightProvider = { frameLoop?.lastObjectHighlight }`.
- Host-verified by ProbeHarness section 79 (8 checks,
  harness 1323 total).

## Honesty notes

- The outline is the object's bounding box, not its mesh: a
  sculpt or mesh prim is outlined by its box, the same
  honesty limit as the pick — the outline may float over
  empty space inside the box, and a thin sculpt may stick out
  past it. That is the first touch surface, not the final
  one, and an on-device check item against a real sculpt.
- Hover and hold wear the same teal: the outline says which
  object the pointer is on, not whether it is grabbed — the
  status line ("GRABBED" / "MOVED" / "TOUCHED") still carries
  the grab state, and the laser already shortens to the drag
  point while held. A held-state colour is a later step if
  the wearer needs it in-world.
- The margin (15 mm) and thickness (10 mm) are starting
  values to tune on-device: too thin and the outline is lost
  against a bright prim, too thick and it reads as a cage.
  The appearance is opaque teal like the laser, not
  fullbright — against a bright sky it may need the
  nameplate's fullbright treatment, which is an on-device
  call.
- The outline draws only while no panel is up (the drag's
  gating): pointing at the world from a panel shows the
  panel laser, not the world outline — the two pointers never
  draw at once.

## Still owed

- First run on a Quest (the outline on a real prim, the
  margin + thickness against a bright prim and a bright sky,
  the outline following a dragged object).
- Dragging with a modifier (ground-plane drag) — the
  official viewer's other drag mode, not in this step.
