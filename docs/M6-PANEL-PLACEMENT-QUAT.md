# M6 step 544 — panel placement quaternion

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Step 543 gave the panel pointer the degenerate-quaternion
rule and named `placePanelInFrontOfHead` (VrPanel.kt, M2)
as its own chunk: placement still took the head pose
exactly as reported, refusing only wrong array sizes.

- A zero head quaternion rotates as identity in the trunk
  math, so the panel was placed straight ahead facing a
  wearer nobody reported — and the zero orientation rode
  to the native quad layer as-is, an invalid rotation
  submitted to the runtime.
- A non-unit quaternion distorted the forward (the rotate
  formula assumes unit length), so the panel centre sat
  off the stated distance, and the non-unit orientation
  was submitted unchanged.
- A huge finite entry (1e200) overflowed through the old
  `toFloat()` path to infinity.
- A non-finite head position placed a NaN/infinite centre
  and submitted it.
- `VrPanelController.layerForFrame` acquired its image
  before placing, and nothing caught placement's throw —
  so making placement refuse, alone, would have crashed
  the frame loop on the first degenerate pose instead of
  skipping the panel for that frame.

## The change

Shell-owned only (`VrPanel.kt`, plus the step-543 helper
in `PanelPointer.kt` widened from private to internal so
both panel paths share one normaliser and one norm
floor); no trunk file touched, no SEAM entry owed.

- `placePanelInFrontOfHead` throws
  `IllegalArgumentException` — its standing refusal for a
  malformed pose — on a non-finite head position, a
  non-finite or degenerate (norm under the step-543
  floor) head quaternion, or a non-finite placed centre.
  The pointer already catches that throw and reports no
  hover, no laser.
- A non-unit head quaternion is normalised before use
  (largest-component scaling, 1e200-safe), so the placed
  orientation is always unit length and the centre sits
  at the geometry's stated distance.
- The centre is computed in Double, so a finite head
  position past the Float range cannot overflow to
  infinity on its way to the quad layer.
- `layerForFrame` places before acquiring: a malformed
  head pose submits no panel that frame, acquires no
  image, and counts with the acquire failures
  (`framesPanelFailed`) — the frame still renders without
  the panel, exactly as for a failed acquire.

## Verification

Harness section 598, 8 checks: zero and under-floor head
quaternions place no panel; NaN orientation and
infinite/NaN positions place no panel; scaled (×2,
×0.25) and negated head quaternions place as identity
does; a scaled turn places as the unit turn does; a
huge finite (1e200) head quaternion places as identity
does; the placed orientation is unit length; a
degenerate head pose skips the controller's frame
acquiring nothing and counting one failure, and the next
good pose shows the panel again.

## Still owed

First run on a Quest. HOME/reload and Asset Blacklist
only if Joe wants them; DRM preparation not taken.

## Landing

Remote 6c40223a401541e08798ca3b9007feb0f59ffdd5 (tree
3633208d593b89eccc85ec75026e1e7b243aae2c, verified local =
remote), sync gate OK, 422 standing, patch_ref 200.
Harness section 598, 8 checks, 7082 total; fixed verify.sh
run harness PASS (598 included, no FAIL) + Android compile
passed, native exit 127 (NDK gone, standing).
