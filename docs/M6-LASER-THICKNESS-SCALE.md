# M6 step 538 — laser thickness scale

UNVERIFIED-ON-DEVICE.

## Survey

Steps 528-537 coloured the beam by
state, marked where a striking beam
lands, and scaled that marker with
strike distance. The beam itself
stayed a fixed 5 mm thick: right on
a panel a metre away, but the same
beam also strikes objects across the
region, where 5 mm thins to nothing
and the line the eye follows to the
now-scaled dot is lost. Shell-owned
files only, so no SEAM entry is owed;
no vendored trunk type is touched.

## Change

- `laserThicknessFor` in
  `PanelPointer.kt`: the base
  thickness (`PANEL_LASER_THICKNESS_M`,
  5 mm) at 1 m, growing in proportion
  to the beam's length so it keeps its
  apparent thickness, never below the
  base on a near panel and never past
  `PANEL_LASER_MAX_THICKNESS_M`
  (2.5 cm), where a thicker beam would
  hide what it points at. Null for a
  non-finite or non-positive length
  or base.
- `planPanelLaser` sizes the beam
  from its length, and now also
  refuses a non-finite endpoint and a
  non-positive thickness, matching
  `planLaserHitMarker`: no sound beam,
  no plan. Near beams keep the old
  5 mm thickness unchanged. The older
  pointer-plan harness check (a 1.2 m
  beam) now expects the scaled 6 mm.
- The world scene records the drawn
  thickness as `laserThicknessM`,
  reset to 0 whenever the beam
  clears, beside step 537's
  `laserHitMarkerSizeM`.

## Verification

Harness section 592, 8 checks: the
base thickness holds at and under
1 m, the beam thickens in proportion
past it, growth stops at the cap, a
bad length or base thickens nothing,
a far beam plans thicker along its
length, a near beam keeps the old
5 mm, a degenerate / non-finite /
badly-thick beam plans nothing, and
the scene records and resets the
drawn thickness. No check claims a
beam drew on a headset.

## Landing

Step landed Dec 19, 2026: remote
41069f72e82fe9da16414ad949246453948b0e08,
tree d470bd2ebf92923024814fb2fc209fb2ef11c724
verified local = remote; harness
section 592 PASS in the fixed
verify.sh run, Android compile
passed, native exit 127 (NDK gone).
UNVERIFIED-ON-DEVICE.
