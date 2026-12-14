# M6 step 332 — nameplates fit whole display names

Landed Dec 13, 2026. Remote: b66472ae.

## Why this step

Survey first: the row-fit series (steps 289–331)
worked through panel rows that clipped grid- or
user-supplied lines; the nameplates were the same
shape in-world. Resident plates (`plateFor`) and
both lines of the wearer's own plate cut text at
`NAMEPLATE_MAX_TEXT_CHARS` (15), so a grid display
name — up to 31 characters — lost its tail above
the avatar's head, and a long group title lost
its tail on the own plate. The cut existed
because plate width followed the raster's aspect
at a fixed height: a whole 31-char name would
have made a plate over twice as wide as today's.

## What landed

- Text stands whole to `NAMEPLATE_WHOLE_TEXT_CHARS`
  (31, a display name's maximum) on resident
  plates and both own-plate lines; only past 31
  does text clip, at that floor.
- Sizing moves to one shared pure helper,
  `nameplateWorldSize` (NameplatePixels.kt, beside
  the pixel-size source of truth): at 15 chars or
  fewer the plate is exactly as before (full
  `NAMEPLATE_HEIGHT_M`, width from the raster
  aspect); past 15 the width holds at today's
  15-character plate width and the height shrinks
  in proportion, aspect preserved, so the whole
  name stands in smaller text on a plate never
  wider than today's. The cap is per plate shape:
  a two-line own plate caps at its own
  15-character width. A 31-char one-line plate
  keeps the 15-char width (~1.18 m) at ~0.069 m
  tall instead of growing past 2 m wide.
- `NAMEPLATE_MAX_TEXT_CHARS` keeps its value and
  its other use: VrRadar's 15-char name lines are
  untouched — the next survey item.
- No new state to clear: size derives at plan
  time. No wire/trunk/SEAM change.

## Verification

ProbeHarness section 386 (10 checks, harness 4597
total; two older checks re-pinned from the old
15-char cut to whole text — the resident long-name
check and the own-plate both-lines check): a
31-char name whole with width capped and height
shrunk, 15-or-fewer sizing unchanged, the 15/16
boundary, clipping only past 31, own lines whole
to 31, the long two-line own plate capping at its
own width, the short two-line plate unchanged,
the 31-char raster holding its tail glyphs,
proportional shrink, and aspect preserved at
every length. The section lives in
tools/ProbeHarnessNameplateFit.kt, compiled beside
ProbeHarness.kt by verify.sh, like sections
332–385 (the harness file class is at the JVM
class-size limit; sections 333–386 ride one
dispatcher call). Fixed verify.sh (see the session
note for the run), warnings pre-existing.

Everything UNVERIFIED-ON-DEVICE until a real Quest
runs it. Still owed: first run on Quest; Asset
Blacklist only if Joe wants. Next: VrRadar's
15-char name lines are the next survey item;
group powers / script-question pick stay passed
over.
