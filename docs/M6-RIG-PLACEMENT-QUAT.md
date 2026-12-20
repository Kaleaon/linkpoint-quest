# M6 step 545 — rig placement quaternion

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Steps 542–544 gave the capture indicator, the panel
pointer, and panel placement the degenerate-quaternion
rule. Rig placement (`VrRigPlacement.kt`, the M2
follow-up that carries the LOCAL head pose into region
space for the render camera) still checked only
finiteness:

- A zero head or eye quaternion passed the finite check
  and placed as an invented identity facing — the camera
  rendered from a facing nobody reported, instead of the
  caller's verbatim-LOCAL fallback for a malformed pose.
- A non-unit quaternion distorted the basis change (the
  rotate formula assumes unit length), so the placed
  facing was not the stated rotation.
- A huge finite entry (1e200) overflowed through the
  old `toFloat()` path to infinity and rode to the
  camera; a head/eye position past the Float range did
  the same through `placePointInRegion`.
- `placeRotationInRegion` (the indicator dots' rotation,
  the touch ray's direction) placed a zero rotation as
  identity the same way.

## The change

Shell-owned only (`VrRigPlacement.kt`, reusing the
step-543 normaliser and norm floor from
`PanelPointer.kt`); no trunk file touched, no SEAM
entry owed.

- `placeHeadPose` refuses (null — the frame loop then
  renders the verbatim LOCAL pose, its standing
  malformed behaviour) a degenerate head or eye
  quaternion and a head/eye position past the Float
  range the placement computes in.
- A non-unit head/eye quaternion is normalised before
  use, huge finite entries included — normalising in
  Double, never `toFloat()` first, so nothing overflows
  on its way to the camera.
- `placeRotationInRegion` normalises a non-unit
  rotation before the basis change; a degenerate or
  non-finite rotation, or a non-finite frame offset,
  stays where it was — the standing malformed rule,
  never an invented facing.

Still owed its own chunk: `regionTouchRay`
(VrObjectTouch.kt) builds its direction from the placed
rotation, so a zero aim quaternion still reads as a
valid forward ray there.

## Verification

Harness section 599, 8 checks: zero and under-floor
head quaternions and a zero eye quaternion refuse
placement; scaled (×2, ×0.25) head quaternions place as
identity does; a huge finite (1e200) head quaternion
places finite, as identity; a head/eye position past
the Float range refuses placement; a degenerate or NaN
rotation stays where it was; a scaled rotation places
as the unit rotation does; a huge (1e38) rotation
places as identity and a non-finite frame offset leaves
the rotation untouched.

## Still owed

First run on a Quest. HOME/reload and Asset Blacklist
only if Joe wants them; DRM preparation not taken.

## Landing

Remote f76d4bd08beba150b818fb0c1d925b8b72c91894 (tree
37c29ca929ad5eb77e1f7be97a61db00f23a2762, verified local =
remote), sync gate OK, 422 standing, patch_ref 200.
Harness section 599, 8 checks, 7090 total; fixed verify.sh
run harness PASS (599 included, no FAIL) + Android compile
passed, native exit 127 (NDK gone, standing).
