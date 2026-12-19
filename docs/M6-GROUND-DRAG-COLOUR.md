# M6 step 530 — ground-plane drag colour

UNVERIFIED-ON-DEVICE.

## Survey

Steps 528/529 turned the held touch
outline and its beam amber, so a grab
reads in-world. But the grip-engaged
ground-plane drag (step 26,
docs/M6-GROUND-DRAG.md) wore that same
amber as a viewer-plane drag — which
plane the object would move on showed
only as words on the flat status line,
while the wearer's eye is on the beam
and outline. The drag state already
carries `groundPlane` (true only while
held); the highlight plan dropped it.
Shell-owned files only, so no SEAM
entry is owed; no vendored trunk type
is touched.

## Change

- `ObjectHighlightPlan.groundPlane`
  (default false, so existing positional
  construction stands), planned as
  `state.held && state.groundPlane` —
  a hover can never claim the plane.
- `HIGHLIGHT_GROUND_APPEARANCE` in
  `WorldSync.kt`: violet, opaque,
  distinct from hover/panel teal and
  held amber. The two-argument
  `highlightAppearanceFor(held,
  groundPlane)` and
  `laserAppearanceFor(held, groundPlane)`
  pick it only for a held ground-plane
  grab and otherwise defer to the
  step-528/529 one-argument forms, so
  beam and outline keep saying the same
  thing together.
- The world scene reads ground-plane
  from the highlight plan each frame,
  rebuilds beam and outline entities
  when it flips (grip squeeze/release
  mid-hold recolours live, matching the
  plane swap), records the drawn state
  as `laserGroundPlane` /
  `highlightGroundPlane`, and resets
  both on clear. While a panel is up
  the plan clears, so a panel laser
  never reads ground-plane.

## Verification

Harness section 584, 8 checks: held
ground-plane outline and beam share
the violet, viewer-plane held stays
amber, the ground flag alone never
recolours hover/panel, violet differs
from amber and teal and is opaque,
the plan carries ground-plane only
while held, a flip rebuilds beam and
outline, and the drawn state is
recorded and reset. The step-528/529
harness string checks were updated for
the two-argument scene calls. No check
claims a beam drew on a headset.
