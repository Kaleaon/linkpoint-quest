# M6 step 546 — touch ray quaternion

UNVERIFIED-ON-DEVICE until a real Quest runs it.

## The gap

Steps 542–545 gave the capture indicator, the panel
pointer, panel placement, and rig placement the
degenerate-quaternion rule. Step 545 named the last
reader: `regionTouchRay` (`VrObjectTouch.kt`, the
region-space ray the object grab/touch and its laser
ride) still checked only finiteness:

- A zero (or under-floor) aim quaternion passed the
  finite check; step 545 left the degenerate placed
  rotation verbatim, and the trunk's rotate maps a
  zero quaternion to identity — so the hand read as
  a valid forward ray, touching and grabbing along a
  facing nobody reported.
- A huge finite aim entry (1e200) overflowed through
  the old `toFloat()` path to infinity; the placed
  rotation stayed verbatim and the direction came
  out non-finite — still `valid`.
- An aim position past the Float range did the same
  through `placePointInRegion`: an infinite origin,
  still `valid`.
- A non-finite rig placement left the ray in LOCAL
  space while claiming region space.

## The change

Shell-owned only (`VrObjectTouch.kt`, reusing the
step-543 normaliser and norm floor from
`PanelPointer.kt` — same package, the coupling steps
544–545 already took); no trunk file touched, no
SEAM entry owed.

- `regionTouchRay` refuses (the standing invalid ray
  — that hand reads as not pointing, never a crash)
  a degenerate or non-finite aim quaternion, an aim
  position past the Float range the placement
  computes in, and a non-finite rig placement.
- A non-unit aim quaternion is normalised in Double
  before use, huge finite entries included — never
  `toFloat()` first, so nothing overflows on its way
  to the ray. A unit aim rays exactly as before.
- A placed origin or direction that still comes out
  non-finite (a rig position at the Float edge) is
  invalid rather than a ray from nowhere.

## Verification

Harness section 600, 8 checks: a zero aim quaternion
is an invalid ray while identity stays valid; an
under-floor, NaN, or infinite aim quaternion is
invalid; scaled (×2, ×0.25) aim quaternions ray as
identity does; a huge finite (1e200) aim quaternion
rays finite, as identity; an aim position past the
Float range (and a NaN position) is invalid; a
scaled rotated aim rays as the unit rotation does;
a non-finite rig placement is invalid; wrong aim
sizes, an invalid aim, and `XrSamplePose.INVALID`
stay invalid.

## Still owed

First run on a Quest. HOME/reload and Asset Blacklist
only if Joe wants them; DRM preparation not taken.

## Landing

Remote cba579421747a514100174f7165942bb174c2cfc (tree
f8f95aa869a3ffea734f590060fbf1c8c1372454, verified local =
remote), sync gate OK, 422 standing, patch_ref 200.
Harness section 600, 8 checks, 7098 total; fixed verify.sh
run harness PASS (600 included, no FAIL) + Android compile
passed, native exit 127 (NDK gone, standing).
