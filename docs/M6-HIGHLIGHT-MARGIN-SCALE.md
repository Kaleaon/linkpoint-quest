# M6 step 541 — highlight margin scale

UNVERIFIED-ON-DEVICE.

## Survey

Step 539 scaled the struck object's
outline thickness with strike distance,
to a 5 cm cap, but the margin the edges
stand off the object's faces stayed a
fixed 15 mm (`OBJECT_HIGHLIGHT_MARGIN_M`).
A capped 5 cm edge centred 15 mm off a
face extends 25 mm each side of its
centre, so it sank 10 mm into the object
it outlined — the far outline was half
buried in the faces it was meant to sit
clear of, the exact z-fighting the margin
exists to prevent. Shell-owned files
only, so no SEAM entry is owed; no
vendored trunk type is touched.

## Change

- `highlightMarginFor` in
  `VrObjectHighlight.kt`: the base margin
  is 1.5× the base thickness, and the
  margin keeps that ratio as the edges
  thicken, never past
  `OBJECT_HIGHLIGHT_MAX_MARGIN_M`
  (7.5 cm, reached at the 5 cm thickness
  cap). At and under base thickness the
  base 15 mm margin stands. A
  non-finite or non-positive thickness
  margins nothing — no outline is
  planned rather than a guessed one.
- `highlightEdgesFor` expands the box by
  the margin scaled to its thickness by
  default (an explicit margin may still
  be passed; a non-finite or
  non-positive one outlines nothing), and
  `planObjectHighlight` carries the
  margin on the plan as `marginM`,
  redacted in toString like the
  thickness — it encodes the strike
  distance.
- The world scene records the drawn
  margin as `highlightMarginM`, reset to
  0 when the outline clears, beside
  `highlightThicknessM` (step 539).

One older harness check changed: the
section-79 hover check strikes at
1.2 m, where the margin now scales to
18 mm, so its half/length expectations
move from 0.515/1.03 to 0.518/1.036.
Default-thickness edge checks are
unchanged.

## Verification

Harness section 595, 8 checks: the base
margin holds at and under base
thickness, the margin grows in
proportion to the thickness, growth
stops at the cap, a bad thickness
margins nothing, thick edges stand
clear of the faces, a badly-margined
outline plans nothing, the plan scales
its margin by the strike distance and
never prints it, and the scene records
and resets the drawn margin. No check
claims an outline drew on a headset.

## Landing

Step landed Dec 19, 2026: remote
e114ac61ee174a32cf4d1bff06ff01b9e2ecc586,
tree 886fdb0cce9249bf61463de2c8d387920ea2ce80
verified local = remote; harness
section 595 PASS in the fixed
verify.sh run (7058 checks, no FAIL),
Android compile passed, native exit
127 (NDK gone). UNVERIFIED-ON-DEVICE.
