# M6 step 540 — nameplate scale

UNVERIFIED-ON-DEVICE.

## Survey

Steps 537-539 scaled the laser's hit
marker, beam and the struck object's
outline with distance. A resident's
nameplate stayed a fixed 14 cm tall
(`NAMEPLATE_HEIGHT_M`) out to its
32 m range (`NAMEPLATE_RANGE_M`):
readable across a conversation,
unreadable long before the range
edge, where the plate is still drawn.
Shell-owned files only, so no SEAM
entry is owed; no vendored trunk type
is touched.

## Change

- `nameplateScaleFor` in
  `ResidentPresence.kt`: scale 1 at
  and under
  `NAMEPLATE_SCALE_REFERENCE_M` (6 m),
  growing in proportion to the
  head-to-plate distance past it so a
  far plate keeps a readable apparent
  size, never past
  `NAMEPLATE_MAX_SCALE` (3×, reached
  at 18 m), where a bigger plate would
  hide the resident. A non-finite or
  non-positive distance scales
  nothing — the base plate stands,
  never a guessed bigger one.
- `plateFor` scales both dimensions
  of the fitted world size (step 332)
  by that scale, so the raster aspect
  never stretches, and carries it on
  the plan as `scale`. The plan's
  toString now redacts width, height
  and scale — they encode the
  resident's distance.
- The wearer's own plate is not
  scaled: it floats above the
  wearer's own head, always near, and
  `ownPlateFor` is untouched.
- The world scene already updates
  each plate's transform in place
  every frame, so a resident walking
  away grows smoothly with no
  rebuild; it records the largest
  drawn scale as `nameplateMaxScale`,
  reset to 0 when the plates clear.

No older harness check changed: the
existing plate checks sit at 5 m,
under the 6 m reference, so their
sizes stand exactly as before.

## Verification

Harness section 594, 8 checks: the
base scale holds at and under the
reference, the plate grows in
proportion past it, growth stops at
the cap, a bad distance scales
nothing, a far resident's plate
scales both dimensions with aspect
held, a near plate is unchanged and
a long far name scales its fitted
size, the own plate is unscaled and
the size never rides a toString, and
the scene records and resets the
largest drawn scale. No check claims
a plate drew on a headset.

## Landing

Step landed Dec 19, 2026: remote
4c0a436e63bd45a2ace749534708094b07fc632d,
tree 46905e30e70cc4f508623124265d40fd5432229b
verified local = remote; harness
section 594 PASS in the fixed
verify.sh run, Android compile
passed, native exit 127 (NDK gone).
UNVERIFIED-ON-DEVICE.
