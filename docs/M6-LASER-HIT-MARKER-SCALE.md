# M6 step 537 — laser hit marker scale

UNVERIFIED-ON-DEVICE.

## Survey

Step 536 put a fixed 2 cm cube on
the strike point. That reads on a
panel a metre away, but the same
beam also strikes objects across
the region, where 2 cm shrinks to
nothing and the dot step 536 added
is lost exactly where the eye most
needs it. Shell-owned files only,
so no SEAM entry is owed; no
vendored trunk type is touched.

## Change

- `laserHitMarkerSizeFor` in
  `PanelPointer.kt`: the base size
  (`LASER_HIT_MARKER_SIZE_M`, 2 cm)
  at 1 m, growing in proportion to
  the strike distance so the dot
  keeps its apparent size, never
  below the base on a near panel
  and never past
  `LASER_HIT_MARKER_MAX_SIZE_M`
  (25 cm), where a bigger cube
  would swallow the strike it
  marks. Null for a non-finite or
  non-positive distance or base.
- `planLaserHitMarker` sizes the
  cube from the beam's length, and
  now also refuses a non-finite
  start and a degenerate beam
  (start == end), matching
  `planPanelLaser`: no beam, no dot.
  Near strikes keep the step-536
  dot unchanged.
- The world scene records the drawn
  size as `laserHitMarkerSizeM`,
  reset to 0 whenever the marker
  clears, beside step 536's
  `laserHitMarkerDrawn`.

## Verification

Harness section 591, 8 checks: the
base size holds at and under 1 m,
the marker grows in proportion
past it, growth stops at the cap,
a bad distance or base sizes
nothing, a far strike plans a
bigger cube on the point, a near
strike keeps the step-536 dot, a
degenerate or non-finite beam gets
no marker, and the scene records
and resets the drawn size. No
check claims a marker drew on a
headset.

## Landing

Step landed Dec 19, 2026: remote
d31ac1de0058ab7d062fb5776ba9e873eb35cf34,
tree 3b57314dc5b321799524512d3fb2af7f4880f34b
(remote = local, verified). Sync
gate OK on head 9e1372cabb; standing
422 on ref-create; patch_ref 200;
head re-read separately. Verify:
one fixed verify.sh run harness all
PASS (section 591, 8 checks; 7026
total) and the Android compile,
native exit 127 (NDK gone,
expected). UNVERIFIED-ON-DEVICE.
