# M6 step 539 — highlight thickness scale

UNVERIFIED-ON-DEVICE.

## Survey

Steps 537-538 scaled the laser's hit
marker and beam with strike distance.
The struck object's outline — the
twelve OBB edges from step 25 — stayed
a fixed 10 mm thick: right on a near
object, but the same outline also
marks objects across the region, where
10 mm thins to nothing and the object
the scaled beam and marker point at
wears no visible outline. Shell-owned
files only, so no SEAM entry is owed;
no vendored trunk type is touched.

## Change

- `highlightThicknessFor` in
  `VrObjectHighlight.kt`: the base
  thickness (`OBJECT_HIGHLIGHT_THICKNESS_M`,
  10 mm) at and under 1 m, growing in
  proportion to the strike distance so
  the outline keeps its apparent
  thickness, never past
  `OBJECT_HIGHLIGHT_MAX_THICKNESS_M`
  (5 cm), where a thicker outline would
  hide the object. Null for a
  non-finite or non-positive distance
  or base.
- `planObjectHighlight` sizes the
  edges from the hit's `distanceM` and
  carries the thickness on the plan as
  `thicknessM` (redacted in its
  toString — it would leak the strike
  distance the hit word hides); a hit
  with no sound distance outlines
  nothing. `highlightEdgesFor` takes
  the thickness and refuses a
  non-finite or non-positive one. The
  older highlight harness check (a
  1.2 m strike) now expects the scaled
  12 mm.
- The world scene records the drawn
  thickness as `highlightThicknessM`,
  reset to 0 whenever the outline
  clears, beside step 538's
  `laserThicknessM`.

## Verification

Harness section 593, 8 checks: the
base thickness holds at and under
1 m, the outline thickens in
proportion past it, growth stops at
the cap, a bad distance or base
thickens nothing, edges carry the
thickness they are given, a
badly-thick outline plans nothing,
the plan scales its edges by the
strike distance without leaking it
in its toString, and the scene
records and resets the drawn
thickness. No check claims an outline
drew on a headset.

## Landing

Step landed Dec 19, 2026: remote
18fec638ebfc0905696a9151b38f6e883f6a9955,
tree 39a731179f8b8b983d25889fb358ca91d6b1a65d
verified local = remote; harness
section 593 PASS in the fixed
verify.sh run, Android compile
passed, native exit 127 (NDK gone).
UNVERIFIED-ON-DEVICE.
