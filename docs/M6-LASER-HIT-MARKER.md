# M6 step 536 — laser hit marker

UNVERIFIED-ON-DEVICE.

## Survey

Steps 528–535 coloured the beam by
state — held amber, ground-plane
violet, striking teal, striking
nothing dim grey — but nothing marked
where a striking beam lands. The eye
had to follow the 5 mm beam to its
end to find the strike point on a
panel or object. Shell-owned files
only, so no SEAM entry is owed; no
vendored trunk type is touched.

## Change

- `planLaserHitMarker` in
  `PanelPointer.kt`: a 2 cm cube
  (`LASER_HIT_MARKER_SIZE_M`) centred
  on the strike point, axis-aligned —
  the dot marks a point, not a face.
  Null when the beam struck nothing
  (step 535's dim-grey beam gets no
  dot; a marker would claim a strike
  that never happened), when the
  strike point is not finite, or for
  a non-positive size.
- The world scene draws the marker as
  a second entity sharing the unit
  cube, in the beam's own appearance
  (`laserAppearanceFor(held,
  groundPlane, hit)`), so a held grab
  marks amber and a ground-plane drag
  violet with no extra state. A colour
  flip clears the beam, which clears
  the marker with it
  (`clearLaserHitMarker` runs first
  in `clearLaser`), so the dot never
  lags the beam's colour; a no-hit
  frame removes it. Drawn state is
  readable as `laserHitMarkerDrawn`.

## Verification

Harness section 590, 8 checks: a
striking beam marks its strike point,
a beam striking nothing gets no
marker, the marker is a cube wider
than the beam, its rotation is
identity, a non-finite strike and a
non-positive size get no marker, and
the scene draws it in the beam colour
and clears it with the beam and on
no-hit. No check claims a marker drew
on a headset.

## Landing

Step landed Dec 19, 2026: remote
a4cdecf6851471e6601b3c7b74115a732392d1f9,
tree 27c8b2007c0ab10efa38dc1b0dfa4f833a88526f
(remote = local, verified). Sync
gate OK on head c0e66eb641; standing
422 on ref-create; patch_ref 200;
head re-read separately. Verify:
first fixed verify.sh run passed
section 590 with one unrelated
GetMesh-fallback timing failure;
rerun harness all PASS (section 590,
8 checks; 7018 total) and the Android
compile, native exit 127 (NDK gone,
expected). UNVERIFIED-ON-DEVICE.
