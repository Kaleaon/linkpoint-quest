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


## Landing

Step landed Dec 19, 2026: remote
381bc8f019c59ed95314ba7d6860a2c1b75b9198,
tree 9b8696b6c29c747ba3f6c5186723d3b9d209054a
verified local = remote, sync gate
OK, standing 422 on ref-create,
patch_ref 200. Verify: first fixed
verify.sh run passed section 584 with
three stale string checks in sections
582-584 (updated); rerun harness all
PASS + Android compile passed, native
exit 127 (NDK gone).
